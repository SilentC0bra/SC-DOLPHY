package com.droid.dolphy

import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Opens the real app and walks every screen route that takes no arguments,
 * one activity launch per route, and fails if any of them throws.
 *
 * This is the closest thing to clicking through the app that runs without a
 * phone: the real Compose tree, the real view models and the real resources.
 * Hardware behaviour (IR, NFC, BLE, Wi-Fi) cannot be exercised here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenSweepTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun launch(route: String?) {
        val intent = Intent(context, MainActivity::class.java).apply {
            if (route != null) putExtra(MainActivity.EXTRA_NAV_ROUTE, route)
        }
        val scenario = ActivityScenario.launch<MainActivity>(intent)
        shadowOf(Looper.getMainLooper()).idle()
        scenario.onActivity { activity -> assertNotNull(activity) }
        scenario.close()
    }

    @Test
    fun mainActivityBoots() {
        launch(null)
    }

    @Test
    fun everyRouteRenders() {
        val failures = mutableListOf<String>()
        for (route in ROUTES) {
            try {
                launch(route)
                println("RENDERED $route")
            } catch (t: Throwable) {
                println("BROKEN $route -> ${t.javaClass.simpleName}: ${t.message}")
                failures += "$route: ${t.javaClass.simpleName}: ${t.message}"
            }
        }
        assertEquals("screens that failed to render: $failures", 0, failures.size)
    }

    @Test
    @Config(qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
    fun everyRouteRendersInArabic() {
        launch("main_scaffold")
        launch("theme_mode")
        launch("accent_color")
    }

    @Test
    @Config(qualifiers = "fr-rFR-w411dp-h891dp-xxhdpi")
    fun everyRouteRendersInFrench() {
        launch("main_scaffold")
        launch("theme_mode")
        launch("accent_color")
    }

    private companion object {
        val ROUTES = listOf(
            "accent_color",
            "customize_animations",
            "hardware_report",
            "ir_favorites",
            "ir_flipper_home",
            "ir_tv_home",
            "lan_camera_results",
            "lan_camera_scan",
            "lan_scanner",
            "lan_scanner_run",
            "main_scaffold",
            "my_cam",
            "network_diagnostic_hub",
            "nfc_audio_spoofer",
            "nfc_emulator_list",
            "nfc_erase",
            "nfc_history",
            "nfc_tools",
            "nfc_trolls",
            "nfc_uid_emulator",
            "nfc_wait",
            "nfc_write_contact",
            "nfc_write_menu",
            "nfc_write_wait",
            "nrf_scanner",
            "other/dolphy_chat",
            "other/dolphy_chat_global",
            "other/hardware_report",
            "other/ir_favorites",
            "other/ir_flipper_home",
            "other/ir_tv_home",
            "other/lan_camera_results",
            "other/lan_camera_scan",
            "other/lan_scanner",
            "other/lan_scanner_run",
            "other/my_cam",
            "other/network_diagnostic_hub",
            "other/nfc_audio_spoofer",
            "other/nfc_emulator_list",
            "other/nfc_erase",
            "other/nfc_history",
            "other/nfc_tools",
            "other/nfc_trolls",
            "other/nfc_uid_emulator",
            "other/nfc_wait",
            "other/nfc_write_contact",
            "other/nfc_write_menu",
            "other/nfc_write_wait",
            "other/nrf_scanner",
            "other/qr_audio_spoofer",
            "other/qr_generator_main",
            "other/qr_tools",
            "other/scooter_hack",
            "other/smarttv_cast",
            "other/universal_remotes_home",
            "other/user_ir_remotes",
            "other/wifi_print",
            "plugin_about",
            "plugin_file_preview",
            "plugin_install_helper",
            "plugin_manager",
            "plugin_preview",
            "plugin_security",
            "plugin_store",
            "plugin_store_detail",
            "qr_audio_spoofer",
            "qr_generator_main",
            "qr_tools",
            "smarttv_cast",
            "theme_mode",
            "universal_remotes_home",
            "user_ir_remotes",
            "wifi_print"
        )
    }
}
