package com.droid.dolphy.netsuite

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.ParcelUuid

data class TrackerSighting(
    val address: String,
    val label: String,
    val rssi: Int,
    val count: Int,
    val firstSeen: Long,
    val lastSeen: Long,
) {
    val minutesSeen: Long get() = ((lastSeen - firstSeen) / 60000L).coerceAtLeast(0)
    val followsYou: Boolean get() = count >= 8 && minutesSeen >= 5
}

/**
 * Looks for BLE beacons that are known to be item trackers. Everything here is
 * passive: it only reads advertisements the tags already broadcast.
 */
class TrackerScanner(private val context: Context) {

    private val sightings = LinkedHashMap<String, TrackerSighting>()
    private var callback: ScanCallback? = null
    private var scanner: android.bluetooth.le.BluetoothLeScanner? = null

    val isSupported: Boolean
        get() {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            return manager?.adapter?.isEnabled == true && manager.adapter.bluetoothLeScanner != null
        }

    fun start(onUpdate: (List<TrackerSighting>) -> Unit) {
        if (callback != null) return
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter = manager?.adapter ?: return
        val leScanner = adapter.bluetoothLeScanner ?: return
        scanner = leScanner

        val scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val record = result.scanRecord ?: return
                val label = trackerLabel(record.serviceUuids, record.serviceData.keys, record.manufacturerSpecificData) ?: return
                val address = result.device?.address ?: return
                val now = System.currentTimeMillis()
                val previous = sightings[address]
                sightings[address] = TrackerSighting(
                    address = address,
                    label = label,
                    rssi = result.rssi,
                    count = (previous?.count ?: 0) + 1,
                    firstSeen = previous?.firstSeen ?: now,
                    lastSeen = now,
                )
                onUpdate(sightings.values.sortedByDescending { it.rssi })
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach { onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
            }

            override fun onScanFailed(errorCode: Int) {
                onUpdate(sightings.values.toList())
            }
        }
        callback = scanCallback
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        runCatching { leScanner.startScan(null, settings, scanCallback) }
    }

    fun stop() {
        val scanCallback = callback ?: return
        runCatching { scanner?.stopScan(scanCallback) }
        callback = null
    }

    fun reset() {
        sightings.clear()
    }

    private fun shortUuid(uuid: ParcelUuid): String =
        uuid.uuid.toString().lowercase().removePrefix("0000").substringBefore("-")

    private fun trackerLabel(
        services: List<ParcelUuid>?,
        serviceDataKeys: Set<ParcelUuid>,
        manufacturerData: android.util.SparseArray<ByteArray>?,
    ): String? {
        val uuids = (services.orEmpty() + serviceDataKeys).map { shortUuid(it) }.toSet()
        if ("fd6f" in uuids) return "Apple Find My"
        if ("feed" in uuids) return "Tile"
        if ("fd5a" in uuids) return "Samsung SmartTag"
        if ("fe65" in uuids) return "Chipolo"
        if ("fe2c" in uuids) return "Google Fast Pair"
        if ("fe9f" in uuids) return "Google Find My Device"
        if (manufacturerData != null) {
            for (index in 0 until manufacturerData.size()) {
                when (manufacturerData.keyAt(index)) {
                    0x004C -> {
                        val payload = manufacturerData.valueAt(index)
                        if (payload.size >= 2 && payload[0] == 0x12.toByte()) return "Apple Find My"
                        if (payload.size >= 2 && payload[0] == 0x07.toByte()) return "Apple accessory"
                    }
                    0x015D -> return "Tile"
                    0x0075 -> return "Samsung SmartTag"
                }
            }
        }
        return null
    }

    fun permissionGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_SCAN) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(android.Manifest.permission.BLUETOOTH_SCAN, android.Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION)
        }
}
