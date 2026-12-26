package com.example.data.remote

import com.example.model.CameraRegion
import com.example.model.WorldCamera
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class GlobalCameraNetwork(private val client: OkHttpClient) {

    suspend fun fetchLiveWorldCameras(): List<WorldCamera> = supervisorScope {
        val londonDeferred = async { runCatching { fetchLondonTfLCams() }.getOrDefault(emptyList()) }
        val nycDeferred = async { runCatching { fetchNycDotCams() }.getOrDefault(emptyList()) }
        val singaporeDeferred = async { runCatching { fetchSingaporeCams() }.getOrDefault(emptyList()) }
        val finlandDeferred = async { runCatching { fetchFinlandWeatherCams() }.getOrDefault(emptyList()) }

        val dynamicCameras = buildList {
            addAll(londonDeferred.await())
            addAll(nycDeferred.await())
            addAll(singaporeDeferred.await())
            addAll(finlandDeferred.await())
        }

        val combined = (dynamicCameras + curatedLiveCameras())
            .distinctBy { it.id }

        combined
    }

    private suspend fun fetchJsonBody(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "WorldLens-Android/1.0")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code} for $url")
            response.body?.string() ?: error("Empty response for $url")
        }
    }

    private suspend fun fetchLondonTfLCams(): List<WorldCamera> {
        val json = fetchJsonBody("https://api.tfl.gov.uk/Place/Type/JamCam")
        val array = JSONArray(json)
        val result = mutableListOf<WorldCamera>()
        val priorityKeywords = listOf("Westminster", "Oxford", "Piccadilly", "Tower", "Trafalgar", "London Bridge", "Victoria", "Strand")

        val candidates = mutableListOf<WorldCamera>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val commonName = obj.optString("commonName").takeIf { it.isNotBlank() } ?: continue
            val lat = obj.optDouble("lat", Double.NaN)
            val lon = obj.optDouble("lon", Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue

            val props = obj.optJSONArray("additionalProperties") ?: continue
            var imageUrl = ""
            var available = true
            for (p in 0 until props.length()) {
                val prop = props.optJSONObject(p) ?: continue
                when (prop.optString("key")) {
                    "imageUrl" -> imageUrl = prop.optString("value")
                    "available" -> available = prop.optString("value").equals("true", ignoreCase = true)
                }
            }
            if (!available || imageUrl.isBlank()) continue
            val secureUrl = imageUrl.replace("http://", "https://")
            candidates.add(
                WorldCamera(
                    id = "tfl_$id",
                    titleAr = "لندن • $commonName",
                    subtitleEn = commonName,
                    cityAr = "لندن",
                    countryAr = "المملكة المتحدة",
                    region = CameraRegion.EUROPE,
                    latitude = lat,
                    longitude = lon,
                    imageUrl = secureUrl,
                    sourceNetwork = "TfL JamCams"
                )
            )
        }

        val prioritized = candidates.filter { cam ->
            priorityKeywords.any { kw -> cam.subtitleEn.contains(kw, ignoreCase = true) }
        }
        val chosen = (prioritized + candidates).distinctBy { it.id }.take(6)
        result.addAll(chosen)
        return result
    }

    private suspend fun fetchNycDotCams(): List<WorldCamera> {
        val json = fetchJsonBody("https://webcams.nyctmc.org/api/cameras")
        val array = JSONArray(json)
        val priorityKeywords = listOf("Times", "Broadway", "5 Ave", "Brooklyn", "Canal", "42 St", "Central", "Manhattan")
        val candidates = mutableListOf<WorldCamera>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val isOnline = obj.optBoolean("isOnline", false)
            if (!isOnline) continue
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
            val area = obj.optString("area", "NYC")
            val lat = obj.optDouble("latitude", Double.NaN)
            val lon = obj.optDouble("longitude", Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue
            val imageUrl = obj.optString("imageUrl")
                .takeIf { it.isNotBlank() }
                ?.replace("http://", "https://")
                ?: "https://webcams.nyctmc.org/api/cameras/$id/image"

            candidates.add(
                WorldCamera(
                    id = "nyc_$id",
                    titleAr = "نيويورك • $name",
                    subtitleEn = "$name ($area)",
                    cityAr = "نيويورك",
                    countryAr = "الولايات المتحدة",
                    region = CameraRegion.NORTH_AMERICA,
                    latitude = lat,
                    longitude = lon,
                    imageUrl = imageUrl,
                    sourceNetwork = "NYC DOT"
                )
            )
        }

        val prioritized = candidates.filter { cam ->
            priorityKeywords.any { kw -> cam.subtitleEn.contains(kw, ignoreCase = true) }
        }
        return (prioritized + candidates).distinctBy { it.id }.take(6)
    }

    private suspend fun fetchSingaporeCams(): List<WorldCamera> {
        val json = fetchJsonBody("https://api.data.gov.sg/v1/transport/traffic-images")
        val root = JSONObject(json)
        val items = root.optJSONArray("items") ?: return emptyList()
        if (items.length() == 0) return emptyList()
        val cameras = items.optJSONObject(0)?.optJSONArray("cameras") ?: return emptyList()

        val result = mutableListOf<WorldCamera>()
        val cityNames = listOf(
            "مارينا كوستال",
            "خليج سنغافورة",
            "ممر وودلاندز",
            "شارع أورشارد",
            "جسر سينتوسا"
        )
        val step = (cameras.length() / 5).coerceAtLeast(1)
        var picked = 0
        var idx = 0
        while (idx < cameras.length() && picked < 4) {
            val cam = cameras.optJSONObject(idx)
            idx += step
            if (cam == null) continue
            val camId = cam.optString("camera_id").takeIf { it.isNotBlank() } ?: continue
            val imageUrl = cam.optString("image").takeIf { it.startsWith("https://") } ?: continue
            val loc = cam.optJSONObject("location") ?: continue
            val lat = loc.optDouble("latitude", Double.NaN)
            val lon = loc.optDouble("longitude", Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue
            val label = cityNames.getOrElse(picked) { "سنغافورة #$camId" }
            result.add(
                WorldCamera(
                    id = "sg_$camId",
                    titleAr = "سنغافورة • $label",
                    subtitleEn = "Singapore Cam #$camId",
                    cityAr = "سنغافورة",
                    countryAr = "سنغافورة",
                    region = CameraRegion.ASIA,
                    latitude = lat,
                    longitude = lon,
                    imageUrl = imageUrl,
                    sourceNetwork = "Singapore LTA"
                )
            )
            picked++
        }
        return result
    }

    private suspend fun fetchFinlandWeatherCams(): List<WorldCamera> {
        val json = fetchJsonBody("https://tie.digitraffic.fi/api/weathercam/v1/stations")
        val root = JSONObject(json)
        val features = root.optJSONArray("features") ?: return emptyList()
        val result = mutableListOf<WorldCamera>()
        val targetCities = listOf(
            "Helsinki" to "هلسنكي",
            "Rovaniemi" to "روفانييمي (القطب الشمالي)",
            "Tampere" to "تامبيري",
            "Turku" to "توركو",
            "Oulu" to "أولو"
        )

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val props = feature.optJSONObject("properties") ?: continue
            if (props.optString("collectionStatus") != "GATHERING") continue
            val name = props.optString("name")
            val matchedCity = targetCities.firstOrNull { (en, _) ->
                name.contains(en, ignoreCase = true)
            }
            if (matchedCity == null && result.size >= 5) continue

            val presets = props.optJSONArray("presets") ?: continue
            if (presets.length() == 0) continue
            val preset = presets.optJSONObject(0) ?: continue
            val presetId = preset.optString("id").takeIf { it.isNotBlank() } ?: continue
            if (!preset.optBoolean("inCollection", true)) continue

            val coords = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
            if (coords.length() < 2) continue
            val lon = coords.optDouble(0, Double.NaN)
            val lat = coords.optDouble(1, Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue

            val cityLabelAr = matchedCity?.second ?: "فنلندا"
            if (matchedCity != null && result.none { it.cityAr == cityLabelAr }) {
                result.add(
                    WorldCamera(
                        id = "fi_$presetId",
                        titleAr = "$cityLabelAr • كاميرا الطقس",
                        subtitleEn = name,
                        cityAr = cityLabelAr,
                        countryAr = "فنلندا",
                        region = CameraRegion.EUROPE,
                        latitude = lat,
                        longitude = lon,
                        imageUrl = "https://weathercam.digitraffic.fi/$presetId.jpg",
                        sourceNetwork = "Fintraffic WeatherCam"
                    )
                )
            }
            if (result.size >= 5) break
        }
        return result
    }

    fun curatedLiveCameras(): List<WorldCamera> = listOf(
        WorldCamera(
            id = "noaa_goes19_atlantic",
            titleAr = "القمر الصناعي GOES-19 • الأطلسي وأوروبا",
            subtitleEn = "NOAA GOES-East Full Disk GeoColor",
            cityAr = "المحيط الأطلسي",
            countryAr = "رصد فضائي مباشر",
            region = CameraRegion.SPACE_SATELLITE,
            latitude = 28.0,
            longitude = -35.0,
            imageUrl = "https://cdn.star.nesdis.noaa.gov/GOES19/ABI/FD/GEOCOLOR/678x678.jpg",
            sourceNetwork = "NOAA NESDIS"
        ),
        WorldCamera(
            id = "noaa_goes19_conus",
            titleAr = "القمر الصناعي GOES-19 • أمريكا الشمالية",
            subtitleEn = "NOAA GOES-East CONUS GeoColor",
            cityAr = "أمريكا الشمالية",
            countryAr = "رصد فضائي مباشر",
            region = CameraRegion.SPACE_SATELLITE,
            latitude = 39.0,
            longitude = -95.0,
            imageUrl = "https://cdn.star.nesdis.noaa.gov/GOES19/ABI/CONUS/GEOCOLOR/625x375.jpg",
            sourceNetwork = "NOAA NESDIS"
        ),
        WorldCamera(
            id = "noaa_goes18_pacific",
            titleAr = "القمر الصناعي GOES-18 • المحيط الهادئ",
            subtitleEn = "NOAA GOES-West Full Disk GeoColor",
            cityAr = "المحيط الهادئ",
            countryAr = "رصد فضائي مباشر",
            region = CameraRegion.SPACE_SATELLITE,
            latitude = 20.0,
            longitude = -140.0,
            imageUrl = "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/FD/GEOCOLOR/678x678.jpg",
            sourceNetwork = "NOAA NESDIS"
        ),
        WorldCamera(
            id = "hk_central_harbour",
            titleAr = "هونغ كونغ • ميناء فيكتوريا والوسط",
            subtitleEn = "Victoria Harbour / Central",
            cityAr = "هونغ كونغ",
            countryAr = "الصين",
            region = CameraRegion.ASIA,
            latitude = 22.2855,
            longitude = 114.1577,
            imageUrl = "https://tdcctv.data.one.gov.hk/H429F.JPG",
            sourceNetwork = "HK Transport Dept"
        ),
        WorldCamera(
            id = "hk_kowloon",
            titleAr = "هونغ كونغ • كولون الساحلية",
            subtitleEn = "Kowloon / Tsim Sha Tsui",
            cityAr = "هونغ كونغ",
            countryAr = "الصين",
            region = CameraRegion.ASIA,
            latitude = 22.3010,
            longitude = 114.1722,
            imageUrl = "https://tdcctv.data.one.gov.hk/K107F.JPG",
            sourceNetwork = "HK Transport Dept"
        ),
        WorldCamera(
            id = "ca_ventura_coast",
            titleAr = "كاليفورنيا • ساحل فينتورا الهادئ",
            subtitleEn = "US-101 Ventura Coast",
            cityAr = "فينتورا، كاليفورنيا",
            countryAr = "الولايات المتحدة",
            region = CameraRegion.NORTH_AMERICA,
            latitude = 34.2805,
            longitude = -119.2945,
            imageUrl = "https://cwwp2.dot.ca.gov/data/d7/cctv/image/us101atventurabl/us101atventurabl.jpg",
            sourceNetwork = "Caltrans CWWP2"
        ),
        WorldCamera(
            id = "ca_eureka_north",
            titleAr = "كاليفورنيا • يوريكا الساحل الشمالي",
            subtitleEn = "Eureka Redwood Coast",
            cityAr = "يوريكا، كاليفورنيا",
            countryAr = "الولايات المتحدة",
            region = CameraRegion.NORTH_AMERICA,
            latitude = 40.8021,
            longitude = -124.1637,
            imageUrl = "https://cwwp2.dot.ca.gov/data/d2/cctv/image/eurekaway/eurekaway.jpg",
            sourceNetwork = "Caltrans CWWP2"
        ),
        WorldCamera(
            id = "no_arctic_road",
            titleAr = "النرويج • الممرات الشمالية والفيورد",
            subtitleEn = "Vegvesen Arctic Weather Cam",
            cityAr = "تروندهايم",
            countryAr = "النرويج",
            region = CameraRegion.EUROPE,
            latitude = 63.4305,
            longitude = 10.3951,
            imageUrl = "https://kamera.atlas.vegvesen.no/api/images/3001032_1",
            sourceNetwork = "Statens vegvesen"
        ),
        WorldCamera(
            id = "us_great_lakes",
            titleAr = "البحيرات العظمى • مرصد الأرصاد المائي",
            subtitleEn = "NOAA Great Lakes Weather Cam",
            cityAr = "ميشيغان",
            countryAr = "الولايات المتحدة",
            region = CameraRegion.NORTH_AMERICA,
            latitude = 43.2356,
            longitude = -86.3425,
            imageUrl = "https://www.glerl.noaa.gov/metdata/cams/std09-tns.jpg",
            sourceNetwork = "NOAA GLERL"
        )
    )
}
