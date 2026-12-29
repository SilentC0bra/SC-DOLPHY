package com.droid.dolphy.plugin.python

/**
 * The only surface a generated (AI written) plugin can reach.
 *
 * The full [PythonPluginBridge] hands a plugin shell, root, Shizuku, Java
 * reflection, file and HTTP access. A generated plugin is not trusted with any
 * of that, so it is handed this view instead: it can draw its own card, open its
 * own screen, keep settings and show a toast. Everything else simply is not
 * there, which is stronger than a word filter on its source.
 */
class GeneratedPluginApi internal constructor(private val bridge: PythonPluginBridge) {

    fun registerModule(
        section: String,
        title: String,
        description: String,
        icon: String,
        screenId: String,
        order: Int,
    ): Boolean = bridge.registerModule(section, title, description, icon, screenId, order)

    fun navigate(screenId: String) = bridge.navigate(screenId)

    fun refresh() = bridge.refresh()

    fun getSettingJson(key: String, fallbackJson: String): String =
        bridge.getSettingJson(key, fallbackJson)

    fun setSettingJson(key: String, valueJson: String): Boolean =
        bridge.setSettingJson(key, valueJson)

    fun toast(text: String) = bridge.toast(text)
}
