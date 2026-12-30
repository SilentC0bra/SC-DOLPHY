package com.droid.dolphy

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * Checks that the chosen language really reaches the screen text, not just that
 * the screen opens. For each language the activity's own resources must return
 * that language's string for a label the UI shows, and it must differ from the
 * default English text.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LanguageSwitchTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val sampleKey = R.string.cancel

    private fun expected(tag: String): String {
        val config = Configuration(context.resources.configuration)
        config.setLocales(LocaleList(Locale.forLanguageTag(tag)))
        return context.createConfigurationContext(config).getString(sampleKey)
    }

    private fun launchWith(language: String): String {
        context.getSharedPreferences("DolphyPrefs", Context.MODE_PRIVATE)
            .edit().putString("app_language", language).commit()
        var text = ""
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario ->
            shadowOf(android.os.Looper.getMainLooper()).idle()
            scenario.onActivity { activity ->
                text = activity.getString(sampleKey)
            }
        }
        return text
    }

    @Test
    fun arabicReachesTheActivityResources() {
        val english = expected("en")
        val arabic = expected("ar")
        assertNotEquals("the Arabic resource must differ from English", english, arabic)
        assertEquals(arabic, launchWith("ar"))
    }

    @Test
    fun frenchReachesTheActivityResources() {
        val english = expected("en")
        val french = expected("fr")
        assertNotEquals("the French resource must differ from English", english, french)
        assertEquals(french, launchWith("fr"))
    }

    @Test
    fun systemLanguageFallsBackToDefault() {
        assertEquals(expected("en"), launchWith("system"))
    }
}
