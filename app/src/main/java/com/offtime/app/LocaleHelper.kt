package com.offtime.app

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LocaleHelper {
    const val LANG_EN = "en"
    const val LANG_PL = "pl"

    fun localizedContext(context: Context, langTag: String): Context {
        val locale = Locale.forLanguageTag(normalize(langTag))
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    fun applyAppLocale(langTag: String) {
        val normalized = normalize(langTag)
        val target = LocaleListCompat.forLanguageTags(normalized)
        if (AppCompatDelegate.getApplicationLocales() != target) {
            AppCompatDelegate.setApplicationLocales(target)
        }
    }

    fun normalize(langTag: String?): String {
        return if (langTag == LANG_PL) LANG_PL else LANG_EN
    }
}
