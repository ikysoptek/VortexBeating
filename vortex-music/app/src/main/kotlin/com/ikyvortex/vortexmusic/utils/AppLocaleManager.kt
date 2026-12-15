package com.ikyvortex.vortexmusic.utils

import android.content.Context
import java.util.Locale

object AppLocaleManager {
    fun isIndonesian(context: Context? = null): Boolean {
        val code = if (context != null) {
            AppLanguageManager.getSavedLanguage(context).code
        } else {
            Locale.getDefault().language
        }
        return code == "id" || code == "in"
    }

    fun localized(en: String, id: String): String {
        val lang = Locale.getDefault().language
        return if (lang == "id" || lang == "in") id else en
    }

    fun localized(context: Context, en: String, id: String): String {
        return if (isIndonesian(context)) id else en
    }

    fun resolveEffectiveLanguageCode(code: String): String = if (code == "SYSTEM_DEFAULT" || code.isBlank()) java.util.Locale.getDefault().language else code

    val currentLanguageTag: String
        get() = if (isIndonesian()) "id" else "en"
}
