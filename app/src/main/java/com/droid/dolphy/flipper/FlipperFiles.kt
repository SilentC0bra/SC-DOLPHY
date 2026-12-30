package com.droid.dolphy.flipper

import android.content.Context
import android.net.Uri
import com.droid.dolphy.IrButton
import com.droid.dolphy.UserIrRemote
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.CRC32

/** Writes the app's IR buttons back out in the Flipper .ir text format. */
object IrExporter {

    fun toIrText(remoteName: String, commands: List<IrButton>): String {
        val builder = StringBuilder()
        builder.append("# Exported from SC Dolphy\n")
        builder.append("# Filetype: IR signals file\n")
        builder.append("# Version: 1\n")
        builder.append("#\n")
        commands.forEach { command ->
            val name = sanitizeName(command.name ?: "Button")
            builder.append("name: ").append(name).append('\n')
            builder.append("type: raw\n")
            builder.append("frequency: ").append(if (command.frequency > 0) command.frequency else 38000).append('\n')
            builder.append("duty_cycle: 0.330000\n")
            builder.append("data: ").append(command.pattern.joinToString(" ")).append('\n')
            builder.append("#\n")
        }
        return builder.toString()
    }

    fun toIrText(remote: UserIrRemote): String = toIrText(remote.fileName, remote.commands)

    fun suggestedFileName(remote: UserIrRemote): String {
        val base = remote.fileName.substringBeforeLast('.').ifBlank { "remote" }
        return sanitizeName(base) + ".ir"
    }

    private fun sanitizeName(raw: String): String =
        raw.trim().replace(Regex("[\\r\\n]+"), " ").ifBlank { "Button" }
}

data class FlipperFile(
    val name: String,
    val kind: String,
    val size: Long,
    val addedAt: Long,
) {
    val isIr: Boolean get() = kind == "ir"
    val isSub: Boolean get() = kind == "sub"
    val isNfc: Boolean get() = kind == "nfc"
}

/**
 * Local library for Flipper files the user brings in (.sub, .nfc and .ir that
 * are not remotes). Files stay in app storage and can be shared back out.
 */
object FlipperFileStore {
    private const val DIR = "flipper_files"
    private const val INDEX = "flipper_files.json"

    private fun dir(context: Context): File =
        File(context.applicationContext.filesDir, DIR).apply { mkdirs() }

    private fun indexFile(context: Context): File =
        File(context.applicationContext.filesDir, INDEX)

    fun list(context: Context): List<FlipperFile> {
        val raw = runCatching { indexFile(context).readText() }.getOrNull() ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                FlipperFile(
                    name = obj.optString("name"),
                    kind = obj.optString("kind"),
                    size = obj.optLong("size"),
                    addedAt = obj.optLong("at"),
                )
            }
        }.getOrDefault(emptyList()).sortedByDescending { it.addedAt }
    }

    private fun writeIndex(context: Context, files: List<FlipperFile>) {
        val array = JSONArray()
        files.forEach { file ->
            array.put(
                JSONObject()
                    .put("name", file.name)
                    .put("kind", file.kind)
                    .put("size", file.size)
                    .put("at", file.addedAt),
            )
        }
        runCatching { indexFile(context).writeText(array.toString()) }
    }

    fun kindOf(name: String): String = when {
        name.endsWith(".ir", true) -> "ir"
        name.endsWith(".sub", true) -> "sub"
        name.endsWith(".nfc", true) -> "nfc"
        else -> "other"
    }

    fun importUri(context: Context, uri: Uri, displayName: String): Result<FlipperFile> = runCatching {
        val kind = kindOf(displayName)
        require(kind != "other") { "Only .ir, .sub and .nfc files are supported" }
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file.$kind" }
        val target = File(dir(context), safeName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Could not read the file")
        val entry = FlipperFile(safeName, kind, target.length(), System.currentTimeMillis())
        val existing = list(context).filterNot { it.name == safeName }
        writeIndex(context, existing + entry)
        entry
    }

    fun read(context: Context, name: String): String? =
        runCatching { File(dir(context), name).readText() }.getOrNull()

    fun fileFor(context: Context, name: String): File = File(dir(context), name)

    fun delete(context: Context, name: String) {
        runCatching { File(dir(context), name).delete() }
        writeIndex(context, list(context).filterNot { it.name == name })
    }
}

/**
 * QR sharing for IR remotes. A QR code carries at most a couple of kilobytes,
 * so only short remotes fit; the rest go out as a file.
 */
object IrQrPayload {
    private const val MAX_QR_CHARS = 1800
    private const val PREFIX = "SCDOLPHYIR1:"

    fun encode(remote: UserIrRemote): String? {
        val text = IrExporter.toIrText(remote)
        val payload = PREFIX + android.util.Base64.encodeToString(
            text.toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP,
        )
        return payload.takeIf { it.length <= MAX_QR_CHARS }
    }

    fun fits(remote: UserIrRemote): Boolean = encode(remote) != null

    fun decode(payload: String): String? {
        if (!payload.startsWith(PREFIX)) return null
        return runCatching {
            String(
                android.util.Base64.decode(payload.removePrefix(PREFIX), android.util.Base64.NO_WRAP),
                Charsets.UTF_8,
            )
        }.getOrNull()
    }

    fun checksum(text: String): String {
        val crc = CRC32()
        crc.update(text.toByteArray(Charsets.UTF_8))
        return crc.value.toString(16)
    }
}
