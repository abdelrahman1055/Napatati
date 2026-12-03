package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class PlantProblemsRepository(private val context: Context) {

    @Volatile
    private var cachedProblems: List<PlantProblemEntry>? = null

    suspend fun getAllProblems(): List<PlantProblemEntry> = withContext(Dispatchers.IO) {
        cachedProblems?.let { return@withContext it }
        val loaded = ASSET_FILES.flatMap { asset -> loadFromAsset(asset) }
        cachedProblems = loaded
        loaded
    }

    private fun loadFromAsset(assetName: String): List<PlantProblemEntry> {
        val raw = runCatching {
            context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return emptyList()
        return parseProblemsFromJson(raw)
    }

    companion object {
        internal val ASSET_FILES = listOf(
            "problems_leaves_roots.json",
            "problems_pests_growth_env.json"
        )

        fun parseProblemsFromJson(raw: String): List<PlantProblemEntry> {
            val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
            return buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    parseProblem(obj)?.let { add(it) }
                }
            }
        }

        private fun parseProblem(obj: JSONObject): PlantProblemEntry? {
            val id = obj.optString("id", "").trim()
            if (id.isEmpty()) return null
            val category = runCatching {
                ProblemCategory.valueOf(obj.optString("category", "LEAVES"))
            }.getOrDefault(ProblemCategory.LEAVES)

            return PlantProblemEntry(
                id = id,
                category = category,
                icon = obj.optString("icon", "🌿"),
                title = LocalizedText.fromJson(obj.optJSONObject("title")),
                summary = LocalizedText.fromJson(obj.optJSONObject("summary")),
                keywords = parseStringList(obj.optJSONArray("kw")),
                plantTags = parseStringList(obj.optJSONArray("plants")),
                probableCauses = parseLocalizedList(obj.optJSONArray("causes")),
                verificationChecks = parseChecks(obj.optJSONArray("checks")),
                treatmentSteps = parseLocalizedList(obj.optJSONArray("steps")),
                prevention = LocalizedText.fromJson(obj.optJSONObject("prev")),
                whenSpecialist = LocalizedText.fromJson(obj.optJSONObject("spec")),
                quizSignals = parseStringList(obj.optJSONArray("signals")).toSet()
            )
        }

        private fun parseStringList(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            return buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                }
            }
        }

        private fun parseLocalizedList(arr: JSONArray?): List<LocalizedText> {
            if (arr == null) return emptyList()
            return buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(LocalizedText.fromJson(it)) }
                }
            }
        }

        private fun parseChecks(arr: JSONArray?): List<YesNoCheck> {
            if (arr == null) return emptyList()
            return buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        YesNoCheck(
                            id = obj.optString("id", "c$i"),
                            question = LocalizedText.fromJson(obj)
                        )
                    )
                }
            }
        }

        fun matchesPlantName(entry: PlantProblemEntry, plantName: String): Boolean {
            val normPlant = PlantTipsCatalog.normalizeArabic(plantName)
            if (normPlant.isBlank()) return true
            if (entry.plantTags.any { tag ->
                    tag == "ALL" ||
                        normPlant.contains(PlantTipsCatalog.normalizeArabic(tag)) ||
                        PlantTipsCatalog.normalizeArabic(tag).contains(normPlant)
                }
            ) return true
            // Also check keywords
            return entry.keywords.any { kw ->
                val normKw = PlantTipsCatalog.normalizeArabic(kw)
                normKw.length >= 3 && normPlant.contains(normKw)
            }
        }
    }
}
