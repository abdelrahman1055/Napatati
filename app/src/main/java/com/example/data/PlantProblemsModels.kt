package com.example.data

enum class ProblemCategory {
    LEAVES,
    ROOTS_SOIL,
    STEMS,
    PESTS,
    GROWTH,
    ENVIRONMENT
}

data class YesNoCheck(
    val id: String,
    val question: LocalizedText
)

data class PlantProblemEntry(
    val id: String,
    val category: ProblemCategory,
    val icon: String,
    val title: LocalizedText,
    val summary: LocalizedText,
    val keywords: List<String>,
    val plantTags: List<String>,
    val probableCauses: List<LocalizedText>,
    val verificationChecks: List<YesNoCheck>,
    val treatmentSteps: List<LocalizedText>,
    val prevention: LocalizedText,
    val whenSpecialist: LocalizedText,
    val quizSignals: Set<String>
)

data class WizardOption(
    val signal: String,
    val label: LocalizedText
)

data class WizardQuestion(
    val id: String,
    val prompt: LocalizedText,
    val options: List<WizardOption>
)

data class ScoredProblemMatch(
    val problem: PlantProblemEntry,
    val matchScore: Int
)

object OfflineDiagnosisWizardCatalog {
    val questions: List<WizardQuestion> = listOf(
        WizardQuestion(
            id = "q_location",
            prompt = LocalizedText(
                "المشكلة فين بالظبط في النبتة؟",
                "أين تظهر المشكلة في النبات؟",
                "Where on the plant is the issue appearing?"
            ),
            options = listOf(
                WizardOption(
                    "part_lower",
                    LocalizedText("الأوراق السفلية القديمة", "الأوراق السفلية القديمة", "Lower / older leaves")
                ),
                WizardOption(
                    "part_upper",
                    LocalizedText("الأوراق الجديدة الفوقانية", "القمم والأوراق الحديثة", "New / upper growth")
                ),
                WizardOption(
                    "part_whole",
                    LocalizedText("النبتة كلها دبلانة أو تعبانة", "النبات بأكمله", "Entire plant drooping/stressed")
                ),
                WizardOption(
                    "part_soil",
                    LocalizedText("الجذور أو سطح التربة", "الجذور وسطح التربة", "Roots or soil surface")
                ),
                WizardOption(
                    "part_flowers",
                    LocalizedText("الأزهار أو البراعم أو السيقان", "الأزهار والبراعم والسيقان", "Flowers, buds, or stems")
                )
            )
        ),
        WizardQuestion(
            id = "q_symptom",
            prompt = LocalizedText(
                "إيه أكتر عرض باين قدامك؟",
                "ما العرض الأبرز الظاهر على النبات؟",
                "What is the most visible symptom?"
            ),
            options = listOf(
                WizardOption(
                    "sym_yellow",
                    LocalizedText("اصفرار الورق", "اصفرار الأوراق", "Yellowing leaves")
                ),
                WizardOption(
                    "sym_brown",
                    LocalizedText("أطراف أو حواف بنية / محروقة", "احتراق وجفاف الأطراف", "Brown / crispy tips & edges")
                ),
                WizardOption(
                    "sym_spots",
                    LocalizedText("بقع أو بودرة بيضا أو صدأ", "بقع أو بياض أو صدأ", "Spots, white powder, or rust")
                ),
                WizardOption(
                    "sym_wilt",
                    LocalizedText("ذبول وتهدل أو تساقط ورق", "ذبول وتهدل أو تساقط", "Wilting, drooping, or leaf drop")
                ),
                WizardOption(
                    "sym_pests",
                    LocalizedText("حشرات / خيوط عنكبوت / مادة لزجة", "حشرات أو خيوط أو ندوة عسلية", "Bugs, webbing, or sticky residue")
                ),
                WizardOption(
                    "sym_growth",
                    LocalizedText("نمو بطيء أو استطالة أو مفيش زهور", "بطء نمو أو استطالة أو عدم إزهار", "Slow, leggy, or no blooms")
                )
            )
        ),
        WizardQuestion(
            id = "q_watering",
            prompt = LocalizedText(
                "التربة شكلها وحالتها إيه دلوقتي؟",
                "ما حالة رطوبة التربة عند الفحص؟",
                "How does the soil feel right now?"
            ),
            options = listOf(
                WizardOption(
                    "soil_wet",
                    LocalizedText("مبلولة جداً أو غرقانة أو ليها ريحة وحشة", "مبللة جداً أو سيئة الصرف", "Soggy / constantly wet / foul smell")
                ),
                WizardOption(
                    "soil_dry",
                    LocalizedText("ناشفة جداً ومفصولة عن حواف الأصيص", "جافة جداً ومتصلبة", "Bone-dry and shrinking from pot edges")
                ),
                WizardOption(
                    "soil_normal",
                    LocalizedText("رطوبة معتدلة وبتصرف كويس", "رطوبة متوازنة وتصريف جيد", "Balanced moisture and drains well")
                )
            )
        ),
        WizardQuestion(
            id = "q_light",
            prompt = LocalizedText(
                "الإضاءة والشمس عند النبتة عاملة إزاي؟",
                "ما مستوى الإضاءة المتاح للنبات؟",
                "What kind of light does the plant get?"
            ),
            options = listOf(
                WizardOption(
                    "sun_strong",
                    LocalizedText("شمس قوية حامية مباشرة", "شمس مباشرة شديدة", "Harsh direct midday sun")
                ),
                WizardOption(
                    "sun_low",
                    LocalizedText("ضل أو إضاءة ضعيفة بعيد عن الشباك", "ظل أو إضاءة ضعيفة", "Deep shade or low indoor light")
                ),
                WizardOption(
                    "sun_ok",
                    LocalizedText("إضاءة ساطعة مناسبة للنبتة", "إضاءة مناسبة ومعتدلة", "Good bright appropriate light")
                )
            )
        ),
        WizardQuestion(
            id = "q_environment",
            prompt = LocalizedText(
                "هل فيه أي ظروف جوية أو تغييرات قريبة؟",
                "هل تعرض النبات لظروف جوية خاصة مؤخراً؟",
                "Any recent weather or environment conditions?"
            ),
            options = listOf(
                WizardOption(
                    "env_heat",
                    LocalizedText("موجة حر شديدة أو هوا تكييف سخن/بارد", "حرارة مرتفعة أو تيارات هواء", "Heatwave, dry air, or AC drafts")
                ),
                WizardOption(
                    "env_cold",
                    LocalizedText("برد شديد أو صقيع ليلاً", "برودة شديدة ليلاً", "Cold winter draft or frost")
                ),
                WizardOption(
                    "env_fert",
                    LocalizedText("لسه مسمّد أو منقول لأصيص جديد", "تسميد حديث أو نقل أصيص", "Recently fertilized or repotted")
                ),
                WizardOption(
                    "env_none",
                    LocalizedText("الجو عادي ومفيش تغيير", "ظروف مستقرة طبيعية", "Normal steady indoor/patio weather")
                )
            )
        )
    )

    fun diagnose(
        problems: List<PlantProblemEntry>,
        selectedSignals: Set<String>
    ): List<ScoredProblemMatch> {
        if (selectedSignals.isEmpty()) return emptyList()
        return problems
            .map { entry ->
                val overlap = entry.quizSignals.count { it in selectedSignals }
                ScoredProblemMatch(entry, overlap)
            }
            .filter { it.matchScore > 0 }
            .sortedByDescending { it.matchScore }
            .take(5)
    }
}
