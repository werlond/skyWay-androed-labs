package com.university.skyway

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    RUSSIAN("ru"),
    ENGLISH("en")
}

class AppLanguagePreferences(context: Context) {
    private val appContext = context.applicationContext
    private val preferences by lazy { appContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE) }

    fun read(): AppLanguage {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.getSystemService(LocaleManager::class.java)?.applicationLocales?.get(0)?.language
        } else {
            preferences.getString(LANGUAGE_KEY, null)
        }
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.SYSTEM
    }

    fun write(language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.getSystemService(LocaleManager::class.java)?.applicationLocales =
                LocaleList.forLanguageTags(language.tag.orEmpty())
        } else {
            preferences.edit().putString(LANGUAGE_KEY, language.tag).apply()
        }
    }

    private companion object {
        const val LANGUAGE_KEY = "language"
    }
}
