package com.auralive.app.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val storageValue: String, val englishLabel: String, val hindiLabel: String) {
    ENGLISH("en", "English", "अंग्रेज़ी (English)"),
    HINDI("hi", "Hindi", "हिन्दी");

    companion object {
        fun fromStorage(value: String?): AppLanguage {
            return entries.firstOrNull { it.storageValue == value } ?: ENGLISH
        }
    }
}

object AppLanguageHolder {
    @Volatile
    var current: AppLanguage = AppLanguage.ENGLISH
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

@Composable
@ReadOnlyComposable
fun appStr(en: String, hi: String): String {
    return if (LocalAppLanguage.current == AppLanguage.HINDI) hi else en
}

fun runtimeStr(en: String, hi: String): String {
    return if (AppLanguageHolder.current == AppLanguage.HINDI) hi else en
}
