package com.droid.dolphy.ir

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/**
 * Pulls the latest Flipper-IRDB straight from GitHub into app storage.
 *
 * Nothing is bundled: the app ships a small database and this updates it on
 * demand, so the APK does not grow and the user always gets the current one.
 */
object IrDbUpdater {

    private const val ZIP_URL = "https://github.com/Lucaslhm/Flipper-IRDB/archive/refs/heads/main.zip"
    private const val ROOT = "ir_db"
    private const val STAMP = "ir_db_stamp.txt"

    data class Entry(
        val category: String,
        val brand: String,
        val model: String,
        val file: File,
    ) {
        val label: String get() = "$brand · $model"
    }

    fun dbDir(context: Context): File = File(context.applicationContext.filesDir, ROOT)

    private fun stampFile(context: Context) = File(context.applicationContext.filesDir, STAMP)

    fun lastUpdated(context: Context): Long =
        runCatching { stampFile(context).readText().trim().toLong() }.getOrDefault(0L)

    fun installedCount(context: Context): Int = index(context).size

    fun index(context: Context): List<Entry> {
        val root = dbDir(context)
        if (!root.exists()) return emptyList()
        val out = ArrayList<Entry>()
        root.walkTopDown().filter { it.isFile && it.name.endsWith(".ir", true) }.forEach { file ->
            val relative = file.relativeTo(root).path
            val parts = relative.split(File.separatorChar)
            if (parts.size >= 3) {
                out += Entry(
                    category = parts[0],
                    brand = parts[1],
                    model = file.nameWithoutExtension,
                    file = file,
                )
            }
        }
        return out
    }

    fun search(context: Context, query: String, limit: Int = 60): List<Entry> {
        val text = query.trim().lowercase()
        val all = index(context)
        if (text.isEmpty()) return all.take(limit)
        return all.asSequence()
            .filter { entry ->
                entry.brand.lowercase().contains(text) ||
                    entry.model.lowercase().contains(text) ||
                    entry.category.lowercase().contains(text)
            }
            .take(limit)
            .toList()
    }

    suspend fun update(
        context: Context,
        onProgress: (downloadedKb: Int, totalKb: Int, stage: String) -> Unit,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val target = dbDir(context)
            val temp = File(context.cacheDir, "irdb.zip")
            onProgress(0, 0, "download")
            val connection = URL(ZIP_URL).openConnection() as HttpURLConnection
            connection.connectTimeout = 20_000
            connection.readTimeout = 120_000
            connection.instanceFollowRedirects = true
            connection.connect()
            val total = connection.contentLength / 1024
            connection.inputStream.use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var written = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        written += read
                        onProgress(written / 1024, total, "download")
                    }
                }
            }
            connection.disconnect()

            onProgress(temp.length().toInt() / 1024, total, "extract")
            target.deleteRecursively()
            target.mkdirs()
            var extracted = 0
            ZipInputStream(temp.inputStream().buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    if (entry.isDirectory || !name.endsWith(".ir", true)) {
                        zip.closeEntry()
                        continue
                    }
                    val parts = name.split('/').drop(1)
                    if (parts.size < 2) {
                        zip.closeEntry()
                        continue
                    }
                    val destination = File(target, parts.joinToString("/"))
                    destination.parentFile?.mkdirs()
                    destination.outputStream().use { output -> zip.copyTo(output) }
                    extracted++
                    if (extracted % 200 == 0) {
                        onProgress(extracted, 0, "extract")
                    }
                    zip.closeEntry()
                }
            }
            temp.delete()
            stampFile(context).writeText(System.currentTimeMillis().toString())
            onProgress(extracted, 0, "done")
            extracted
        }
    }

    fun clear(context: Context) {
        dbDir(context).deleteRecursively()
        runCatching { stampFile(context).delete() }
    }
}
