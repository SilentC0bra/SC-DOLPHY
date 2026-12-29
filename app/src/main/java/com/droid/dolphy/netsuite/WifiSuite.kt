package com.droid.dolphy.netsuite

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class WifiSecurity { OPEN, WEP, WPA, WPA2, WPA3, UNKNOWN }

data class WifiNetwork(
    val ssid: String,
    val bssid: String,
    val rssi: Int,
    val frequencyMhz: Int,
    val security: WifiSecurity,
    val wps: Boolean,
    val channelWidthMhz: Int?,
)

/** 0 = fine, 1 = worth knowing, 2 = fix it. */
data class AuditFinding(val severity: Int, val title: String, val detail: String)

object WifiSuite {

    fun hasPermission(context: Context): Boolean {
        val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val nearby = Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) ==
            PackageManager.PERMISSION_GRANTED
        return fine && nearby
    }

    fun requiredPermissions(): Array<String> = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.NEARBY_WIFI_DEVICES)
    }.toTypedArray()

    private fun manager(context: Context): WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    fun wifiEnabled(context: Context): Boolean = manager(context)?.isWifiEnabled == true

    fun classify(capabilities: String): WifiSecurity {
        val caps = capabilities.uppercase()
        return when {
            caps.contains("SAE") -> WifiSecurity.WPA3
            caps.contains("RSN") || caps.contains("WPA2") -> WifiSecurity.WPA2
            caps.contains("WPA") -> WifiSecurity.WPA
            caps.contains("WEP") -> WifiSecurity.WEP
            else -> WifiSecurity.OPEN
        }
    }

    fun bandLabel(frequencyMhz: Int): String = when {
        frequencyMhz >= 5925 -> "6 GHz"
        frequencyMhz >= 4900 -> "5 GHz"
        frequencyMhz >= 2400 -> "2.4 GHz"
        else -> "unknown"
    }

    fun channelOf(frequencyMhz: Int): Int = when {
        frequencyMhz == 2484 -> 14
        frequencyMhz in 2412..2472 -> (frequencyMhz - 2407) / 5
        frequencyMhz in 4910..5895 -> (frequencyMhz - 5000) / 5
        frequencyMhz in 5955..7115 -> (frequencyMhz - 5950) / 5
        else -> 0
    }

    @Suppress("DEPRECATION")
    fun scan(context: Context): List<WifiNetwork> {
        val wifi = manager(context) ?: return emptyList()
        val results = runCatching { wifi.scanResults }.getOrDefault(emptyList())
        return results.map { result ->
            WifiNetwork(
                ssid = result.SSID?.takeIf { it.isNotBlank() } ?: "(hidden)",
                bssid = result.BSSID.orEmpty(),
                rssi = result.level,
                frequencyMhz = result.frequency,
                security = classify(result.capabilities.orEmpty()),
                wps = runCatching {
                    result.javaClass.getField("wpsAvailable").getBoolean(result)
                }.getOrDefault(false),
                channelWidthMhz = runCatching {
                    val field = result.javaClass.getField("channelWidth")
                    field.getInt(result).takeIf { it > 0 }
                }.getOrNull(),
            )
        }.sortedByDescending { it.rssi }
    }

    fun connected(context: Context): WifiNetwork? {
        val wifi = manager(context) ?: return null
        @Suppress("DEPRECATION")
        val info = wifi.connectionInfo ?: return null
        @Suppress("DEPRECATION")
        val ssid = info.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" } ?: return null
        // WifiInfo no longer exposes the security string on current SDKs, so the
        // encryption type comes from the scan result for the same access point.
        val bssid = info.bssid.orEmpty()
        val match = runCatching {
            wifi.scanResults.firstOrNull { it.BSSID.equals(bssid, ignoreCase = true) }
        }.getOrNull()
        return WifiNetwork(
            ssid = ssid,
            bssid = bssid,
            rssi = info.rssi,
            frequencyMhz = info.frequency,
            security = match?.let { classify(it.capabilities.orEmpty()) } ?: WifiSecurity.UNKNOWN,
            wps = false,
            channelWidthMhz = null,
        )
    }

    fun audit(connected: WifiNetwork?, neighbours: List<WifiNetwork>): List<AuditFinding> {
        val findings = ArrayList<AuditFinding>()
        if (connected == null) {
            findings += AuditFinding(1, "Not connected", "Join a network to run the audit.")
            return findings
        }
        when (connected.security) {
            WifiSecurity.OPEN -> findings += AuditFinding(
                2,
                "Open network",
                "No encryption. Anyone in range can read the traffic.",
            )
            WifiSecurity.WEP -> findings += AuditFinding(
                2,
                "WEP encryption",
                "WEP is broken and can be cracked in minutes. Move to WPA2 or WPA3.",
            )
            WifiSecurity.WPA -> findings += AuditFinding(
                1,
                "WPA (first generation)",
                "Older encryption with known weaknesses. WPA2 or WPA3 is safer.",
            )
            WifiSecurity.WPA2 -> findings += AuditFinding(
                0,
                "WPA2",
                "Solid. WPA3 is better if the router offers it.",
            )
            WifiSecurity.WPA3 -> findings += AuditFinding(0, "WPA3", "Current standard. Good.")
            WifiSecurity.UNKNOWN -> findings += AuditFinding(1, "Encryption unknown", "Could not read the security type.")
        }
        if (connected.wps) {
            findings += AuditFinding(2, "WPS enabled", "WPS can be attacked to recover the Wi-Fi password.")
        }
        if (connected.rssi <= -75) {
            findings += AuditFinding(1, "Weak signal", "${connected.rssi} dBm. Expect drops at this level.")
        }
        val sameChannel = neighbours.filter {
            it.bssid != connected.bssid && channelOf(it.frequencyMhz) == channelOf(connected.frequencyMhz) &&
                it.rssi > -80
        }
        if (sameChannel.size >= 3) {
            findings += AuditFinding(
                1,
                "Crowded channel",
                "${sameChannel.size} other networks share channel ${channelOf(connected.frequencyMhz)}.",
            )
        }
        if (connected.frequencyMhz in 2400..2500 && neighbours.any { it.frequencyMhz >= 4900 && it.rssi > -70 }) {
            findings += AuditFinding(0, "5 GHz available", "A strong 5 GHz network is in range; it is usually less crowded.")
        }
        val open = neighbours.count { it.security == WifiSecurity.OPEN }
        if (open > 0) {
            findings += AuditFinding(0, "$open open network(s) nearby", "Avoid joining networks without a password.")
        }
        return findings
    }
}

