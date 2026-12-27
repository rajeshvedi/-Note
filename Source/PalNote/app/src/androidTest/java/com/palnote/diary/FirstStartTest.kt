package com.palnote.diary

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.settings.ENGLISH
import com.palnote.diary.settings.startAppearance
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FirstStartTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** The phone itself is not changed. Hindi and dark are set for this app only, as if they came from the phone. */
    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun firstStartIsEnglishAndLight() {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit(commit = true) { clear() }
        context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("hi")
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)

        startAppearance(context)

        ActivityScenario.launch(MainActivity::class.java).use { assertEquals(ENGLISH to false, it.look()) }
    }
}

/** The language and dark mode of the open screen. */
fun ActivityScenario<MainActivity>.look(): Pair<String, Boolean> {
    lateinit var configuration: Configuration
    onActivity { configuration = it.resources.configuration }
    val night = configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    return configuration.locales[0].language to (night == Configuration.UI_MODE_NIGHT_YES)
}
