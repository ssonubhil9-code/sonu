package com.example.ui

import android.content.Context
import android.content.res.Configuration
import com.example.data.UserProfileDoc
import java.util.Locale

object LocaleHelper {
    private const val PREFS_NAME = "pulsechat_locale_prefs"
    private const val KEY_LANG = "language_code"

    fun getSavedLanguage(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANG, UserProfileDoc.LANG_SYSTEM) ?: UserProfileDoc.LANG_SYSTEM
    }

    fun saveLanguage(context: Context, languageCode: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANG, languageCode).apply()
    }

    fun createLocalizedContext(base: Context, languageCode: String): Context {
        val targetLocale = when (languageCode) {
            UserProfileDoc.LANG_HINDI -> Locale("hi", "IN")
            UserProfileDoc.LANG_ENGLISH -> Locale.ENGLISH
            else -> base.resources.configuration.locales.get(0) ?: Locale.getDefault()
        }
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        return base.createConfigurationContext(config)
    }

    fun resolveLocale(languageCode: String): Locale = when (languageCode) {
        UserProfileDoc.LANG_HINDI -> Locale("hi", "IN")
        UserProfileDoc.LANG_ENGLISH -> Locale.ENGLISH
        else -> Locale.getDefault()
    }
}
