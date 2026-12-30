package com.droid.dolphy

/**
 * Switches that decide what a published build carries.
 *
 * The AI plugin generator is on for test builds. Whether it ships in a public
 * release is the owner's call: flip this to false and the card and the route
 * both disappear, nothing else changes.
 */
object FeatureFlags {
    const val AI_PLUGIN_GENERATOR = true
}
