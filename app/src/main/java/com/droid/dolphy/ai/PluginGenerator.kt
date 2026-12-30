package com.droid.dolphy.ai

import android.content.Context
import com.droid.dolphy.plugin.PluginManager
import com.droid.dolphy.plugin.model.PluginManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Turns a plain-language request into a .dolphyplugin Python plugin.
 *
 * Two rules hold everywhere in this file:
 *  1. A generated plugin runs only on the device of the person who generated it.
 *     There is deliberately no publish, share or export path here.
 *  2. Nothing generated is installed until the person has read the code and the
 *     validation report and explicitly approved it.
 */
object PluginGenerator {

    private const val MAX_CODE_CHARS = 24_000
    private const val DRAFT_DIR = "generated_plugins"

    /**
     * A generated plugin gets no device capability at all: it can draw its own
     * screen, keep settings and show a toast, nothing else. The runtime hands it
     * a reduced api object that has no radio, file or shell access to begin with.
     */
    private val ALLOWED_PERMISSIONS = emptySet<String>()

    private val ALLOWED_IMPORTS = setOf(
        "json", "math", "time", "random", "re", "datetime", "string",
        "collections", "itertools", "functools",
    )

    private val FORBIDDEN_SNIPPETS = listOf(
        "import os", "from os", "import sys", "from sys", "import subprocess", "from subprocess",
        "import socket", "from socket", "import shutil", "import ctypes", "import importlib",
        "import urllib", "from urllib", "import requests", "import http", "from http",
        "import pathlib", "import glob", "import pickle", "import marshal",
        "__import__", "eval(", "exec(", "compile(", "globals(", "locals(", "getattr(", "setattr(",
        "open(", "os.", "subprocess.", "socket.", "popen", "system(",
        "load_dex", "export_app_class", "export_java_class", "find_java_class",
        "rootExec", "shellExec", "shizuku", "register_ble_mode", "httpRequest",
        "download_assets", "filesWrite", "filesRead", "hook_screen", "hook_action",
        "provide_service", "registerScreenHook", "bleAdvertise", "irTransmit",
    )

    private val SYSTEM_PROMPT = """
You write Dolphy plugins. A Dolphy plugin is a single Python file with this exact shape:

__id__ = "snake_case_id"
__name__ = "Human readable name"
__version__ = "1.0.0"
__author__ = "SC Dolphy AI"
__description__ = "One sentence"
__icon__ = "rounded:extension"
__permissions__ = []

class GeneratedPlugin(BasePlugin):
    def __init__(self):
        super().__init__()

    def on_plugin_load(self):
        self.add_module(
            title=__name__,
            description=__description__,
            icon="extension",
            screen="main",
            section="PLUGINS",
        )

    def screen_main(self, ui, api, state):
        return ui.scaffold(
            title=__name__,
            content=ui.column([
                ui.text("Hello", "titleLarge"),
            ], padding=16, spacing=12, fill_max_size=True),
        )

Available UI helpers on the `ui` object: scaffold(title, content), column(children, padding, spacing, fill_max_size),
row(children), card(children), text(value, style), button(label, on_click), icon_button(icon, on_click),
spacer(size), divider(), text_field(value, on_change, label). Styles: "titleLarge", "titleMedium",
"bodyLarge", "bodyMedium", "labelLarge".
Self helpers: self.add_module(...), self.navigate("main"), self.refresh(), self.toast(text), self.get_setting(key),
self.set_setting(key, value).

Hard rules:
- Python 3, standard library only. Allowed imports: ${ALLOWED_IMPORTS.joinToString(", ")}.
- No file system access, no network, no processes, no eval/exec, no dynamic imports, no reflection.
- No screen hooks, no service registration, no radio transmission, no Bluetooth advertising.
- __permissions__ must be []. A generated plugin has no device access at all.
- One screen only, built from the helpers above. Keep it under 200 lines.

Return only the Python file. No explanation, no markdown fences.
"""

    data class ValidationReport(
        val errors: List<String>,
        val warnings: List<String>,
        val permissions: List<String>,
        val imports: List<String>,
    ) {
        val ok: Boolean get() = errors.isEmpty()
    }

    data class GeneratedPlugin(
        val id: String,
        val name: String,
        val code: String,
        val providerId: String,
        val model: String,
        val report: ValidationReport,
        val draftFile: File,
    )

