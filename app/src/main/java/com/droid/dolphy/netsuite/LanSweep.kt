package com.droid.dolphy.netsuite

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.wifi.WifiManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class NetDevice(
    val ip: String,
    val hostname: String = "",
    val vendor: String = "",
    val openPorts: List<Int> = emptyList(),
    val firstSeen: Long = 0,
    val lastSeen: Long = 0,
    val isNew: Boolean = false,
    val looksLikeCamera: Boolean = false,
) {
    val key: String get() = ip
}

/** Ports that tell us what a device is, without any privileged access. */
private val PROBE_PORTS = listOf(80, 443, 22, 445, 554, 8000, 8080, 8554, 9100, 37777)

private val CAMERA_PORTS = setOf(554, 8554, 37777)

private val CAMERA_HOST_WORDS = listOf(
    "camera", "cam", "ipcam", "ipc", "nvr", "dvr", "hikvision", "dahua", "axis",
    "reolink", "tapo", "wyze", "arlo", "esp32", "esp8266", "doorbell",
)

/** Vendor hints from the HTTP server banner, read from an unauthenticated GET. */
private val CAMERA_BANNERS = listOf(
    "hikvision", "dahua", "goahead", "boa/", "webs", "axis", "reolink", "tapo",
    "esp32", "netwave", "uc-httpd", "mini_httpd",
)

object LanSweep {

    fun localAddress(context: Context): String? {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = connectivity?.activeNetwork ?: return null
        val properties: LinkProperties = connectivity.getLinkProperties(network) ?: return null
        return properties.linkAddresses
            .firstOrNull { it.address is java.net.Inet4Address }
            ?.address?.hostAddress
    }

    fun subnetPrefix(context: Context): String? {
        val address = localAddress(context) ?: return null
        val parts = address.split(".")
        if (parts.size != 4) return null
        return parts.take(3).joinToString(".")
    }

    fun gateway(context: Context): String? {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = connectivity?.activeNetwork
        val properties = runCatching {
            network?.let { connectivity?.getLinkProperties(it) }
        }.getOrNull()
        val route = properties?.routes?.firstOrNull {
            val gateway = it.gateway
            gateway is java.net.Inet4Address && !gateway.isAnyLocalAddress
        }
        (route?.gateway as? java.net.Inet4Address)?.hostAddress?.let { return it }
        @Suppress("DEPRECATION")
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        @Suppress("DEPRECATION")
        val dhcp = wifi?.dhcpInfo ?: return null
        val gateway = dhcp.gateway
        if (gateway == 0) return null
        return "${gateway and 0xff}.${(gateway shr 8) and 0xff}.${(gateway shr 16) and 0xff}.${(gateway shr 24) and 0xff}"
    }

    private fun reachable(address: InetAddress, timeoutMs: Int): Boolean =
        runCatching { address.isReachable(timeoutMs) }.getOrDefault(false)

