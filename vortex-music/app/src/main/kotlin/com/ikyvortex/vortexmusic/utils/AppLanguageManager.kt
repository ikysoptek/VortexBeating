/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.utils

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.ikyvortex.innertube.YouTube
import com.ikyvortex.innertube.models.YouTubeLocale
import com.ikyvortex.vortexmusic.R
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val localeTag: String,
    val nativeName: String,
    @StringRes val localizedNameRes: Int,
) {
    INDONESIAN(
        code = "id",
        localeTag = "id-ID",
        nativeName = "Bahasa Indonesia",
        localizedNameRes = R.string.language_indonesian,
    ),
    ENGLISH(
        code = "en",
        localeTag = "en",
        nativeName = "English",
        localizedNameRes = R.string.language_english,
    ),
    JAPANESE(
        code = "ja",
        localeTag = "ja",
        nativeName = "日本語",
        localizedNameRes = R.string.language_japanese,
    ),
    URDU(
        code = "ur",
        localeTag = "ur-PK",
        nativeName = "اردو (پاکستان)",
        localizedNameRes = R.string.language_urdu,
    ),
    SPANISH(
        code = "es",
        localeTag = "es",
        nativeName = "Español",
        localizedNameRes = R.string.language_spanish,
    );

    fun toLocale(): Locale = when (this) {
        INDONESIAN -> Locale("id", "ID")
        ENGLISH -> Locale.ENGLISH
        JAPANESE -> Locale.JAPANESE
        URDU -> Locale("ur", "PK")
        SPANISH -> Locale("es")
    }

    companion object {
        val DEFAULT: AppLanguage = INDONESIAN

        fun fromCode(code: String?): AppLanguage = when (code?.trim()?.lowercase(Locale.ROOT)) {
            "in", "id", "id-id", "in-id" -> INDONESIAN
            "en", "en-us", "en-gb" -> ENGLISH
            "ja", "ja-jp" -> JAPANESE
            "ur", "ur-pk" -> URDU
            "es", "es-es", "es-419" -> SPANISH
            else -> DEFAULT
        }
    }
}

object AppLanguageManager {
    private const val PREF_NAME = "app_language_prefs"
    private const val KEY_APP_LANGUAGE = "app_language"

    fun getSavedLanguage(context: Context): AppLanguage {
        return runCatching {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getString(KEY_APP_LANGUAGE, null)
            AppLanguage.fromCode(saved)
        }.getOrDefault(AppLanguage.DEFAULT)
    }

    fun hasSavedLanguage(context: Context): Boolean {
        return runCatching {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.contains(KEY_APP_LANGUAGE)
        }.getOrDefault(false)
    }

    fun saveLanguageSync(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_LANGUAGE, language.code)
            .commit()
    }

    fun wrapContext(base: Context): Context {
        val language = getSavedLanguage(base)
        val locale = language.toLocale()
        Locale.setDefault(locale)

        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val localeList = LocaleList(locale)
            LocaleList.setDefault(localeList)
            config.setLocales(localeList)
        }
        return base.createConfigurationContext(config)
    }

    fun applyResourcesOnly(context: Context, language: AppLanguage) {
        val locale = language.toLocale()
        Locale.setDefault(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            LocaleList.setDefault(LocaleList(locale))
        }
        setAppLocale(context, locale)
        val appContext = context.applicationContext
        if (appContext != null && appContext !== context) {
            setAppLocale(appContext, locale)
        }
    }

    fun applyOnAppStart(context: Context, language: AppLanguage) {
        applyResourcesOnly(context, language)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val localeManager = context.getSystemService(LocaleManager::class.java)
                val targetTags = LocaleList.forLanguageTags(language.localeTag)
                if (localeManager != null && localeManager.applicationLocales != targetTags) {
                    localeManager.applicationLocales = targetTags
                }
            }
        } else {
            runCatching {
                AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(language.localeTag)
                )
            }
        }
    }

    fun changeLanguage(
        context: Context,
        language: AppLanguage,
        onPersistDataStore: (String) -> Unit,
    ) {
        val current = getSavedLanguage(context)
        saveLanguageSync(context, language)
        onPersistDataStore(language.code)
        applyResourcesOnly(context, language)

        YouTube.locale = YouTubeLocale(
            gl = YouTube.locale.gl,
            hl = language.code,
        )

        val activity = context.findActivity()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val targetList = LocaleList.forLanguageTags(language.localeTag)
            val currentList = localeManager?.applicationLocales
            if (localeManager != null) {
                localeManager.applicationLocales = targetList
                if (currentList == targetList && current != language) {
                    activity?.recreate()
                }
            } else {
                activity?.recreate()
            }
        } else {
            runCatching {
                AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(language.localeTag)
                )
            }
            activity?.recreate()
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
