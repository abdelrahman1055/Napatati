package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class PlantLibraryRepository(private val context: Context) {

    @Volatile
    private var cachedPlants: List<LibraryPlant>? = null

    suspend fun getAllPlants(): List<LibraryPlant> = withContext(Dispatchers.IO) {
        cachedPlants?.let { return@withContext it }
        val loaded = ASSET_FILES.flatMap { assetName ->
            loadFromAsset(assetName)
        }
        cachedPlants = loaded
        loaded
    }

    private fun loadFromAsset(assetName: String): List<LibraryPlant> {
        val raw = runCatching {
            context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return emptyList()
        return parsePlantsFromJson(raw)
    }

    suspend fun findBestMatch(
        arabicName: String,
        englishName: String = "",
        scientificName: String = ""
    ): LibraryPlant? {
        val all = getAllPlants()
        return findBestMatchSync(all, arabicName, englishName, scientificName)
    }

    companion object {
        internal val ASSET_FILES = listOf(
            "library_ornamental_roses.json",
            "library_vegetables.json",
            "library_fruits.json",
            "library_herbs.json",
            "library_succulents.json"
        )

        fun parsePlantsFromJson(raw: String): List<LibraryPlant> {
            val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
            return buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    parsePlant(obj)?.let { add(it) }
                }
            }
        }

        private fun parsePlant(obj: JSONObject): LibraryPlant? {
            val id = obj.optString("id", "").trim()
            if (id.isEmpty()) return null
            val category = runCatching {
                PlantLibraryCategory.valueOf(obj.optString("category", "ORNAMENTAL"))
            }.getOrDefault(PlantLibraryCategory.ORNAMENTAL)
            val sunReq = runCatching {
                SunRequirement.valueOf(obj.optString("sunReq", "PARTIAL_SUN"))
            }.getOrDefault(SunRequirement.PARTIAL_SUN)

            val waterObj = obj.optJSONObject("water")
            val seasonalWater = SeasonalWateringDays(
                spring = waterObj?.optInt("sp", 3) ?: 3,
                summer = waterObj?.optInt("su", 2) ?: 2,
                autumn = waterObj?.optInt("au", 4) ?: 4,
                winter = waterObj?.optInt("wi", 6) ?: 6
            )

            val kwArray = obj.optJSONArray("kw")
            val keywords = buildList {
                if (kwArray != null) {
                    for (j in 0 until kwArray.length()) {
                        kwArray.optString(j).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                    }
                }
            }

            val colorHexStr = obj.optString("color", "FF1F6E43").removePrefix("#")
            val colorLong = colorHexStr.toLongOrNull(16) ?: 0xFF1F6E43L

            return LibraryPlant(
                id = id,
                category = category,
                icon = obj.optString("icon", "🌿"),
                name = LocalizedText.fromJson(obj.optJSONObject("name")),
                scientificName = obj.optString("sci", "").trim(),
                keywords = keywords,
                wateringDays = seasonalWater,
                wateringGuide = LocalizedText.fromJson(obj.optJSONObject("wGuide")),
                sunRequirement = sunReq,
                sunGuide = LocalizedText.fromJson(obj.optJSONObject("sun")),
                soil = LocalizedText.fromJson(obj.optJSONObject("soil")),
                fertilizing = LocalizedText.fromJson(obj.optJSONObject("fert")),
                fertilizingDays = obj.optInt("fertDays", 21).coerceAtLeast(1),
                pruning = LocalizedText.fromJson(obj.optJSONObject("prune")),
                pruningDays = obj.optInt("pruneDays", 30).coerceAtLeast(1),
                bestPlantingTime = LocalizedText.fromJson(obj.optJSONObject("plantTime")),
                pestsAndTreatment = LocalizedText.fromJson(obj.optJSONObject("pests")),
                quickTip = LocalizedText.fromJson(obj.optJSONObject("tip")),
                lowWater = obj.optBoolean("lowWater", seasonalWater.spring >= 7),
                dominantColorHex = colorLong
            )
        }

        fun findBestMatchSync(
            all: List<LibraryPlant>,
            arabicName: String,
            englishName: String = "",
            scientificName: String = ""
        ): LibraryPlant? {
            val queries = listOf(scientificName, englishName, arabicName)
                .map { PlantTipsCatalog.normalizeArabic(it) }
                .filter { it.length >= 2 }
            if (queries.isEmpty()) return null

            // 1. Exact scientific / English / Arabic / keyword match
            for (plant in all) {
                val candidates = buildList {
                    add(plant.scientificName)
                    add(plant.name.en)
                    add(plant.name.arEg)
                    add(plant.name.arStd)
                    addAll(plant.keywords)
                }.map { PlantTipsCatalog.normalizeArabic(it) }.filter { it.isNotEmpty() }

                if (queries.any { q -> candidates.any { c -> c == q } }) {
                    return plant
                }
            }

            // 2. Partial word / genus match
            for (plant in all) {
                val candidates = buildList {
                    add(plant.scientificName)
                    add(plant.name.en)
                    add(plant.name.arEg)
                    add(plant.name.arStd)
                    addAll(plant.keywords)
                }.map { PlantTipsCatalog.normalizeArabic(it) }.filter { it.length >= 3 }

                if (queries.any { q ->
                        candidates.any { c -> q.contains(c) || c.contains(q) }
                    }
                ) {
                    return plant
                }
            }
            return null
        }
    }
}
