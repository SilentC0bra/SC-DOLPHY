package com.droid.dolphy.backup

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Export then restore, and check that the settings really come back and that a
 * foreign file is refused.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupRoundTripTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val prefsName = "DolphyPrefs"

    @Test
    fun settingsSurviveExportAndRestore() = runBlocking {
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("accent_color", "cyan")
            .putBoolean("amoled_black", true)
            .putStringSet("pinned_tools", setOf("ir_universal", "nfc_tools"))
            .apply()

        val file = File(context.cacheDir, "sc-dolphy-backup.json")
        val exported = BackupManager.export(context, Uri.fromFile(file))
        assertTrue("export failed: ${exported.message}", exported.ok)
        assertTrue("backup file was not written", file.exists() && file.length() > 0)

        prefs.edit().clear().apply()
        assertNull(prefs.getString("accent_color", null))

        val restored = BackupManager.restore(context, Uri.fromFile(file))
        assertTrue("restore failed: ${restored.message}", restored.ok)

        val after = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        assertEquals("cyan", after.getString("accent_color", null))
        assertTrue(after.getBoolean("amoled_black", false))
        assertEquals(setOf("ir_universal", "nfc_tools"), after.getStringSet("pinned_tools", null))
    }

    @Test
    fun foreignFileIsRefused() = runBlocking {
        val file = File(context.cacheDir, "not-a-backup.json")
        file.writeText("""{"app":"Something Else","settings":{"accent_color":"red"}}""")
        val result = BackupManager.restore(context, Uri.fromFile(file))
        assertFalse("a foreign file must not be restored", result.ok)
    }
}
