package com.droid.dolphy.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks the SC Dolphy GitHub releases for a newer build. Read-only: it fetches
 * the public releases/latest endpoint and compares the tag with the installed version.
 */
data class UpdateInfo(val latestTag: String, val htmlUrl: String, val notes: String)

object UpdateChecker {
    private const val ENDPOINT = "https://api.github.com/repos/SilentC0bra/SC-DOLPHY/releases/latest"

    suspend fun latest(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SC-Dolphy")
            }
            try {
                if (conn.responseCode != 200) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                UpdateInfo(
                    latestTag = json.optString("tag_name").removePrefix("v"),
                    htmlUrl = json.optString("html_url"),
                    notes = json.optString("body"),
                )
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    /** true when [latest] is newer than [current] (semver-ish compare, numeric parts). */
    fun isNewer(latest: String, current: String): Boolean {
        val a = latest.trim().split('.', '-').mapNotNull { it.toIntOrNull() }
        val b = current.trim().split('.', '-').mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun openRelease(context: Context, url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}
