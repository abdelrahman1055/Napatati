package com.example.data

import com.example.i18n.AppLanguage
import java.util.Calendar

enum class CalendarCategory {
    ALL,
    VEGETABLES,
    FRUITS,
    ORNAMENTALS,
    HERBS
}

enum class CalendarActivityType {
    ALL,
    PLANT,
    PRUNE,
    FERTILIZE,
    HARVEST
}

enum class CalendarSeasonFilter(val months: List<Int>) {
    ALL((1..12).toList()),
    SPRING(listOf(3, 4, 5)),
    SUMMER(listOf(6, 7, 8)),
    AUTUMN(listOf(9, 10, 11)),
    WINTER(listOf(12, 1, 2))
}

data class EgyptPlantingEntry(
    val id: String,
    val name: String,
    val categoryType: CalendarCategory,
    val category: String,
    val plantMonths: List<Int>,
    val pruneMonths: List<Int>,
    val fertilizeMonths: List<Int>,
    val harvestMonths: List<Int>,
    val plantingWindow: String,
    val plantingMethod: String,
    val seedDepth: String,
    val germinationDuration: String,
    val wateringGuide: String,
    val sunRequirement: String,
    val soilType: String,
    val spacing: String,
    val growthDuration: String,
    val commonPestsAndDiseases: String,
    val defaultWateringDays: Int,
    val defaultFertilizingDays: Int
) {
    val suitableMonths: List<Int> get() = plantMonths
}

object EgyptPlantingCalendar {

    val monthNames: List<Pair<Int, String>> = listOf(
        1 to "يناير",
        2 to "فبراير",
        3 to "مارس",
        4 to "أبريل",
        5 to "مايو",
        6 to "يونيو",
        7 to "يوليو",
        8 to "أغسطس",
        9 to "سبتمبر",
        10 to "أكتوبر",
        11 to "نوفمبر",
        12 to "ديسمبر"
    )

    private val englishMonthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val frenchMonthNames = listOf(
        "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
        "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    )

    fun currentMonthNumber(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.MONTH) + 1
    }