    fun extractCode(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```")) {
            text = text.removePrefix("```python").removePrefix("```")
            val end = text.lastIndexOf("```")
            if (end >= 0) text = text.substring(0, end)
        }
        val idIndex = text.indexOf("__id__")
        if (idIndex > 0) text = text.substring(idIndex)
        return text.trim()
    }

    fun validate(code: String): ValidationReport {
        val errors = ArrayList<String>()
        val warnings = ArrayList<String>()

        if (code.isBlank()) errors += "The model returned nothing."
        if (code.length > MAX_CODE_CHARS) errors += "Generated file is too large."
        if (!code.contains("__id__")) errors += "Missing __id__."
        if (!code.contains("__name__")) errors += "Missing __name__."
        if (!code.contains("(BasePlugin)")) errors += "No BasePlugin subclass."
        if (!code.contains("def screen_main")) errors += "No screen_main screen."
        if (!code.contains("add_module")) errors += "Plugin never registers a screen with add_module."

        val lowered = code.lowercase()
        FORBIDDEN_SNIPPETS.forEach { snippet ->
            if (lowered.contains(snippet.lowercase())) {
                errors += "Blocked construct: $snippet"
            }
        }

        val imports = Regex("(?m)^\\s*(?:import|from)\\s+([A-Za-z_][A-Za-z0-9_.]*)")
            .findAll(code)
            .map { it.groupValues[1].substringBefore('.').trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()
        imports.filterNot { it in ALLOWED_IMPORTS }.forEach {
            errors += "Import not allowed: $it"
        }

        val permissions = Regex("(?ms)^\\s*__permissions__\\s*=\\s*\\[(.*?)]")
            .find(code)
            ?.groupValues?.getOrNull(1)
            ?.let { body ->
                Regex("[\"']([^\"']+)[\"']").findAll(body)
                    .map { it.groupValues[1].trim().lowercase() }
                    .filter { it.isNotBlank() }
                    .toList()
            }
            .orEmpty()

        permissions.filterNot { it in ALLOWED_PERMISSIONS }.forEach {
            errors += "Permission not allowed for generated plugins: $it"
        }
        if (permissions.isNotEmpty()) {
            errors += "A generated plugin cannot request device permissions."
        }
        if (code.length > MAX_CODE_CHARS * 3 / 4) {
            warnings += "The file is long; a smaller plugin is easier to review."
        }
        if (permissions.isNotEmpty()) {
            warnings += "This plugin asks for: " + permissions.joinToString(", ")
        }
        return ValidationReport(errors, warnings, permissions, imports)
    }

    suspend fun generate(
        context: Context,
        prompt: String,
        providerId: String,
        model: String,
        apiKey: String,
    ): Result<GeneratedPlugin> = withContext(Dispatchers.IO) {
        runCatching {
            val provider = AiProviders.byId(providerId)
            val raw = provider.complete(apiKey, model, SYSTEM_PROMPT, prompt.trim())
            val code = extractCode(raw)
            val report = validate(code)
            val id = generatedId(code)
            val rewritten = rewriteIdentity(code, id)
            val dir = File(context.filesDir, DRAFT_DIR).apply { mkdirs() }
            val file = File(dir, "$id.dolphyplugin")
            file.writeText(rewritten, Charsets.UTF_8)
            GeneratedPlugin(
                id = id,
                name = Regex("^\\s*__name__\\s*=\\s*\"([^\"]*)\"", RegexOption.MULTILINE)
                    .find(rewritten)?.groupValues?.getOrNull(1) ?: id,
                code = rewritten,
                providerId = providerId,
                model = model,
                report = report,
                draftFile = file,
            )
        }
    }

    /** Generated plugins get a reserved id prefix so they are easy to recognise. */
    private fun generatedId(code: String): String {
        val declared = Regex("^\\s*__id__\\s*=\\s*\"([^\"]*)\"", RegexOption.MULTILINE)
            .find(code)?.groupValues?.getOrNull(1).orEmpty()
        val slug = declared.lowercase().replace(Regex("[^a-z0-9_]+"), "_").trim('_')
        val base = if (slug.isBlank()) "plugin" else slug.removePrefix("gen_")
        return "gen_" + base.take(40)
    }

    private fun rewriteIdentity(code: String, id: String): String =
        Regex("(?m)^\\s*__id__\\s*=\\s*\"[^\"]*\"")
            .replace(code, "__id__ = \"$id\"")

    /**
     * Installs an approved draft. This is the only way a generated plugin becomes
     * runnable, and it happens on this device only.
     */
    fun approve(context: Context, plugin: GeneratedPlugin): Result<PluginManifest> {
        if (!plugin.report.ok) {
            return Result.failure(IllegalStateException("This plugin failed validation and cannot be installed."))
        }
        if (!plugin.draftFile.exists()) {
            return Result.failure(IllegalStateException("Draft is gone; generate it again."))
        }
        return PluginManager.installFromFile(plugin.draftFile)
    }

    fun discard(plugin: GeneratedPlugin): Boolean = plugin.draftFile.delete()
}
