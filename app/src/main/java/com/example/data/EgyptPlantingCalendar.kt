package com.example.data

import java.util.Calendar

data class EgyptPlantingEntry(
    val id: String,
    val name: String,
    val category: String,
    val suitableMonths: List<Int>,
    val plantingMethod: String,
    val seedDepth: String,
    val germinationDuration: String,
    val defaultWateringDays: Int,
    val defaultFertilizingDays: Int
)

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

    val categories: List<String> = listOf(
        "الكل",
        "أعشاب وعطريات",
        "خضروات",
        "نباتات زينة"
    )

    fun currentMonthNumber(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.MONTH) + 1
    }

    fun monthName(month: Int): String {
        return monthNames.firstOrNull { it.first == month }?.second ?: ""
    }

    val entries: List<EgyptPlantingEntry> = listOf(
        EgyptPlantingEntry(
            id = "eg_mint",
            name = "نعناع",
            category = "أعشاب وعطريات",
            suitableMonths = listOf(2, 3, 4, 5, 9, 10, 11),
            plantingMethod = "تُزرع العُقل أو الشتلات في أصيص مستقل بتربة خفيفة رطبة في شمس الصباح أو إضاءة ساطعة.",
            seedDepth = "0.5 سم للبذور (أو 4 سم للعقلة)",
            germinationDuration = "10 - 14 يوماً",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_arugula",
            name = "جرجير",
            category = "خضروات",
            suitableMonths = listOf(1, 2, 3, 4, 9, 10, 11, 12),
            plantingMethod = "تُنثر البذور في أصيص مستطيل جيد التصريف وتُغطى بطبقة خفيفة من التربة مع رش لطيف بالماء.",
            seedDepth = "0.5 - 1 سم",
            germinationDuration = "3 - 6 أيام",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_parsley",
            name = "بقدونس",
            category = "خضروات",
            suitableMonths = listOf(1, 2, 3, 9, 10, 11, 12),
            plantingMethod = "تُنقع البذور في ماء فاتر 12 ساعة قبل الزراعة لتسريع الإنبات، ثم تُنثر في أصيص بعمق 20 سم.",
            seedDepth = "1 سم",
            germinationDuration = "14 - 21 يوماً",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_coriander",
            name = "كزبرة",
            category = "خضروات",
            suitableMonths = listOf(1, 2, 3, 9, 10, 11, 12),
            plantingMethod = "تُضغط البذور برفق لتنكسر نصفين قبل نثرها في التربة الخفيفة مع الحفاظ على رطوبتها.",
            seedDepth = "1 - 1.5 سم",
            germinationDuration = "7 - 12 يوماً",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_dill",
            name = "شبت",
            category = "خضروات",
            suitableMonths = listOf(1, 2, 3, 9, 10, 11, 12),
            plantingMethod = "تُزرع البذور مباشرة في الأصيص الدائم في مكان مشمس دون نقل الشتلات.",
            seedDepth = "0.5 - 1 سم",
            germinationDuration = "7 - 14 يوماً",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_basil",
            name = "ريحان",
            category = "أعشاب وعطريات",
            suitableMonths = listOf(3, 4, 5, 6, 7, 8, 9),
            plantingMethod = "تُزرع البذور أو الشتلات في مكان دافئ ومشمس 4-6 ساعات يومياً مع تربة جيدة التصريف.",
            seedDepth = "0.5 سم",
            germinationDuration = "5 - 10 أيام",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_spinach",
            name = "سبانخ",
            category = "خضروات",
            suitableMonths = listOf(10, 11, 12, 1, 2),
            plantingMethod = "تُزرع البذور في صفوف داخل أصيص متوسط العمق خلال الجو البارد والمعتدل.",
            seedDepth = "1.5 - 2 سم",
            germinationDuration = "6 - 10 أيام",
            defaultWateringDays = 3,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_lettuce",
            name = "خس",
            category = "خضروات",
            suitableMonths = listOf(9, 10, 11, 12, 1, 2),
            plantingMethod = "تُوضع البذور على سطح التربة مع تغطية خفيفة جداً لأنها تحتاج بعض الضوء للإنبات.",
            seedDepth = "0.5 سم",
            germinationDuration = "5 - 10 أيام",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_radish",
            name = "فجل",
            category = "خضروات",
            suitableMonths = listOf(1, 2, 3, 9, 10, 11, 12),
            plantingMethod = "تُزرع البذور مباشرة في تربة هشة مفككة مع ترك مسافة 5 سم بين كل نبتة.",
            seedDepth = "1 - 1.5 سم",
            germinationDuration = "3 - 5 أيام",
            defaultWateringDays = 2,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_fava",
            name = "فول أخضر",
            category = "خضروات",
            suitableMonths = listOf(10, 11, 12),
            plantingMethod = "تُزرع البذور مباشرة في أصيص عميق أو حديقة مشمسة في التربة الطينية الخفيفة.",
            seedDepth = "3 - 5 سم",
            germinationDuration = "7 - 10 أيام",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_strawberry",
            name = "فراولة",
            category = "خضروات",
            suitableMonths = listOf(9, 10, 11),
            plantingMethod = "تُزرع الشتلات في تربة خفيفة غنية بالكمبوست بحيث يكون تاج النبتة بمستوى سطح التربة.",
            seedDepth = "0.3 سم للبذور (أو شتلة)",
            germinationDuration = "10 - 14 يوماً",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_molokhia",
            name = "ملوخية",
            category = "خضروات",
            suitableMonths = listOf(3, 4, 5, 6, 7, 8),
            plantingMethod = "تُزرع البذور في الصيف والربيع بمكان مشمس جداً في تربة جيدة التهوية.",
            seedDepth = "1 - 1.5 سم",
            germinationDuration = "4 - 7 أيام",
            defaultWateringDays = 2,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_tomato",
            name = "طماطم شيري",
            category = "خضروات",
            suitableMonths = listOf(2, 3, 4, 8, 9, 10),
            plantingMethod = "تُزرع في أصيص عميق 30 سم على الأقل مع دعامة خشبية وتعريضها لشمس قوية.",
            seedDepth = "0.5 - 1 سم",
            germinationDuration = "6 - 10 أيام",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_pepper",
            name = "فلفل",
            category = "خضروات",
            suitableMonths = listOf(2, 3, 4, 8, 9),
            plantingMethod = "تُزرع البذور في صينية تشتيل ثم تُنقل لأصيص كبير في شمس دافئة.",
            seedDepth = "0.5 - 1 سم",
            germinationDuration = "10 - 15 يوماً",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_okra",
            name = "بامية",
            category = "خضروات",
            suitableMonths = listOf(3, 4, 5, 6, 7),
            plantingMethod = "تُنقع البذور 12 ساعة ثم تُزرع في شمس مباشرة وحرارة دافئة.",
            seedDepth = "2 - 2.5 سم",
            germinationDuration = "6 - 10 أيام",
            defaultWateringDays = 3,
            defaultFertilizingDays = 21
        ),
        EgyptPlantingEntry(
            id = "eg_zucchini",
            name = "كوسة",
            category = "خضروات",
            suitableMonths = listOf(2, 3, 4, 8, 9, 10),
            plantingMethod = "تُزرع بذرتان في أصيص واسع وعميق 35 سم في مكان مشمس جيد التهوية.",
            seedDepth = "2 - 3 سم",
            germinationDuration = "4 - 7 أيام",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_thyme",
            name = "زعتر",
            category = "أعشاب وعطريات",
            suitableMonths = listOf(2, 3, 4, 9, 10, 11),
            plantingMethod = "تُزرع البذور سطحياً أو بالعُقل في تربة رملية خفيفة جيدة التصريف وشمس مباشرة.",
            seedDepth = "0.3 - 0.5 سم",
            germinationDuration = "10 - 15 يوماً",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_rosemary",
            name = "روزماري",
            category = "أعشاب وعطريات",
            suitableMonths = listOf(2, 3, 4, 10, 11),
            plantingMethod = "يفضّل الزراعة بالعُقل أو الشتلات في تربة رملية جيدة التصريف ومكان مشمس.",
            seedDepth = "0.5 سم للبذور (5 سم للعقلة)",
            germinationDuration = "14 - 21 يوماً",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_lavender",
            name = "لافندر",
            category = "أعشاب وعطريات",
            suitableMonths = listOf(2, 3, 4, 10, 11),
            plantingMethod = "يُزرع في تربة خفيفة رملية وجيدة التصريف مع 6 ساعات شمس يومياً.",
            seedDepth = "0.3 - 0.5 سم",
            germinationDuration = "14 - 21 يوماً",
            defaultWateringDays = 4,
            defaultFertilizingDays = 30
        ),
        EgyptPlantingEntry(
            id = "eg_rose",
            name = "ورد بلدي",
            category = "نباتات زينة",
            suitableMonths = listOf(1, 2, 10, 11, 12),
            plantingMethod = "تُزرع الشتلات أو العُقل في أصيص كبير مع شمس مباشرة 5 ساعات يومياً.",
            seedDepth = "10 - 15 سم للعقلة",
            germinationDuration = "14 - 21 يوماً",
            defaultWateringDays = 2,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_jasmine",
            name = "فل",
            category = "نباتات زينة",
            suitableMonths = listOf(3, 4, 5, 9, 10),
            plantingMethod = "تُزرع الشتلات في تربة خصبة جيدة التصريف مع شمس صباحية دافئة.",
            seedDepth = "نفس عمق الكتلة الجذرية",
            germinationDuration = "10 - 14 يوماً للتأقلم",
            defaultWateringDays = 3,
            defaultFertilizingDays = 14
        ),
        EgyptPlantingEntry(
            id = "eg_pothos",
            name = "بوتس",
            category = "نباتات زينة",
            suitableMonths = (1..12).toList(),
            plantingMethod = "نبات داخلي يُزرع بالعُقل في الماء أو في تربة بيتموس خفيفة بإضاءة غير مباشرة.",
            seedDepth = "3 - 4 سم للعقلة",
            germinationDuration = "10 - 14 يوماً للتجذير",
            defaultWateringDays = 5,
            defaultFertilizingDays = 30
        )
    )

    fun plantsForMonth(month: Int, category: String = "الكل"): List<EgyptPlantingEntry> {
        return entries.filter { entry ->
            month in entry.suitableMonths && (category == "الكل" || entry.category == category)
        }
    }
}