data class HeatCell(val row: Int, val col: Int, val rssi: Int, val samples: Int)

data class HeatSession(
    val id: Long,
    val ssid: String,
    val createdAt: Long,
    val rows: Int,
    val cols: Int,
    val cells: List<HeatCell>,
) {
    fun rssiAt(row: Int, col: Int): Int? = cells.firstOrNull { it.row == row && it.col == col }?.rssi
}

object HeatmapStore {
    private const val FILE = "wifi_heatmaps.json"

    private fun file(context: Context) = File(context.applicationContext.filesDir, FILE)

    fun load(context: Context): List<HeatSession> {
        val raw = runCatching { file(context).readText() }.getOrNull() ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val cellsArray = obj.optJSONArray("cells") ?: JSONArray()
                val cells = (0 until cellsArray.length()).mapNotNull { cellIndex ->
                    val cell = cellsArray.optJSONObject(cellIndex) ?: return@mapNotNull null
                    HeatCell(
                        row = cell.optInt("r"),
                        col = cell.optInt("c"),
                        rssi = cell.optInt("dbm"),
                        samples = cell.optInt("n"),
                    )
                }
                HeatSession(
                    id = obj.optLong("id"),
                    ssid = obj.optString("ssid"),
                    createdAt = obj.optLong("at"),
                    rows = obj.optInt("rows", 6),
                    cols = obj.optInt("cols", 4),
                    cells = cells,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, session: HeatSession) {
        val all = load(context).filterNot { it.id == session.id } + session
        val array = JSONArray()
        all.sortedByDescending { it.createdAt }.take(20).forEach { entry ->
            val cells = JSONArray()
            entry.cells.forEach { cell ->
                cells.put(
                    JSONObject()
                        .put("r", cell.row)
                        .put("c", cell.col)
                        .put("dbm", cell.rssi)
                        .put("n", cell.samples),
                )
            }
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("ssid", entry.ssid)
                    .put("at", entry.createdAt)
                    .put("rows", entry.rows)
                    .put("cols", entry.cols)
                    .put("cells", cells),
            )
        }
        runCatching { file(context).writeText(array.toString()) }
    }

    fun delete(context: Context, id: Long) {
        val remaining = load(context).filterNot { it.id == id }
        runCatching { file(context).delete() }
        remaining.sortedBy { it.createdAt }.forEach { save(context, it) }
    }
}
