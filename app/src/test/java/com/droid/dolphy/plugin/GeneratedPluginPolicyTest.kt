package com.droid.dolphy.plugin

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A build with the AI generator switched off must not run generated plugins, and
 * must leave every other plugin alone.
 */
class GeneratedPluginPolicyTest {

    @Test
    fun generatorOffBlocksGeneratedPlugins() {
        assertTrue(GeneratedPluginPolicy.isBlocked("gen_word_clock", generatorEnabled = false))
    }

    @Test
    fun generatorOffKeepsOrdinaryPlugins() {
        assertFalse(GeneratedPluginPolicy.isBlocked("radio_lab", generatorEnabled = false))
        assertFalse(GeneratedPluginPolicy.isBlocked("ble_scanner", generatorEnabled = false))
    }

    @Test
    fun generatorOnRunsGeneratedPlugins() {
        assertFalse(GeneratedPluginPolicy.isBlocked("gen_word_clock", generatorEnabled = true))
    }
}
