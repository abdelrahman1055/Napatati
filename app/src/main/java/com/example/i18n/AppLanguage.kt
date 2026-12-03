package com.example.i18n

import java.util.Locale

enum class AppLanguage(
    val displayName: String,
    val isRtl: Boolean,
    val localeTag: String,
    val geminiInstruction: String
) {
    EGYPTIAN_ARABIC(
        displayName = "العامية المصرية",
        isRtl = true,
        localeTag = "ar-EG",
        geminiInstruction = "باللهجة المصرية البسيطة والودودة (عامية مصرية واضحة ومفهومة)"
    ),
    STANDARD_ARABIC(
        displayName = "العربية الفصحى",
        isRtl = true,
        localeTag = "ar",
        geminiInstruction = "باللغة العربية الفصحى الواضحة والسليمة"
    ),
    ENGLISH(
        displayName = "English",
        isRtl = false,
        localeTag = "en",
        geminiInstruction = "in clear, friendly English"
    );

    val code: String
        get() = name

    fun toLocale(): Locale = Locale.forLanguageTag(localeTag)

    companion object {
        fun fromStored(raw: String?): AppLanguage {
            if (raw.isNullOrBlank()) return EGYPTIAN_ARABIC
            return entries.firstOrNull { it.name == raw } ?: EGYPTIAN_ARABIC
        }
    }
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromStored(raw: String?): AppThemeMode {
            if (raw.isNullOrBlank()) return SYSTEM
            return entries.firstOrNull { it.name == raw } ?: SYSTEM
        }
    }
}

enum class AppColorPalette(val previewHex: Long) {
    NATURE_GREEN(0xFF1F6E43),
    OCEAN_BLUE(0xFF0D698B),
    ROYAL_PURPLE(0xFF6A3EA1),
    SUNSET_ORANGE(0xFFC6511A),
    BLOSSOM_PINK(0xFFB8326A),
    CALM_GRAY(0xFF4E5D52);

    companion object {
        fun fromStored(raw: String?): AppColorPalette {
            if (raw.isNullOrBlank()) return NATURE_GREEN
            return entries.firstOrNull { it.name == raw } ?: NATURE_GREEN
        }
    }
}