    private fun portOpen(ip: String, port: Int, timeoutMs: Int): Boolean = runCatching {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(ip, port), timeoutMs)
            true
        }
    }.getOrDefault(false)

    private fun httpBanner(ip: String): String = runCatching {
        val socket = Socket()
        socket.connect(InetSocketAddress(ip, 80), 400)
        socket.soTimeout = 700
        socket.getOutputStream().write("GET / HTTP/1.0\r\nHost: $ip\r\n\r\n".toByteArray())
        val text = socket.getInputStream().bufferedReader().readLine().orEmpty()
        socket.close()
        text
    }.getOrDefault("")

    suspend fun sweep(
        context: Context,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): List<NetDevice> = withContext(Dispatchers.IO) {
        val prefix = subnetPrefix(context) ?: return@withContext emptyList()
        val hosts = (1..254).map { "$prefix.$it" }
        var done = 0
        val found = ArrayList<NetDevice>()

        coroutineScope {
            hosts.chunked(32).forEach { chunk ->
                val results = chunk.map { ip ->
                    async(Dispatchers.IO) {
                        val address = runCatching { InetAddress.getByName(ip) }.getOrNull()
                            ?: return@async null
                        if (!reachable(address, 300)) return@async null
                        val hostname = runCatching { address.canonicalHostName }
                            .getOrNull()
                            ?.takeIf { it.isNotBlank() && it != ip }
                            .orEmpty()
                        val openPorts = PROBE_PORTS.filter { portOpen(ip, it, 220) }
                        val banner = if (80 in openPorts) httpBanner(ip).lowercase() else ""
                        val vendor = CAMERA_BANNERS.firstOrNull { banner.contains(it) }.orEmpty()
                        val camera = openPorts.any { it in CAMERA_PORTS } ||
                            CAMERA_HOST_WORDS.any { hostname.lowercase().contains(it) } ||
                            CAMERA_BANNERS.any { banner.contains(it) }
                        NetDevice(
                            ip = ip,
                            hostname = hostname,
                            vendor = vendor,
                            openPorts = openPorts,
                            looksLikeCamera = camera,
                        )
                    }
                }.awaitAll()
                results.filterNotNull().forEach { found += it }
                done += chunk.size
                onProgress(done, hosts.size)
            }
        }
        found.sortedWith(compareBy({ it.ip.split(".").last().toIntOrNull() ?: 0 }))
    }
}

object NetworkInventoryStore {
    private const val FILE = "network_inventory.json"

    private fun file(context: Context) = File(context.applicationContext.filesDir, FILE)

    fun load(context: Context): List<NetDevice> {
        val raw = runCatching { file(context).readText() }.getOrNull() ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val ports = obj.optJSONArray("ports") ?: JSONArray()
                NetDevice(
                    ip = obj.optString("ip"),
                    hostname = obj.optString("host"),
                    vendor = obj.optString("vendor"),
                    openPorts = (0 until ports.length()).map { ports.optInt(it) },
                    firstSeen = obj.optLong("first"),
                    lastSeen = obj.optLong("last"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, devices: List<NetDevice>) {
        val array = JSONArray()
        devices.forEach { device ->
            val ports = JSONArray()
            device.openPorts.forEach { ports.put(it) }
            array.put(
                JSONObject()
                    .put("ip", device.ip)
                    .put("host", device.hostname)
                    .put("vendor", device.vendor)
                    .put("ports", ports)
                    .put("first", device.firstSeen)
                    .put("last", device.lastSeen),
            )
        }
        runCatching { file(context).writeText(array.toString()) }
    }

    /**
     * Merges a fresh sweep into what we knew before and marks the ones we have
     * never seen. That diff is what the new-device alert is built on.
     */
    fun merge(known: List<NetDevice>, fresh: List<NetDevice>, now: Long = System.currentTimeMillis()): List<NetDevice> {
        val byIp = known.associateBy { it.ip }
        return fresh.map { device ->
            val previous = byIp[device.ip]
            device.copy(
                firstSeen = previous?.firstSeen ?: now,
                lastSeen = now,
                isNew = previous == null,
            )
        }
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }
}

/** Camera heuristics on top of a sweep, plus the SSID side of the search. */
object CameraFinder {

    fun camerasFrom(devices: List<NetDevice>): List<NetDevice> = devices.filter { it.looksLikeCamera }

    private val SSID_PATTERNS = listOf(
        "ipc", "ipcam", "ip-cam", "cam-", "-cam", "camera", "nvr", "dvr", "hik",
        "dahua", "reolink", "tapo", "wyze", "arlo", "doorbell", "esp32", "esp8266",
    )

    fun suspiciousNetworks(networks: List<WifiNetwork>): List<WifiNetwork> =
        networks.filter { network ->
            val name = network.ssid.lowercase()
            SSID_PATTERNS.any { name.contains(it) }
        }
}
