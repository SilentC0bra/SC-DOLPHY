package com.droid.dolphy.netsuite

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build

enum class NetTransport { WIFI, CELLULAR, ETHERNET, VPN, OTHER, NONE }

/**
 * One reading of the phone's network state, shared by every network-suite screen.
 *
 * The connection itself comes from ConnectivityManager, which reports the real
 * state without any location permission. WifiManager is only asked for the name,
 * the BSSID and the signal, and any of those may come back empty: Android hides
 * them unless location is granted and switched on, and a hidden name must never
 * be read as "not connected".
 */
data class NetSnapshot(
    val transport: NetTransport = NetTransport.NONE,
    val hasInternet: Boolean = false,
    val validated: Boolean = false,
    val ssid: String? = null,
    val bssid: String? = null,
    val rssi: Int? = null,
    val frequencyMhz: Int? = null,
) {
    val onWifi: Boolean get() = transport == NetTransport.WIFI
    val connected: Boolean get() = transport != NetTransport.NONE
}

object NetStatus {

    private fun cleanName(name: String?): String? {
        val value = name?.trim()?.trim('"') ?: return null
        return value.takeIf {
            it.isNotBlank() && it != "<unknown ssid>" && it != "0x" && !it.startsWith("<unknown")
        }
    }

    private fun validRssi(level: Int?): Int? = level?.takeIf { it in -126..0 }

    fun snapshot(context: Context): NetSnapshot {
        val manager = context.applicationContext
            .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = runCatching { manager?.activeNetwork }.getOrNull()
        val capabilities = runCatching {
            network?.let { manager?.getNetworkCapabilities(it) }
        }.getOrNull() ?: return NetSnapshot()
        val transport = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetTransport.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetTransport.CELLULAR
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetTransport.ETHERNET
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetTransport.VPN
            else -> NetTransport.OTHER
        }
        var snapshot = NetSnapshot(
            transport = transport,
            hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
            validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        )
        if (transport != NetTransport.WIFI) return snapshot

        val infos = ArrayList<WifiInfo>(2)
        if (Build.VERSION.SDK_INT >= 29) {
            runCatching { (capabilities.transportInfo as? WifiInfo)?.let { infos += it } }
        }
        runCatching {
            val wifi = context.applicationContext
                .getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            wifi?.connectionInfo?.let { infos += it }
        }
        for (info in infos) {
            if (snapshot.ssid == null) {
                @Suppress("DEPRECATION")
                snapshot = snapshot.copy(ssid = cleanName(info.ssid))
            }
            if (snapshot.bssid == null) {
                snapshot = snapshot.copy(
                    bssid = info.bssid?.takeIf { it.isNotBlank() && it != "02:00:00:00:00:00" },
                )
            }
            if (snapshot.rssi == null) {
                snapshot = snapshot.copy(rssi = validRssi(info.rssi))
            }
            if (snapshot.frequencyMhz == null) {
                snapshot = snapshot.copy(frequencyMhz = info.frequency.takeIf { it > 0 })
            }
        }
        return snapshot
    }

    /** Current link signal in dBm, or null when the phone is not on Wi-Fi or it cannot be read. */
    fun rssi(context: Context): Int? = snapshot(context).rssi

    /**
     * True when the active network reaches the internet. Validation is only a hint:
     * a network that has not been validated yet is still a network, and reporting it
     * as "offline" is what made the audit disagree with the phone.
     */
    fun isOnline(context: Context): Boolean {
        val snapshot = snapshot(context)
        return snapshot.connected && snapshot.hasInternet
    }
}
