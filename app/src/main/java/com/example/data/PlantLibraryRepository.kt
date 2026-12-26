package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class PlantLibraryRepository(private val context: Context) {

    @Volatile
    private var cachedPlants: List<LibraryPlant>? = null

    @Volatile
    private var cachedImageAssetMap: Map<String, String>? = null

    suspend fun getAllPlants(): List<LibraryPlant> = withContext(Dispatchers.IO) {
        cachedPlants?.let { return@withContext it }
        clearMatchCache()
        val parsedPlants = ASSET_FILES.flatMap { assetName ->
            loadFromAsset(assetName)
        }
        val assetFiles = runCatching { context.assets.list("") }.getOrNull()
        val imageMap = buildPlantImageAssetMap(parsedPlants.map { it.id }, assetFiles)
        cachedImageAssetMap = imageMap
        val resolvedPlants = parsedPlants.map { plant ->
            plant.copy(imageAsset = imageMap[plant.id])
        }
        cachedPlants = resolvedPlants
        resolvedPlants
    }

    suspend fun getPlantImageAssetMap(): Map<String, String> = withContext(Dispatchers.IO) {
        cachedImageAssetMap?.let { return@withContext it }
        getAllPlants()
        cachedImageAssetMap ?: emptyMap()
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

        private val SUPPORTED_IMAGE_EXTENSIONS = setOf("webp", "png", "jpg", "jpeg")

        fun buildPlantImageAssetMap(
            plantIds: Collection<String>,
            assetFileNames: Array<String>?
        ): Map<String, String> {
            if (plantIds.isEmpty() || assetFileNames.isNullOrEmpty()) return emptyMap()
            val imageFiles = assetFileNames
                .map { it.trim() }
                .filter { fileName ->
                    val ext = fileName.substringAfterLast('.', "").lowercase()
                    ext in SUPPORTED_IMAGE_EXTENSIONS
                }
                .sortedWith(
                    compareBy<String>(
                        { if (it.endsWith(".webp", ignoreCase = true)) 0 else 1 },
                        { it.length },
                        { it }
                    )
                )
            if (imageFiles.isEmpty()) return emptyMap()

            val stemByFile = imageFiles.associateWith { file ->
                file.substringBeforeLast('.')
            }

            return buildMap(plantIds.size) {
                for (rawId in plantIds) {
                    val id = rawId.trim()
                    if (id.isEmpty()) continue
                    val baseId = id.substringBefore('_').takeIf { it.isNotEmpty() && it != id }

                    val matched = imageFiles.firstOrNull { file ->
                        stemByFile.getValue(file).equals(id, ignoreCase = true)
                    } ?: imageFiles.firstOrNull { file ->
                        val stem = stemByFile.getValue(file)
                        stem.startsWith("${id}_", ignoreCase = true) ||
                            stem.startsWith("${id}-", ignoreCase = true)
                    } ?: baseId?.let { shortId ->
                        imageFiles.firstOrNull { file ->
                            val stem = stemByFile.getValue(file)
                            stem.equals(shortId, ignoreCase = true) ||
                                stem.startsWith("${shortId}_", ignoreCase = true) ||
                                stem.startsWith("${shortId}-", ignoreCase = true)
                        }
                    }

                    if (matched != null) {
                        put(id, matched)
                    }
                }
            }
        }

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
            val imageAsset = if (obj.isNull("imageAsset")) {
                null
            } else {
                obj.optString("imageAsset", "")
                    .trim()
                    .takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            }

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
                dominantColorHex = colorLong,
                imageAsset = imageAsset
            )
        }

        /**
         * Library lookups by plant name are read often (every detail screen, every
         * identify result) and the bundled library never changes at runtime, so the
         * answer is cached in memory for a few minutes. [clearMatchCache] drops it when
         * the library is reloaded or the user's data changes.
         */
        private const val NO_MATCH = "\u0000none"
        private const val MATCH_CACHE_TTL_MS = 10L * 60L * 1000L
        private val matchCache = ExpiringCache<String, String>(MATCH_CACHE_TTL_MS, maxEntries = 64)

        fun clearMatchCache() {
            matchCache.clear()
        }

        fun findBestMatchSync(
            all: List<LibraryPlant>,
            arabicName: String,
            englishName: String = "",
            scientificName: String = ""
        ): LibraryPlant? {
            if (all.isEmpty()) return null
            val cacheKey = buildString {
                append(all.size).append('|')
                append(PlantTipsCatalog.normalizeArabic(scientificName)).append('|')
                append(PlantTipsCatalog.normalizeArabic(englishName)).append('|')
                append(PlantTipsCatalog.normalizeArabic(arabicName))
            }
            matchCache.get(cacheKey)?.let { cachedId ->
                if (cachedId == NO_MATCH) return null
                all.firstOrNull { it.id == cachedId }?.let { return it }
            }
            val resolved = computeBestMatchSync(all, arabicName, englishName, scientificName)
            matchCache.put(cacheKey, resolved?.id ?: NO_MATCH)
            return resolved
        }

        private fun computeBestMatchSync(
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
