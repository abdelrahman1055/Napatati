package com.example.data

object PlantTipsCatalog {

    val defaultTips: List<PlantTipEntity> = listOf(
        PlantTipEntity(
            id = "basil",
            plantName = "ريحان",
            keywords = "ريحان,الريحان,حبق,basil",
            suggestedWateringDays = 2,
            suggestedFertilizingDays = 14,
            lightTip = "يحتاج إلى شمس مباشرة من 4 إلى 6 ساعات يومياً أو نافذة مشمسة جداً.",
            wateringTip = "حافظ على رطوبة التربة دون إغراقها، واسقِ عند جفاف السطح قليلاً.",
            careTip = "قصّ القمم النامية والأزهار المبكرة بانتظام لتشجيع نمو أوراق أكثر كثافة ونكهة."
        ),
        PlantTipEntity(
            id = "mint",
            plantName = "نعناع",
            keywords = "نعناع,النعناع,نعنع,mint",
            suggestedWateringDays = 2,
            suggestedFertilizingDays = 21,
            lightTip = "يفضّل شمس الصباح الخفيفة أو إضاءة ساطعة غير مباشرة.",
            wateringTip = "يحب الرطوبة المنتظمة؛ لا تترك التربة تجف بالكامل لفترات طويلة.",
            careTip = "يُنصح بزراعته في أصيص مستقل وتقليم السيقان الطويلة لتجديد الأوراق باستمرار."
        ),
        PlantTipEntity(
            id = "aloe",
            plantName = "صبار",
            keywords = "صبار,الصبار,ألوفيرا,الوفيرا,صباريات,aloe,cactus",
            suggestedWateringDays = 10,
            suggestedFertilizingDays = 45,
            lightTip = "يفضّل إضاءة قوية ساطعة أو شمس خفيفة غير حارقة.",
            wateringTip = "اترك التربة تجف تماماً قبل السقي؛ كثرة الماء تسبب تعفن الجذور.",
            careTip = "استخدم تربة رملية سريعة التصريف وأصيصاً به فتحات تصريف جيدة."
        ),
        PlantTipEntity(
            id = "pothos",
            plantName = "بوتس",
            keywords = "بوتس,البوتس,بوثوس,قلب عبدالوهاب,pothos",
            suggestedWateringDays = 5,
            suggestedFertilizingDays = 30,
            lightTip = "ينمو في الإضاءة المتوسطة إلى الساطعة غير المباشرة، ويتحمل الإضاءة الخافتة.",
            wateringTip = "اسقِ النبتة عندما يجف أعلى 3 سم من التربة.",
            careTip = "امسح الأوراق بقطعة قماش مبللة أسبوعياً لإزالة الغبار وتحسين النمو."
        ),
        PlantTipEntity(
            id = "lavender",
            plantName = "لافندر",
            keywords = "لافندر,اللافندر,خزامى,الخزامى,lavender",
            suggestedWateringDays = 4,
            suggestedFertilizingDays = 30,
            lightTip = "يعشق الشمس المباشرة لمدة لا تقل عن 6 ساعات يومياً.",
            wateringTip = "تجنب بلل الأوراق أثناء السقي، واسقِ التربة فقط عند جفاف سطحها.",
            careTip = "يحتاج إلى تهوية جيدة وتربة خفيفة جيدة التصريف للحفاظ على رائحته العطرية."
        ),
        PlantTipEntity(
            id = "jasmine",
            plantName = "فل",
            keywords = "فل,الفل,ياسمين,الياسمين,jasmine",
            suggestedWateringDays = 3,
            suggestedFertilizingDays = 14,
            lightTip = "يحتاج إلى إضاءة قوية مع شمس صباحية مباشرة ليزهر بكثافة.",
            wateringTip = "اسقِ بانتظام في الصيف مع تخفيف الري قليلاً في الشتاء.",
            careTip = "أزل الأزهار الذابلة وقلّم الأطراف بعد انتهاء موسم التزهير لتشجيع تفرعات جديدة."
        ),
        PlantTipEntity(
            id = "rosemary",
            plantName = "روزماري",
            keywords = "روزماري,الروزماري,اكليل الجبل,إكليل الجبل,حصلبان,rosemary",
            suggestedWateringDays = 4,
            suggestedFertilizingDays = 30,
            lightTip = "يفضّل شمساً مباشرة ساطعة وجوّاً دافئاً وجيد التهوية.",
            wateringTip = "يتحمل الجفاف الخفيف؛ لا تسقِ قبل جفاف الطبقة العليا من التربة.",
            careTip = "تقليم الأغصان الخشبية بلطف يحافظ على شكل الشجيرة ويزيد من كثافة الأوراق."
        ),
        PlantTipEntity(
            id = "monstera",
            plantName = "مونستيرا",
            keywords = "مونستيرا,المونستيرا,قفص صدري,القفص الصدري,monstera",
            suggestedWateringDays = 7,
            suggestedFertilizingDays = 30,
            lightTip = "إضاءة ساطعة غير مباشرة بعيداً عن أشعة الشمس الحارقة.",
            wateringTip = "اسقِ بعمق عند جفاف النصف العلوي من التربة وتخلص من الماء الزائد في الطبق.",
            careTip = "تحب الرطوبة المعتدلة؛ رش الأوراق برذاذ ماء خفيف بين الحين والآخر."
        ),
        PlantTipEntity(
            id = "snake_plant",
            plantName = "جلد النمر",
            keywords = "جلد النمر,سانسيفيريا,السنسفيرا,لسان الحماة,snake plant",
            suggestedWateringDays = 12,
            suggestedFertilizingDays = 45,
            lightTip = "نبتة مرنة تتحمل الإضاءة المنخفضة وتزدهر في الإضاءة المتوسطة.",
            wateringTip = "اسقِ فقط عند جفاف التربة بالكامل، فهي حساسة جداً للري الزائد.",
            careTip = "مناسبة لغرف النوم لأنها تتحمل قلة العناية وتنقي الهواء."
        ),
        PlantTipEntity(
            id = "rose",
            plantName = "ورد",
            keywords = "ورد,الورد,جوري,الجوري,ورد بلدي,rose",
            suggestedWateringDays = 2,
            suggestedFertilizingDays = 14,
            lightTip = "يحتاج إلى شمس مباشرة من 5 إلى 6 ساعات يومياً لتكوين البراعم.",
            wateringTip = "اسقِ عند قاعدة النبات في الصباح الباكر وتجنب تبليل الأوراق ليلاً.",
            careTip = "قصّ الورود الذابلة فوق أول ورقة خماسية لتنشيط الإزهار المستمر."
        ),
        PlantTipEntity(
            id = "peace_lily",
            plantName = "زنبق السلام",
            keywords = "زنبق السلام,زنبق,الأشرعة البيضاء,سباثيفيلوم,peace lily",
            suggestedWateringDays = 4,
            suggestedFertilizingDays = 30,
            lightTip = "إضاءة متوسطة غير مباشرة؛ الشمس المباشرة تحرق أطراف أوراقها.",
            wateringTip = "تدلي الأوراق البسيط علامة على العطش، وتستعيد حيويتها سريعاً بعد السقي.",
            careTip = "استخدم ماءً فاترًا مفلترًا أو مبيتًا لتجنب اصفرار أطراف الأوراق."
        ),
        PlantTipEntity(
            id = "ficus",
            plantName = "فيكس",
            keywords = "فيكس,الفيكس,نبات المطاط,المطاط,ficus,rubber plant",
            suggestedWateringDays = 6,
            suggestedFertilizingDays = 30,
            lightTip = "يحتاج إلى مكان مضيء بإضاءة غير مباشرة وثابتة.",
            wateringTip = "اسقِ عند جفاف أول 3 إلى 4 سم من التربة.",
            careTip = "لا تغيّر مكان الأصيص كثيراً لأنه حساس لتغير الإضاءة والتيارات الهوائية."
        ),
        PlantTipEntity(
            id = "zz_plant",
            plantName = "زاميا",
            keywords = "زاميا,الزاميا,zz,ززاميا",
            suggestedWateringDays = 14,
            suggestedFertilizingDays = 60,
            lightTip = "تتحمل الإضاءة الخافتة وتنمو بشكل أفضل في الإضاءة المتوسطة غير المباشرة.",
            wateringTip = "تخزن الماء في جذورها؛ يكفي سقيها كل أسبوعين أو عند جفاف التربة تماماً.",
            careTip = "مثالية للمبتدئين والمكاتب وتنمو ببطء وأناقة بأقل مجهود."
        ),
        PlantTipEntity(
            id = "thyme",
            plantName = "زعتر",
            keywords = "زعتر,الزعتر,thyme",
            suggestedWateringDays = 4,
            suggestedFertilizingDays = 30,
            lightTip = "يحتاج إلى شمس قوية مباشرة ليبقى عطرياً ومتماسكاً.",
            wateringTip = "يفضّل التربة الجافة نسبياً؛ اسقِ فقط عند جفاف السطح.",
            careTip = "اقطف الأعواد العلوية بانتظام للاستخدام اليومي وتحفيز نمو جديد."
        ),
        PlantTipEntity(
            id = "orchid",
            plantName = "أوركيد",
            keywords = "أوركيد,اوركيد,الأوركيد,سحلب,orchid",
            suggestedWateringDays = 7,
            suggestedFertilizingDays = 21,
            lightTip = "إضاءة ساطعة مرشّحة بدون شمس مباشرة.",
            wateringTip = "اسقِ بلطف عندما تجف لحاءات الزراعة وتصبح الجذور فضية اللون.",
            careTip = "تجنب تجمع الماء في قلب الأوراق ووفّر تهوية لطيفة حول الجذور."
        ),
        PlantTipEntity(
            id = "coleus",
            plantName = "سجادة",
            keywords = "سجادة,السجادة,كوليوس,الكوليوس,coleus",
            suggestedWateringDays = 2,
            suggestedFertilizingDays = 14,
            lightTip = "إضاءة ساطعة غير مباشرة للحفاظ على ألوان أوراقها الزاهية.",
            wateringTip = "تحتاج تربة رطبة باستمرار دون تشبع بالماء.",
            careTip = "قم بإزالة السنابل الزهرية بمجرد ظهورها لتبقى الأوراق كثيفة وملونة."
        )
    )

