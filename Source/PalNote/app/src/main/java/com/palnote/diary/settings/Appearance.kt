package com.palnote.diary.settings

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat
import com.palnote.diary.backup.Preferences

const val ENGLISH = "en"
const val HINDI = "hi"

private const val STARTED_BEFORE = "startedBefore"
private const val DARK_MODE = "darkMode"

private fun preferences(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

/** Called before the first screen, so that it opens in the right language and mode. */
fun startAppearance(context: Context) {
    val preferences = preferences(context)
    if (!preferences.getBoolean(STARTED_BEFORE, false)) {
        startInEnglish(context)
        preferences.edit { putBoolean(STARTED_BEFORE, true) }
    }
    showDarkMode(preferences.getBoolean(DARK_MODE, false))
}

fun setDarkMode(context: Context, dark: Boolean) {
    preferences(context).edit { putBoolean(DARK_MODE, dark) }
    showDarkMode(dark)
}

fun setLanguage(language: String) =
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language))

/** What goes with the diary to another phone. */
fun readPreferences(context: Context): Preferences {
    val language = AppCompatDelegate.getApplicationLocales()[0]?.language
    return Preferences(language ?: ENGLISH, preferences(context).getBoolean(DARK_MODE, false))
}

fun usePreferences(context: Context, new: Preferences) {
    if (new.language == ENGLISH || new.language == HINDI) setLanguage(new.language)
    new.isDark?.let { setDarkMode(context, it) }
}

private fun showDarkMode(dark: Boolean) =
    AppCompatDelegate.setDefaultNightMode(
        if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO,
    )

private fun startInEnglish(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // AppCompat can do this only once a screen is open, which would show the phone's language first.
        context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(ENGLISH)
    } else {
        setLanguage(ENGLISH)
    }
}
