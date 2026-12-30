package com.droid.dolphy.plugin

import com.droid.dolphy.FeatureFlags

/**
 * Whether a generated (AI written) plugin may run in this build.
 *
 * A build with the generator switched off must not run plugins the generator
 * made, not merely hide the screen that makes new ones. The rule lives here so
 * the manager and the tests read the same line.
 */
object GeneratedPluginPolicy {

    fun isBlocked(
        pluginId: String,
        generatorEnabled: Boolean = FeatureFlags.AI_PLUGIN_GENERATOR,
    ): Boolean = !generatorEnabled && pluginId.startsWith("gen_")
}
