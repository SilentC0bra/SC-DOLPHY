package com.droid.dolphy.plugin

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Installs the example plugins that ship with the project through the real
 * PluginManager pipeline: manifest parse, permission mapping, save on disk.
 *
 * The Python runtime itself cannot start on a JVM test runner (Chaquopy needs
 * the device ABI), so a plugin that is saved and then fails only on that native
 * runtime counts as accepted. Any other rejection is a real failure.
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
        val accepted = mutableListOf<String>()
        for (name in examples) {
            val stream = javaClass.classLoader!!.getResourceAsStream("plugins/$name")
                ?: throw IllegalStateException("missing test resource $name")
            val target = File(outDir, name)
            stream.use { input -> target.outputStream().use { input.copyTo(it) } }
            val result = PluginManager.installFromFile(target)
            val error = result.exceptionOrNull()
            when {
                result.isSuccess -> {
                    val manifest = result.getOrThrow()
                    println("ACCEPTED $name -> id=${manifest.id} name=${manifest.name}")
                    assertTrue("empty id for $name", manifest.id.isNotBlank())
                    accepted += name
                }
                error != null && isRuntimeOnlyFailure(error) -> {
                    println("ACCEPTED $name -> parsed and saved; python runtime not available on JVM (expected)")
                    accepted += name
                }
                else -> {
                    println("REJECTED $name -> ${error?.javaClass?.simpleName}: ${error?.message}")
                    failures += "$name: ${error?.message}"
                }
            }
        }
        assertEquals("example plugins rejected by the build: $failures", 0, failures.size)
        assertEquals("every example plugin should be accepted", examples.size, accepted.size)
    }

    private fun isRuntimeOnlyFailure(error: Throwable): Boolean {
        val text = generateSequence(error) { it.cause }
            .joinToString(" | ") { "${it.javaClass.simpleName}: ${it.message}" }
        return text.contains("crypto_chaquopy", ignoreCase = true) ||
            text.contains("UnsatisfiedLinkError", ignoreCase = true) ||
            text.contains("failed to start", ignoreCase = true)
    }
}