    fun normalizeArabic(text: String): String {
        return text.trim()
            .lowercase()
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace("ال", "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /** Answers are cached in memory for a few minutes; cleared when the tips change. */
    private const val TIP_MATCH_CACHE_TTL_MS = 10L * 60L * 1000L
    private val tipMatchCache = ExpiringCache<String, String>(TIP_MATCH_CACHE_TTL_MS, maxEntries = 64)
    private const val NO_TIP = ""

    fun clearMatchCache() {
        tipMatchCache.clear()
    }

    fun findBestMatch(queryName: String, tips: List<PlantTipEntity>): PlantTipEntity? {
        val normalizedQuery = normalizeArabic(queryName)
        if (normalizedQuery.length < 2 || tips.isEmpty()) return null
        val cacheKey = "${tips.size}|$normalizedQuery"
        tipMatchCache.get(cacheKey)?.let { cachedId ->
            if (cachedId == NO_TIP) return null
            tips.firstOrNull { it.id == cachedId }?.let { return it }
        }
        val resolved = computeBestMatch(normalizedQuery, tips)
        tipMatchCache.put(cacheKey, resolved?.id ?: NO_TIP)
        return resolved
    }

    private fun computeBestMatch(
        normalizedQuery: String,
        tips: List<PlantTipEntity>
    ): PlantTipEntity? {

        // Exact keyword match first
        for (tip in tips) {
            val keywords = tip.keywords.split(",").map { normalizeArabic(it) }
            if (keywords.any { it == normalizedQuery }) {
                return tip
            }
        }

        // Substring / partial word match
        for (tip in tips) {
            val keywords = tip.keywords.split(",").map { normalizeArabic(it) }
            if (keywords.any { kw ->
                    kw.isNotEmpty() && (normalizedQuery.contains(kw) || kw.contains(normalizedQuery))
                }
            ) {
                return tip
            }
        }

        return null
    }
}
