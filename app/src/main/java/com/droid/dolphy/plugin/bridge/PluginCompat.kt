package com.droid.dolphy.plugin.bridge

import com.droid.dolphy.BuildConfig

/**
 * Keeps plugin files written for the original app working after the rename.
 *
 * The only thing the rename changes for a plugin is the application id. Plugins
 * that hardcode the old id inside a shell command (force-stop, pm clear,
 * dumpsys, file paths under /data/data, provider authorities) would otherwise
 * target a package that no longer exists, so the old id is rewritten to the
 * real one just before the command runs.
 */
object PluginCompat {

    const val OLD_PACKAGE = "com.droid.dolphy"

    fun rewrite(command: String): String {
        if (!command.contains(OLD_PACKAGE)) return command
        val current = BuildConfig.APPLICATION_ID
        if (current == OLD_PACKAGE) return command
        return command.replace(OLD_PACKAGE, current)
    }
}
