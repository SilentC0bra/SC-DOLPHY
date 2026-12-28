package com.droid.dolphy.backup

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * One-file backup of everything the user built inside SC Dolphy:
 * settings (which include the theme, language, pinned tools and favourites),
 * the NFC scan history and the list of installed plugins.
 *
 * The file is plain JSON so it stays readable and portable. Restoring settings
 * merges the backed-up preferences back and re-inserts the NFC rows.
 */
object BackupManager {
    private const val PREFS = "DolphyPrefs"
    private const val DB = "nfc_scans.db"
    private const val TABLE = "nfc_scans"

    data class Result(val ok: Boolean, val message: String, val counts: Map<String, Int> = emptyMap())

    suspend fun export(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject()
            root.put("app", "SC Dolphy")
            root.put("format", 1)
            root.put("exported_at", System.currentTimeMillis())
            root.put("version", runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrNull() ?: "")

            // settings
            val prefsJson = JSONObject()
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.all.forEach { (key, value) ->
                when (value) {
                    is String -> prefsJson.put(key, value)
                    is Boolean -> prefsJson.put(key, value)
                    is Int -> prefsJson.put(key, value)
                    is Long -> prefsJson.put(key, value)
                    is Float -> prefsJson.put(key, value.toDouble())
                    is Set<*> -> {
                        val arr = JSONArray()
                        value.filterIsInstance<String>().forEach { arr.put(it) }
                        prefsJson.put(key, arr)
                    }
                }
            }
            root.put("settings", prefsJson)

            // nfc history
            val rows = JSONArray()
            runCatching {
                val db = context.openOrCreateDatabase(DB, Context.MODE_PRIVATE, null)
                db.rawQuery("SELECT * FROM $TABLE", null).use { c ->
                    while (c.moveToNext()) {
                        val row = JSONObject()
                        c.columnNames.forEach { name ->
                            when (c.getType(c.getColumnIndexOrThrow(name))) {
                                android.database.Cursor.FIELD_TYPE_NULL -> row.put(name, JSONObject.NULL)
                                android.database.Cursor.FIELD_TYPE_INTEGER -> row.put(name, c.getLong(c.getColumnIndexOrThrow(name)))
                                android.database.Cursor.FIELD_TYPE_FLOAT -> row.put(name, c.getDouble(c.getColumnIndexOrThrow(name)))
                                else -> row.put(name, c.getString(c.getColumnIndexOrThrow(name)) ?: "")
                            }
                        }
                        rows.put(row)
                    }
                }
                db.close()
            }
            root.put("nfc_history", rows)

            // installed plugins (ids only; the plugin files themselves are separate)
            val plugins = JSONArray()
            runCatching {
                val dir = context.getDir("dolphy_plugins", Context.MODE_PRIVATE)
                File(dir, "sources").listFiles()?.forEach { f ->
                    if (f.isFile) plugins.put(f.name)
                }
            }
            root.put("plugins", plugins)

            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(root.toString(2).toByteArray())
            } ?: return@runCatching Result(false, "Cannot write to the selected file")

            Result(true, "Backup written", mapOf("nfc" to rows.length(), "plugins" to plugins.length()))
        }.getOrElse { Result(false, it.message ?: "Backup failed") }
    }

    suspend fun restore(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                ?: return@runCatching Result(false, "Cannot read the selected file")
            val root = JSONObject(text)
            if (root.optString("app") != "SC Dolphy") {
                return@runCatching Result(false, "This file is not an SC Dolphy backup")
            }

            var settings = 0
            val prefsJson = root.optJSONObject("settings")
            if (prefsJson != null) {
                val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                prefsJson.keys().forEach { key ->
                    when (val v = prefsJson.get(key)) {
                        is Boolean -> editor.putBoolean(key, v)
                        is Int -> editor.putInt(key, v)
                        is Long -> editor.putLong(key, v)
                        is Double -> editor.putFloat(key, v.toFloat())
                        is String -> editor.putString(key, v)
                        is JSONArray -> {
                            val set = mutableSetOf<String>()
                            for (i in 0 until v.length()) set.add(v.optString(i))
                            editor.putStringSet(key, set)
                        }
                    }
                    settings++
                }
                editor.apply()
            }

            var nfc = 0
            val rows = root.optJSONArray("nfc_history")
            if (rows != null && rows.length() > 0) {
                runCatching {
                    val db = context.openOrCreateDatabase(DB, Context.MODE_PRIVATE, null)
                    for (i in 0 until rows.length()) {
                        val row = rows.optJSONObject(i) ?: continue
                        val cols = mutableListOf<String>()
                        val args = mutableListOf<Any?>()
                        row.keys().forEach { key ->
                            val v = row.get(key)
                            cols.add(key)
                            args.add(if (v == JSONObject.NULL) null else v)
                        }
                        val placeholders = cols.joinToString(",") { "?" }
                        val sql = "INSERT OR REPLACE INTO $TABLE (${cols.joinToString(",")}) VALUES ($placeholders)"
                        db.execSQL(sql, args.toTypedArray())
                        nfc++
                    }
                    db.close()
                }
            }

            Result(true, "Backup restored", mapOf("settings" to settings, "nfc" to nfc))
        }.getOrElse { Result(false, it.message ?: "Restore failed") }
    }
}