    fun currentYearNumber(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.YEAR)
    }

    fun monthName(month: Int, language: AppLanguage = AppLanguage.EGYPTIAN_ARABIC): String {
        val index = (month - 1).coerceIn(0, 11)
        return when (language) {
            AppLanguage.EGYPTIAN_ARABIC, AppLanguage.STANDARD_ARABIC -> monthNames[index].second
            AppLanguage.ENGLISH -> englishMonthNames[index]
            AppLanguage.FRENCH -> frenchMonthNames[index]
        }
    }

    fun daysInMonth(year: Int, month1Based: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * Returns 0-indexed offset starting Saturday (Sat=0, Sun=1, ..., Fri=6) for Arabic/Egypt week display,
     * or Monday-first for Western languages.
     */
    fun firstDayOffsetInWeek(year: Int, month1Based: Int, saturdayStart: Boolean): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1 .. Sat=7
        return if (saturdayStart) {
            when (dayOfWeek) {
                Calendar.SATURDAY -> 0
                Calendar.SUNDAY -> 1
                Calendar.MONDAY -> 2
                Calendar.TUESDAY -> 3
                Calendar.WEDNESDAY -> 4
                Calendar.THURSDAY -> 5
                else -> 6
            }
        } else {
            when (dayOfWeek) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
        }
    }

    fun filterEntries(
        month: Int,
        category: CalendarCategory = CalendarCategory.ALL,
        season: CalendarSeasonFilter = CalendarSeasonFilter.ALL,
        activity: CalendarActivityType = CalendarActivityType.ALL
    ): List<EgyptPlantingEntry> {
        if (season != CalendarSeasonFilter.ALL && month !in season.months) {
            return emptyList()
        }
        return entries.filter { entry ->
            val categoryOk = category == CalendarCategory.ALL || entry.categoryType == category
            val activityOk = when (activity) {
                CalendarActivityType.ALL ->
                    month in entry.plantMonths ||
                        month in entry.pruneMonths ||
                        month in entry.fertilizeMonths ||
                        month in entry.harvestMonths
                CalendarActivityType.PLANT -> month in entry.plantMonths
                CalendarActivityType.PRUNE -> month in entry.pruneMonths
                CalendarActivityType.FERTILIZE -> month in entry.fertilizeMonths
                CalendarActivityType.HARVEST -> month in entry.harvestMonths
            }
            categoryOk && activityOk
        }.sortedByDescending { month in it.plantMonths }
    }

    // Legacy compatibility helper used by unit tests
    fun plantsForMonth(month: Int, category: String = "الكل"): List<EgyptPlantingEntry> {
        return entries.filter { entry ->
            val inMonth = month in entry.suitableMonths
            val matchesCat = category == "الكل" || entry.category == category
            inMonth && matchesCat
        }
    }

    val entries: List<EgyptPlantingEntry> = listOf(
        // ==================== أعشاب (HERBS) ====================
        EgyptPlantingEntry(
            id = "eg_mint",
            name = "نعناع",
            categoryType = CalendarCategory.HERBS,
            category = "أعشاب",
            plantMonths = listOf(2, 3, 4, 5, 9, 10, 11),
            pruneMonths = listOf(4, 5, 6, 7, 8, 9),
            fertilizeMonths = listOf(3, 4, 5, 9, 10),
            harvestMonths = listOf(4, 5, 6, 7, 8, 9, 10, 11),
            plantingWindow = "فبراير – مايو وسبتمبر – نوفمبر",
            plantingMethod = "ازرع عقل طرية أو شتلة في أصيص لوحده عشان جذوره بتنتشر بسرعة.",
            seedDepth = "0.5 سم للبذور (أو 4 سم للعقلة)",
            germinationDuration = "10 - 14 يوم",
            wateringGuide = "يحب التربة رطبة باستمرار بدون غرق، اسقيه كل يومين تقريباً في الجو المعتدل.",
            sunRequirement = "شمس الصبح 4 ساعات أو ضوء ساطع غير مباشر في حر الصيف.",
            soilType = "تربة خفيفة غنية بالكمبوست مع تصريف ممتاز.",
            spacing = "20 - 25 سم بين كل شتلة والتانية.",
            growthDuration = "45 - 60 يوم لأول قطفة وفيرة.",
            commonPestsAndDiseases = "حشرة المن والبياض الدقيقي لو الرطوبة عالية والتهوية ضعيفة.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_basil",
            name = "ريحان",
            categoryType = CalendarCategory.HERBS,
            category = "أعشاب",
            plantMonths = listOf(3, 4, 5, 6, 7, 8, 9),
            pruneMonths = listOf(5, 6, 7, 8, 9),
            fertilizeMonths = listOf(4, 5, 6, 7, 8),
            harvestMonths = listOf(5, 6, 7, 8, 9, 10),
            plantingWindow = "مارس – سبتمبر (يحب الدفء)",
            plantingMethod = "انثر البذور على تربة رطبة واضغطها ضغطة خفيفة جداً وقص الأزهار أول ما تطلع عشان يفرّع.",
            seedDepth = "0.5 سم",
            germinationDuration = "5 - 10 أيام",
            wateringGuide = "اسقيه لما وش التربة ينشف شوية، ما تعرّضهوش لعطش طويل.",
            sunRequirement = "شمس مباشرة 5 - 6 ساعات يومياً.",
            soilType = "خليط بيتموس وطمي وبيرلايت جيد التصريف.",
            spacing = "20 - 30 سم.",
            growthDuration = "50 - 65 يوم.",
            commonPestsAndDiseases = "ذبول الجذور من كتر المية وحشرة الذبابة البيضاء.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_parsley",
            name = "بقدونس",
            categoryType = CalendarCategory.HERBS,
            category = "أعشاب",
            plantMonths = listOf(1, 2, 3, 9, 10, 11, 12),
            pruneMonths = listOf(1, 2, 3, 4, 11, 12),
            fertilizeMonths = listOf(2, 3, 10, 11),
            harvestMonths = listOf(1, 2, 3, 4, 5, 11, 12),
            plantingWindow = "سبتمبر – مارس (جو معتدل/شتوي)",
            plantingMethod = "انقع البذور 12 ساعة في ماء فاتر قبل الزراعة لتسريع الإنبات، وازرعه في حوض بعمق 20 سم.",
            seedDepth = "1 سم",
            germinationDuration = "14 - 21 يوم",
            wateringGuide = "رطوبة معتدلة ومنتظمة؛ اسقيه كل يومين أو تلاتة.",
            sunRequirement = "شمس لطيفة 4 - 5 ساعات أو نصف ظل.",
            soilType = "تربة خصبة متجددة التصريف.",
            spacing = "10 - 15 سم.",
            growthDuration = "65 - 80 يوم.",
            commonPestsAndDiseases = "تبقع الأوراق والديدان الورقية.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_coriander",
            name = "كزبرة",
            categoryType = CalendarCategory.HERBS,
            category = "أعشاب",
            plantMonths = listOf(1, 2, 3, 9, 10, 11, 12),
            pruneMonths = listOf(2, 3, 11, 12),
            fertilizeMonths = listOf(2, 10, 11),
            harvestMonths = listOf(1, 2, 3, 4, 11, 12),
            plantingWindow = "سبتمبر – مارس",
            plantingMethod = "اكسر البذور نصين برفق قبل الزراعة وانثرها في التربة الرطبة.",
            seedDepth = "1 - 1.5 سم",
            germinationDuration = "7 - 12 يوم",
            wateringGuide = "ري معتدل كل 2 - 3 أيام بدون إغراق.",
            sunRequirement = "شمس صباحية 4 ساعات.",
            soilType = "تربة خفيفة رملية أو خليط بيتموس.",
            spacing = "10 سم.",
            growthDuration = "40 - 55 يوم.",
            commonPestsAndDiseases = "حشرة المن والبياض الزغبي.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_dill",
            name = "شبت",
            categoryType = CalendarCategory.HERBS,
            category = "أعشاب",
            plantMonths = listOf(1, 2, 3, 9, 10, 11, 12),
            pruneMonths = listOf(2, 3, 11, 12),
            fertilizeMonths = listOf(2, 10, 11),
            harvestMonths = listOf(1, 2, 3, 4, 11, 12),
            plantingWindow = "سبتمبر – مارس",
            plantingMethod = "يتزرع بالبذور مباشرة في مكانه الدائم ومبيحبش النقل.",
            seedDepth = "0.5 - 1 سم",
            germinationDuration = "10 - 14 يوم",
            wateringGuide = "اسقيه كل 2 - 3 أيام بانتظام.",
            sunRequirement = "شمس مباشرة 5 - 6 ساعات.",
            soilType = "تربة خفيفة جيدة الصرف.",
            spacing = "15 سم.",
            growthDuration = "45 - 60 يوم.",
            commonPestsAndDiseases = "المن وعفن الساق لو التربة طينية تقيلة.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_rosemary",
            name = "إكليل الجبل (روزماري)",
            categoryType = CalendarCategory.HERBS,
            category = "أعشاب",
            plantMonths = listOf(2, 3, 4, 9, 10, 11),
            pruneMonths = listOf(3, 4, 9, 10),
            fertilizeMonths = listOf(3, 5, 9),
            harvestMonths = (1..12).toList(),
            plantingWindow = "الربيع والخريف",
            plantingMethod = "ينجح بالعقل الطرفية بسهولة؛ حط العقلة في تربة رملية خفيفة.",
            seedDepth = "5 سم للعقلة",
            germinationDuration = "14 - 28 يوم للتجذير",
            wateringGuide = "يحب التربة تنشف بين الريات؛ اسقيه كل 4 - 5 أيام.",
            sunRequirement = "شمس كاملة 6 ساعات يومياً.",
            soilType = "تربة رملية سريعة التصريف.",
            spacing = "30 - 40 سم.",
            growthDuration = "80 - 90 يوم.",
            commonPestsAndDiseases = "عفن الجذور من الري الزيادة والعنكبوت الأحمر.",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_thyme",
            name = "زعتر",
            categoryType = CalendarCategory.HERBS,
            category = "أعشاب",
            plantMonths = listOf(2, 3, 4, 9, 10, 11),
            pruneMonths = listOf(4, 5, 9),
            fertilizeMonths = listOf(3, 4, 9),
            harvestMonths = (1..12).toList(),
            plantingWindow = "فبراير – أبريل وسبتمبر – نوفمبر",
            plantingMethod = "ازرعه بالشتلات أو العقل في أصيص فخار عشان التهوية.",
            seedDepth = "0.5 سم للبذور",
            germinationDuration = "12 - 18 يوم",
            wateringGuide = "يتحمل الجفاف؛ اسقيه كل 4 أيام لما التربة تنشف.",
            sunRequirement = "شمس مباشرة 5 - 6 ساعات.",
            soilType = "تربة خفيفة رملية جيدة التصريف.",
            spacing = "25 سم.",
            growthDuration = "60 - 75 يوم.",
            commonPestsAndDiseases = "تعفن الجذور لو المية بتتجمع تحت الأصيص.",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_chamomile",
            name = "بابونج (كاموميل)",
            categoryType = CalendarCategory.HERBS,
            category = "أعشاب",
            plantMonths = listOf(10, 11, 12, 1),
            pruneMonths = listOf(3, 4),
            fertilizeMonths = listOf(11, 12, 2),
            harvestMonths = listOf(3, 4, 5),
            plantingWindow = "أكتوبر – يناير",
            plantingMethod = "انثر البذور على سطح التربة بدون تغطية عميقة لأنها محتاجة ضوء للإنبات.",
            seedDepth = "0.2 سم (سطحي)",
            germinationDuration = "7 - 12 يوم",
            wateringGuide = "رش خفيف كل 2 - 3 أيام.",
            sunRequirement = "شمس شتوية لطيفة 4 - 5 ساعات.",
            soilType = "تربة خفيفة معتدلة الخصوبة.",
            spacing = "15 - 20 سم.",
            growthDuration = "65 - 85 يوم لتفتيح الأزهار.",
            commonPestsAndDiseases = "حشرة المن والبياض الدقيقي.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 21
        ),

        // ==================== خضار (VEGETABLES) ====================
        EgyptPlantingEntry(
            id = "eg_arugula",
            name = "جرجير",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(1, 2, 3, 4, 9, 10, 11, 12),
            pruneMonths = listOf(2, 3, 10, 11, 12),
            fertilizeMonths = listOf(1, 2, 10, 11),
            harvestMonths = listOf(1, 2, 3, 4, 5, 10, 11, 12),
            plantingWindow = "أغلب السنة عدا حر يوليو وأغسطس",
            plantingMethod = "انثر البذور في حوض مستطيل وغطيها بطبقة رقيقة جداً ورشها برذاذ ماء.",
            seedDepth = "0.5 - 1 سم",
            germinationDuration = "3 - 6 أيام",
            wateringGuide = "ري خفيف يوم بعد يوم عشان الورق يفضل طري ومش حراق بزيادة.",
            sunRequirement = "شمس 4 ساعات أو إضاءة قوية.",
            soilType = "تربة خصبة خفيفة.",
            spacing = "5 - 8 سم.",
            growthDuration = "25 - 35 يوم للقطف.",
            commonPestsAndDiseases = "الخنفساء البرغوثية وحشرة المن.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_molokhia",
            name = "ملوخية",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(3, 4, 5, 6, 7, 8),
            pruneMonths = listOf(5, 6, 7, 8),
            fertilizeMonths = listOf(4, 5, 6, 7),
            harvestMonths = listOf(5, 6, 7, 8, 9),
            plantingWindow = "مارس – أغسطس (نبات صيفي)",
            plantingMethod = "انثر البذور في تربة رطبة في مكان مشمس ومكشوف.",
            seedDepth = "1 سم",
            germinationDuration = "4 - 7 أيام",
            wateringGuide = "اسقيها كل يومين في الصيف بانتظام.",
            sunRequirement = "شمس كاملة 6+ ساعات.",
            soilType = "تربة طينية رملية خصبة.",
            spacing = "5 - 10 سم.",
            growthDuration = "40 - 50 يوم.",
            commonPestsAndDiseases = "العنكبوت الأحمر ودودة ورق القطن.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_tomato",
            name = "طماطم شيري",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(2, 3, 4, 8, 9, 10),
            pruneMonths = listOf(4, 5, 10, 11),
            fertilizeMonths = listOf(3, 4, 5, 9, 10, 11),
            harvestMonths = listOf(1, 5, 6, 7, 11, 12),
            plantingWindow = "العروة الصيفية (فبراير–أبريل) والنيلية (أغسطس–أكتوبر)",
            plantingMethod = "ابدأ بالبذور في صينية ثم انقل الشتلة لأصيص عميق 30 سم مع سنّادة خشب.",
            seedDepth = "0.5 - 1 سم",
            germinationDuration = "6 - 10 أيام",
            wateringGuide = "ري منتظم كل 2 - 3 أيام مع عدم تبليل الأوراق.",
            sunRequirement = "شمس مباشرة 6 - 8 ساعات.",
            soilType = "تربة غنية جداً بالكمبوست جيدة التصريف.",
            spacing = "40 - 50 سم.",
            growthDuration = "70 - 85 يوم.",
            commonPestsAndDiseases = "الذبابة البيضاء، الندوة المبكرة، وعفن الطرف الزهري من نقص الكالسيوم.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_chili",
            name = "فلفل رومي وحار",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(2, 3, 4, 5, 8, 9),
            pruneMonths = listOf(4, 5, 9),
            fertilizeMonths = listOf(3, 4, 5, 6, 9, 10),
            harvestMonths = listOf(5, 6, 7, 8, 10, 11, 12),
            plantingWindow = "فبراير – مايو وأغسطس – سبتمبر",
            plantingMethod = "ازرع الشتلات في أصيص عميق 25 - 30 سم في البلكونة المشمسة.",
            seedDepth = "0.5 سم",
            germinationDuration = "10 - 15 يوم",
            wateringGuide = "اسقيه كل 2 - 3 أيام وخلي التربة رطبة بس مش مغرّقة.",
            sunRequirement = "شمس مباشرة 6 ساعات يومياً.",
            soilType = "خليط طمي وكمبوست وبيرلايت.",
            spacing = "35 - 40 سم.",
            growthDuration = "75 - 90 يوم.",
            commonPestsAndDiseases = "حشرة المن والتربس والعنكبوت الأحمر.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_cucumber",
            name = "خيار",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(3, 4, 5, 8, 9),
            pruneMonths = listOf(4, 5, 9, 10),
            fertilizeMonths = listOf(4, 5, 9, 10),
            harvestMonths = listOf(5, 6, 7, 10, 11),
            plantingWindow = "مارس – مايو وأغسطس – سبتمبر",
            plantingMethod = "ازرع بذرتين في أصيص كبير مع شبكة تسلق.",
            seedDepth = "1.5 - 2 سم",
            germinationDuration = "4 - 7 أيام",
            wateringGuide = "يحب المية المنتظمة؛ اسقيه كل يومين.",
            sunRequirement = "شمس 6 ساعات يومياً.",
            soilType = "تربة خصبة غنية بالمادة العضوية.",
            spacing = "30 - 40 سم.",
            growthDuration = "50 - 65 يوم.",
            commonPestsAndDiseases = "البياض الدقيقي والذبابة البيضاء.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_eggplant",
            name = "باذنجان",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(2, 3, 4, 8, 9),
            pruneMonths = listOf(5, 6, 10),
            fertilizeMonths = listOf(3, 4, 5, 9, 10),
            harvestMonths = listOf(5, 6, 7, 8, 11, 12),
            plantingWindow = "فبراير – أبريل وأغسطس – سبتمبر",
            plantingMethod = "نقل الشتلات لأصيص كبير عميق مع تعرض كامل للشمس.",
            seedDepth = "1 سم",
            germinationDuration = "8 - 14 يوم",
            wateringGuide = "ري منتظم كل 2 - 3 أيام.",
            sunRequirement = "شمس كاملة 6 - 8 ساعات.",
            soilType = "تربة خصبة جيدة الصرف.",
            spacing = "45 سم.",
            growthDuration = "80 - 95 يوم.",
            commonPestsAndDiseases = "العنكبوت الأحمر وخنفساء الباذنجان.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_okra",
            name = "بامية",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(3, 4, 5, 6),
            pruneMonths = listOf(7, 8),
            fertilizeMonths = listOf(4, 5, 6),
            harvestMonths = listOf(6, 7, 8, 9),
            plantingWindow = "مارس – يونيو",
            plantingMethod = "انقع البذور 24 ساعة في الماء وازرعها مباشرة في مكان مشمس وحار.",
            seedDepth = "2 سم",
            germinationDuration = "5 - 8 أيام",
            wateringGuide = "كل 3 أيام في الجو المعتدل وكل يومين في الحر.",
            sunRequirement = "شمس قوية طول اليوم.",
            soilType = "تربة طينية خصبة جيدة التهوية.",
            spacing = "30 - 40 سم.",
            growthDuration = "55 - 65 يوم.",
            commonPestsAndDiseases = "حشرة المن والبياض الدقيقي.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_lettuce",
            name = "خس بلدي وكابوتشا",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(9, 10, 11, 12, 1),
            pruneMonths = listOf(11, 12, 1, 2),
            fertilizeMonths = listOf(10, 11, 12),
            harvestMonths = listOf(11, 12, 1, 2, 3),
            plantingWindow = "سبتمبر – يناير (محصول شتوي)",
            plantingMethod = "تغطية خفيفة للبذور أو شتلات صغيرة في أحواض عريضة.",
            seedDepth = "0.5 سم",
            germinationDuration = "5 - 8 أيام",
            wateringGuide = "تربة رطبة باستمرار، اسقيه كل 2 - 3 أيام.",
            sunRequirement = "شمس شتوية لطيفة 4 - 5 ساعات.",
            soilType = "تربة هشة غنية بالسماد العضوي.",
            spacing = "25 سم.",
            growthDuration = "55 - 70 يوم.",
            commonPestsAndDiseases = "الحلزونات والمن وعفن القاعدة.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_spinach",
            name = "سبانخ",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(9, 10, 11, 12, 1),
            pruneMonths = listOf(11, 12, 1),
            fertilizeMonths = listOf(10, 11, 12),
            harvestMonths = listOf(11, 12, 1, 2, 3),
            plantingWindow = "سبتمبر – يناير",
            plantingMethod = "ازرع البذور في سطور بحوض عمق 20 سم في الجو البارد.",
            seedDepth = "1.5 سم",
            germinationDuration = "6 - 10 أيام",
            wateringGuide = "ري معتدل كل 3 أيام.",
            sunRequirement = "شمس معتدلة 4 ساعات.",
            soilType = "تربة خصبة غنية بالنيتروجين.",
            spacing = "10 - 15 سم.",
            growthDuration = "45 - 55 يوم.",
            commonPestsAndDiseases = "صانعات الأنفاق والبياض الزغبي.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_green_onion",
            name = "بصل أخضر",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(1, 2, 3, 9, 10, 11, 12),
            pruneMonths = listOf(2, 3, 11, 12),
            fertilizeMonths = listOf(10, 11, 2),
            harvestMonths = listOf(1, 2, 3, 4, 11, 12),
            plantingWindow = "سبتمبر – مارس",
            plantingMethod = "اغرس بصيلات صغيرة أو قواعد البصل الأخضر بحيث الجذر لتحت والبرعم لفوق.",
            seedDepth = "3 - 4 سم للبصيلات",
            germinationDuration = "4 - 7 أيام",
            wateringGuide = "كل 3 أيام بكمية معتدلة.",
            sunRequirement = "شمس 4 - 5 ساعات.",
            soilType = "تربة خفيفة رملية طمية.",
            spacing = "8 - 10 سم.",
            growthDuration = "30 - 45 يوم.",
            commonPestsAndDiseases = "تربس البصل وعفن الرقبة من المية الكتير.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_radish",
            name = "فجل أحمر وأبيض",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(9, 10, 11, 12, 1, 2, 3),
            pruneMonths = listOf(),
            fertilizeMonths = listOf(10, 11, 1, 2),
            harvestMonths = listOf(10, 11, 12, 1, 2, 3, 4),
            plantingWindow = "سبتمبر – مارس",
            plantingMethod = "زراعة مباشرة للبذور في أصيص عمقه 20 سم؛ سهل وسريع جداً للمبتدئين.",
            seedDepth = "1 - 1.5 سم",
            germinationDuration = "3 - 5 أيام",
            wateringGuide = "انتظام الري كل يومين لمنع تشقق الجذور.",
            sunRequirement = "شمس 5 ساعات.",
            soilType = "تربة رملية مفككة خالية من الحصى.",
            spacing = "5 - 8 سم.",
            growthDuration = "25 - 35 يوم.",
            commonPestsAndDiseases = "خنفساء الأوراق والمن.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_peas",
            name = "بسلة",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(10, 11, 12),
            pruneMonths = listOf(1, 2),
            fertilizeMonths = listOf(11, 12, 1),
            harvestMonths = listOf(1, 2, 3, 4),
            plantingWindow = "أكتوبر – ديسمبر",
            plantingMethod = "اغرس البذور بجانب دعامة تتسلق عليها.",
            seedDepth = "2.5 - 3 سم",
            germinationDuration = "7 - 10 أيام",
            wateringGuide = "ري معتدل كل 4 أيام ويزداد وقت التزهير.",
            sunRequirement = "شمس شتوية كاملة 5 - 6 ساعات.",
            soilType = "تربة خفيفة جيدة الصرف.",
            spacing = "15 سم.",
            growthDuration = "65 - 80 يوم.",
            commonPestsAndDiseases = "البياض الدقيقي والمن.",
            defaultWateringDays = 4,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_zucchini",
            name = "كوسة",
            categoryType = CalendarCategory.VEGETABLES,
            category = "خضار",
            plantMonths = listOf(2, 3, 4, 8, 9, 10),
            pruneMonths = listOf(4, 5, 10),
            fertilizeMonths = listOf(3, 4, 9, 10),
            harvestMonths = listOf(4, 5, 6, 10, 11, 12),
            plantingWindow = "فبراير – أبريل وأغسطس – أكتوبر",
            plantingMethod = "ازرع بذرتين في أصيص كبير جداً (40 سم) لأن أوراقها بتكبر بسرعة.",
            seedDepth = "2 سم",
            germinationDuration = "4 - 7 أيام",
            wateringGuide = "اسقيها كل يومين - تلاتة عند الجذور فقط.",
            sunRequirement = "شمس كاملة 6 ساعات.",
            soilType = "تربة خصبة غنية بالكمبوست.",
            spacing = "50 - 60 سم.",
            growthDuration = "45 - 55 يوم.",
            commonPestsAndDiseases = "البياض الدقيقي وذبابة الثمار.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),

        // ==================== فواكه (FRUITS) ====================
        EgyptPlantingEntry(
            id = "eg_strawberry",
            name = "فراولة",
            categoryType = CalendarCategory.FRUITS,
            category = "فواكه",
            plantMonths = listOf(9, 10, 11),
            pruneMonths = listOf(1, 2, 5),
            fertilizeMonths = listOf(10, 11, 12, 1, 2, 3),
            harvestMonths = listOf(12, 1, 2, 3, 4, 5),
            plantingWindow = "سبتمبر – نوفمبر (شتلات)",
            plantingMethod = "ازرع الشتلة بحيث التاج (القلب) يكون فوق سطح التربة مش مدفون.",
            seedDepth = "تاج الشتلة على سطح التربة",
            germinationDuration = "7 - 14 يوم لتثبيت الشتلة",
            wateringGuide = "رطوبة معتدلة كل يومين مع الحذر من ملامسة المية للثمار.",
            sunRequirement = "شمس 5 - 6 ساعات يومياً.",
            soilType = "بيتموس + بيرلايت + كمبوست خفيف حامضي قليلاً.",
            spacing = "25 سم.",
            growthDuration = "60 - 75 يوم للإثمار.",
            commonPestsAndDiseases = "العنكبوت الأحمر وعفن الثمار الرمادي.",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_lemon",
            name = "ليمون قزمي (أصص)",
            categoryType = CalendarCategory.FRUITS,
            category = "فواكه",
            plantMonths = listOf(2, 3, 4, 9, 10),
            pruneMonths = listOf(2, 3, 9),
            fertilizeMonths = listOf(3, 4, 5, 6, 8, 9),
            harvestMonths = listOf(1, 2, 7, 8, 9, 10, 11, 12),
            plantingWindow = "فبراير – أبريل وسبتمبر – أكتوبر",
            plantingMethod = "اختر شتلة مطعّمة في أصيص كبير 45 - 50 سم بتصريف ممتاز.",
            seedDepth = "شتلة بارتفاع الأصيص",
            germinationDuration = "أسبوعين للتأقلم بعد الزراعة",
            wateringGuide = "اسقيه لما أول 5 سم من التربة ينشفوا (كل 3 - 5 أيام حسب الجو).",
            sunRequirement = "شمس مباشرة 6 - 8 ساعات.",
            soilType = "خليط طمي ورمل وكمبوست بنسبة متوازنة.",
            spacing = "شجرة واحدة لكل أصيص كبير.",
            growthDuration = "تثمر في أول سنة لو الشتلة مطعمة.",
            commonPestsAndDiseases = "صانعات الأنفاق في الأوراق الجديدة، المن، والبق الدقيقي.",
            defaultWateringDays = 4,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_fig",
            name = "تين برشومي (في أصص كبيرة)",
            categoryType = CalendarCategory.FRUITS,
            category = "فواكه",
            plantMonths = listOf(1, 2, 3, 11, 12),
            pruneMonths = listOf(1, 2),
            fertilizeMonths = listOf(3, 4, 5, 6),
            harvestMonths = listOf(6, 7, 8, 9, 10),
            plantingWindow = "يناير – مارس ونوفمبر – ديسمبر",
            plantingMethod = "يُزرع بالعقل الخشبية أو الشتلات في براميل/أصص عميقة على السطح.",
            seedDepth = "15 سم للعقلة",
            germinationDuration = "20 - 30 يوم للتوريق",
            wateringGuide = "ري غزير كل 4 - 5 أيام في الصيف ومرة كل أسبوع في الشتاء.",
            sunRequirement = "شمس كاملة طول النهار.",
            soilType = "تربة خصبة جيدة التصريف.",
            spacing = "برميل واحد لكل شجيرة.",
            growthDuration = "تنتج من السنة الأولى أو الثانية.",
            commonPestsAndDiseases = "حفار الساق وذبابة التين والصدأ.",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_pomegranate",
            name = "رمان قزمي",
            categoryType = CalendarCategory.FRUITS,
            category = "فواكه",
            plantMonths = listOf(2, 3, 11, 12),
            pruneMonths = listOf(1, 2),
            fertilizeMonths = listOf(3, 4, 5, 7),
            harvestMonths = listOf(8, 9, 10),
            plantingWindow = "فبراير – مارس ونوفمبر – ديسمبر",
            plantingMethod = "ازرع شتلة في أصيص 45 سم في بلكونة مشمسة أو سطح.",
            seedDepth = "مستوى تربة الشتلة",
            germinationDuration = "14 - 21 يوم للتجذير",
            wateringGuide = "كل 4 - 5 أيام بانتظام وقت الإزهار والعقد عشان الثمار ما تتشققش.",
            sunRequirement = "شمس مباشرة 6 ساعات على الأقل.",
            soilType = "تربة رملية طمية جيد التصريف.",
            spacing = "أصيص مستقل 45 سم.",
            growthDuration = "يزهر في الربيع ويُحصد أواخر الصيف.",
            commonPestsAndDiseases = "من الرمان وأبوالدقيق.",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_guava",
            name = "جوافة (شتلات)",
            categoryType = CalendarCategory.FRUITS,
            category = "فواكه",
            plantMonths = listOf(2, 3, 4, 9, 10),
            pruneMonths = listOf(2, 3),
            fertilizeMonths = listOf(3, 5, 8),
            harvestMonths = listOf(8, 9, 10, 11),
            plantingWindow = "الربيع وبداية الخريف",
            plantingMethod = "يناسبه الأسطح والأحواض الكبيرة المشمسة.",
            seedDepth = "على مستوى جذور الشتلة",
            germinationDuration = "14 - 21 يوم للتثبيت",
            wateringGuide = "كل 3 - 4 أيام في الصيف وأسبوعياً في الشتاء.",
            sunRequirement = "شمس مباشرة طول اليوم.",
            soilType = "تربة طينية رملية عميقة.",
            spacing = "1.5 - 2 متر في الأحواض الكبيرة.",
            growthDuration = "1 - 2 سنة للإثمار.",
            commonPestsAndDiseases = "ذبابة الفاكهة والبق الدقيقي.",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_grape",
            name = "عنب (للتكعيبة والأسطح)",
            categoryType = CalendarCategory.FRUITS,
            category = "فواكه",
            plantMonths = listOf(1, 2, 12),
            pruneMonths = listOf(1, 2),
            fertilizeMonths = listOf(3, 4, 5),
            harvestMonths = listOf(6, 7, 8, 9),
            plantingWindow = "ديسمبر – فبراير (فترة السكون الشتوي)",
            plantingMethod = "زراعة شتلات أو عقل خشبية مع توفير تكعيبة أو أسلاك للتسلق.",
            seedDepth = "15 - 20 سم للعقل",
            germinationDuration = "21 - 30 يوم في بداية الربيع",
            wateringGuide = "كل 4 - 5 أيام في الصيف، ويُقلل جداً وقت نضج العناقيد.",
            sunRequirement = "شمس قوية مباشرة.",
            soilType = "تربة عميقة جيدة الصرف.",
            spacing = "1.5 متر بين الكرمات.",
            growthDuration = "تثمر من السنة الثانية.",
            commonPestsAndDiseases = "البياض الدقيقي والزغبي وعنكبوت العنب.",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),

        // ==================== زينة (ORNAMENTALS) ====================
        EgyptPlantingEntry(
            id = "eg_pothos",
            name = "بوتس",
            categoryType = CalendarCategory.ORNAMENTALS,
            category = "زينة",
            plantMonths = (1..12).toList(),
            pruneMonths = listOf(3, 4, 5, 9, 10),
            fertilizeMonths = listOf(3, 4, 5, 6, 9, 10),
            harvestMonths = listOf(),
            plantingWindow = "طوال السنة داخل المنزل (الأفضل الربيع والخريف)",
            plantingMethod = "اقطع عقلة تحت العقدة وجذّرها في ماء أسبوعين ثم انقلها لبيتموس وبيرلايت.",
            seedDepth = "3 - 4 سم للعقلة",
            germinationDuration = "10 - 14 يوم للتجذير",
            wateringGuide = "اسقيه كل 5 أيام لما أول 3 سم من التربة تنشف.",
            sunRequirement = "إضاءة غير مباشرة متوسطة إلى قوية.",
            soilType = "بيتموس + بيرلايت + لحاء أو كوكوبيت.",
            spacing = "20 سم.",
            growthDuration = "سريع النمو في الربيع والصيف.",
            commonPestsAndDiseases = "اصفرار الأوراق السفلية من زيادة الري والبق الدقيقي.",
            defaultWateringDays = 5,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_rose",
            name = "ورد بلدي",
            categoryType = CalendarCategory.ORNAMENTALS,
            category = "زينة",
            plantMonths = listOf(1, 2, 3, 10, 11, 12),
            pruneMonths = listOf(1, 2, 10),
            fertilizeMonths = listOf(2, 3, 4, 5, 9, 10),
            harvestMonths = listOf(3, 4, 5, 6, 10, 11),
            plantingWindow = "أكتوبر – مارس (وتقليم شتوي في يناير/فبراير)",
            plantingMethod = "ازرعه في أصيص كبير في الشمس؛ قلم الأفرع الضعيفة في يناير لتحفيز ورد الربيع.",
            seedDepth = "على مستوى جذور الشتلة",
            germinationDuration = "14 - 21 يوم لتفتح براعم جديدة",
            wateringGuide = "اسقيه كل 3 أيام في الجو المعتدل وكل يومين في الحر.",
            sunRequirement = "شمس مباشرة 6 ساعات يومياً.",
            soilType = "طمي + رمل + كمبوست متحلل.",
            spacing = "40 سم.",
            growthDuration = "يزهر بغزارة في الربيع والخريف.",
            commonPestsAndDiseases = "حشرة المن والبياض الدقيقي وبقعة الورد السوداء.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_jasmine",
            name = "فل وياسمين بلدي",
            categoryType = CalendarCategory.ORNAMENTALS,
            category = "زينة",
            plantMonths = listOf(2, 3, 4, 9, 10),
            pruneMonths = listOf(2, 3, 10),
            fertilizeMonths = listOf(3, 4, 5, 6, 7, 8, 9),
            harvestMonths = listOf(5, 6, 7, 8, 9, 10),
            plantingWindow = "فبراير – أبريل وسبتمبر – أكتوبر",
            plantingMethod = "شتلة في أصيص 35 سم في بلكونة مشمسة مع دعم للياسمين المتسلق.",
            seedDepth = "مستوى جذر الشتلة",
            germinationDuration = "2 - 3 أسابيع للنمو النشط",
            wateringGuide = "كل 2 - 3 أيام في الصيف وكل 5 أيام في الشتاء.",
            sunRequirement = "شمس مباشرة 5 - 6 ساعات.",
            soilType = "تربة خصبة جيدة التصريف غنية بالحديد.",
            spacing = "45 - 50 سم.",
            growthDuration = "يزهر طوال الربيع والصيف.",
            commonPestsAndDiseases = "اصفرار الأوراق من نقص الحديد والبق الدقيقي.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_geranium",
            name = "جارونيا",
            categoryType = CalendarCategory.ORNAMENTALS,
            category = "زينة",
            plantMonths = listOf(2, 3, 4, 9, 10, 11),
            pruneMonths = listOf(3, 9, 10),
            fertilizeMonths = listOf(3, 4, 5, 10, 11),
            harvestMonths = listOf(),
            plantingWindow = "الربيع والخريف",
            plantingMethod = "تتكاثر بالعقل بسهولة؛ سيب العقلة تنشف يوم ثم اغرسها في تربة رملية.",
            seedDepth = "4 سم للعقلة",
            germinationDuration = "14 - 21 يوم للتجذير",
            wateringGuide = "اسقيها لما وش التربة ينشف (كل 3 - 4 أيام) عشان ما تتعفنش.",
            sunRequirement = "شمس الصبح 4 - 5 ساعات.",
            soilType = "رمل + بيتموس خفيف.",
            spacing = "25 سم.",
            growthDuration = "تزهر معظم السنة خصوصاً الربيع والشتاء المعتدل.",
            commonPestsAndDiseases = "فراشة الجارونيا وعفن الساق من الرطوبة الزايدة.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_aloe",
            name = "صبار ألوفيرا",
            categoryType = CalendarCategory.ORNAMENTALS,
            category = "زينة",
            plantMonths = (1..12).toList(),
            pruneMonths = listOf(3, 4, 9),
            fertilizeMonths = listOf(4, 6, 9),
            harvestMonths = (1..12).toList(),
            plantingWindow = "طوال السنة (يفضل الربيع لفصل الخلفات)",
            plantingMethod = "افصل الخلفات الجانبية وسيبها تنشف يومين ثم ازرعها في تربة الصبار.",
            seedDepth = "3 - 5 سم للخلفة",
            germinationDuration = "أسبوعين للاستقرار",
            wateringGuide = "اسقيه كل 10 - 14 يوم فقط بعد جفاف التربة بالكامل.",
            sunRequirement = "ضوء ساطع جداً أو شمس صبح خفيفة.",
            soilType = "60% رمل أو بيرلايت + 40% بيتموس.",
            spacing = "25 - 30 سم.",
            growthDuration = "نبات معمر بطيء النمو.",
            commonPestsAndDiseases = "تعفن القاعدة من الري المتكرر والبق الدقيقي.",
            defaultWateringDays = 10,
            defaultFertilizingDays = 45
        ),
        EgyptPlantingEntry(
            id = "eg_bougainvillea",
            name = "جهنمية",
            categoryType = CalendarCategory.ORNAMENTALS,
            category = "زينة",
            plantMonths = listOf(2, 3, 4, 9, 10),
            pruneMonths = listOf(2, 3, 11),
            fertilizeMonths = listOf(3, 5, 7, 9),
            harvestMonths = listOf(),
            plantingWindow = "الربيع وبداية الخريف",
            plantingMethod = "أصيص واسع ومشمس؛ تعطيش بسيط بين الريات بيشجع التزهير.",
            seedDepth = "مستوى جذر الشتلة",
            germinationDuration = "3 أسابيع للتثبيت",
            wateringGuide = "كل 4 - 5 أيام بعد جفاف السطح.",
            sunRequirement = "شمس كاملة قوية 6 - 8 ساعات.",
            soilType = "تربة خفيفة جيدة الصرف.",
            spacing = "50 سم.",
            growthDuration = "تزهر بغزارة في الصيف والخريف.",
            commonPestsAndDiseases = "حشرة المن ونقص التزهير لو المكان ضل.",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_marigold",
            name = "قطيفة (ماريجولد)",
            categoryType = CalendarCategory.ORNAMENTALS,
            category = "زينة",
            plantMonths = listOf(2, 3, 4, 8, 9, 10),
            pruneMonths = listOf(4, 5, 10, 11),
            fertilizeMonths = listOf(3, 4, 9, 10),
            harvestMonths = listOf(),
            plantingWindow = "فبراير – أبريل وأغسطس – أكتوبر",
            plantingMethod = "زراعة مباشرة للبذور في أصص البلكونة وتنفع كحماية طبيعية جنب الخضار ضد النيماتودا.",
            seedDepth = "0.5 سم",
            germinationDuration = "5 - 7 أيام",
            wateringGuide = "كل 2 - 3 أيام بدون رش المية على الزهور.",
            sunRequirement = "شمس مباشرة 5 - 6 ساعات.",
            soilType = "تربة عادية جيدة الصرف.",
            spacing = "20 سم.",
            growthDuration = "45 - 55 يوم للتزهير.",
            commonPestsAndDiseases = "العنكبوت الأحمر في الحر الشديد.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_petunia",
            name = "بيتونيا",
            categoryType = CalendarCategory.ORNAMENTALS,
            category = "زينة",
            plantMonths = listOf(9, 10, 11, 12, 1),
            pruneMonths = listOf(1, 2, 3),
            fertilizeMonths = listOf(11, 12, 1, 2, 3),
            harvestMonths = listOf(),
            plantingWindow = "سبتمبر – يناير (زهور شتوية)",
            plantingMethod = "ازرع شتلات أو بذور بدون دفن عميق في أصص معلقة أو أحواض.",
            seedDepth = "0.2 سم (سطحي)",
            germinationDuration = "7 - 12 يوم",
            wateringGuide = "ري معتدل كل 2 - 3 أيام.",
            sunRequirement = "شمس شتوية 5 ساعات.",
            soilType = "بيتموس + بيرلايت.",
            spacing = "20 سم.",
            growthDuration = "60 - 75 يوم للتزهير.",
            commonPestsAndDiseases = "حشرة المن والعفن الرمادي.",
            defaultWateringDays = 3,
            defaultFertilizingDays = 14
        )
    )
}
