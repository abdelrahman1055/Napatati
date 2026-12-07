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

        fun findBestMatchForDiagnosis(
            problems: List<PlantProblemEntry>,
            issueTitle: String,
            probableCause: String = "",
            treatmentSteps: List<String> = emptyList()
        ): PlantProblemEntry? {
            if (problems.isEmpty()) return null
            val queryText = PlantTipsCatalog.normalizeArabic(
                buildString {
                    append(issueTitle)
                    append(' ')
                    append(probableCause)
                    append(' ')
                    append(treatmentSteps.joinToString(" "))
                }
            )
            if (queryText.isBlank()) return problems.first()

            val conceptClusters: List<Pair<List<String>, List<String>>> = listOf(
                listOf("عفن جذور", "عفن الجذور", "تعفن الجذور", "root rot") to listOf("pr15", "pr48"),
                listOf("ري زائد", "إفراط الري", "غرق", "مية زيادة", "overwater") to listOf("pr48", "pr15", "pr01"),
                listOf("ري ناقص", "عطش", "جفاف التربة", "underwater", "bone dry") to listOf("pr49", "pr04", "pr16"),
                listOf("اصفرار", "بيصفر", "صفار", "كلوروز", "yellow", "chlorosis") to listOf("pr01", "pr02", "pr13"),
                listOf("ذبول", "دبلان", "تهدل", "wilt", "droop") to listOf("pr04", "pr49", "pr15"),
                listOf("حرق شمس", "حروق الشمس", "شمس حامية", "sunburn", "sunscald") to listOf("pr07", "pr39"),
                listOf("أطراف بنية", "بقع بنية", "تبقع", "leaf spot", "brown", "spot") to listOf("pr08", "pr03"),
                listOf("من", "المن", "aphid") to listOf("pr23"),
                listOf("عنكبوت أحمر", "أكاروس", "spider mite") to listOf("pr26"),
                listOf("بق دقيقي", "قطن أبيض", "mealybug") to listOf("pr24"),
                listOf("بياض دقيقي", "بودرة بيضا", "powdery mildew") to listOf("pr09"),
                listOf("صدأ", "فطر", "فطريات", "عفن", "fungus", "fungal", "rust", "mildew") to listOf("pr08", "pr09", "pr10", "pr32", "pr33"),
                listOf("ساق", "عفن الساق", "تقرح الساق", "stem rot", "stem") to listOf("pr45", "pr46", "pr47"),
                listOf("تربس", "thrips") to listOf("pr30"),
                listOf("ذبابة بيضاء", "whitefly") to listOf("pr27"),
                listOf("حشرة قشرية", "scale") to listOf("pr25"),
                listOf("دودة", "عروق", "تآكل", "caterpillar") to listOf("pr28")
            )

            // 1. Direct normalized cluster bonus check
            val titleNorm = PlantTipsCatalog.normalizeArabic(issueTitle)
            var best: PlantProblemEntry? = null
            var bestScore = Int.MIN_VALUE

            problems.forEach { entry ->
                var score = 0
                val entryTitleNorm = PlantTipsCatalog.normalizeArabic("${entry.title.arEg} ${entry.title.arStd} ${entry.title.en}")
                val entryBodyNorm = PlantTipsCatalog.normalizeArabic("${entry.summary.arEg} ${entry.summary.arStd} ${entry.summary.en}")

                entry.keywords.forEach { kw ->
                    val normKw = PlantTipsCatalog.normalizeArabic(kw)
                    if (normKw.length >= 2) {
                        if (titleNorm.contains(normKw)) score += 12
                        else if (queryText.contains(normKw)) score += 6
                    }
                }

                // Token overlap between diagnosis title and problem title
                titleNorm.split(' ')
                    .filter { it.length >= 3 }
                    .forEach { token ->
                        if (entryTitleNorm.contains(token)) score += 8
                        else if (entryBodyNorm.contains(token)) score += 3
                    }

                // Concept cluster boost
                conceptClusters.forEach { (triggers, preferredIds) ->
                    val matchedTriggerInTitle = triggers.any {
                        val t = PlantTipsCatalog.normalizeArabic(it)
                        t.isNotEmpty() && (titleNorm.contains(t) || queryText.contains(t))
                    }
                    if (matchedTriggerInTitle) {
                        val rank = preferredIds.indexOf(entry.id)
                        if (rank >= 0) {
                            score += (30 - rank * 6)
                        }
                    }
                }

                if (score > bestScore) {
                    bestScore = score
                    best = entry
                }
            }

            return if (bestScore > 0) best else problems.first()
        }
    }
}
