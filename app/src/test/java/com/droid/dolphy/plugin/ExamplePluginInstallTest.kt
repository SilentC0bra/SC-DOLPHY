package com.droid.dolphy.plugin

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Installs the example plugins that ship with the project through the real
 * PluginManager pipeline (manifest parse, permission mapping, on-disk install)
 * and checks that each one is accepted by this build.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExamplePluginInstallTest {

    private val examples = listOf(
        "ble_asset_pack.dolphyplugin",
        "ble_scanner_dex_md3e.dolphyplugin",
        "integration_hooks.dolphyplugin",
        "radio_lab.dolphyplugin",
        "wifi_scanner_md3e.dolphyplugin"
    )

    @Test
    fun examplePluginsInstall() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        PluginManager.initialize(context)
        val outDir = File(context.cacheDir, "plugin-src").apply { mkdirs() }
        val failures = mutableListOf<String>()
        for (name in examples) {
            val stream = javaClass.classLoader!!.getResourceAsStream("plugins/$name")
                ?: throw IllegalStateException("missing test resource $name")
            val target = File(outDir, name)
            stream.use { input -> target.outputStream().use { input.copyTo(it) } }
            val result = PluginManager.installFromFile(target)
            if (result.isSuccess) {
                val manifest = result.getOrThrow()
                println("INSTALLED $name -> id=${manifest.id} name=${manifest.name}")
                assertTrue("empty id for $name", manifest.id.isNotBlank())
            } else {
                val err = result.exceptionOrNull()
                println("FAILED $name -> ${err?.javaClass?.simpleName}: ${err?.message}")
                failures += "$name: ${err?.message}"
            }
        }
        assertEquals("example plugins rejected by the build: $failures", 0, failures.size)
    }
}
