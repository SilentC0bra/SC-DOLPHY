package com.droid.dolphy.hardware

import android.content.Context
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.droid.dolphy.R

private data class Check(val label: String, val detail: String, val ok: Boolean, val weight: Int = 1)

/**
 * Hardware report card: what this specific phone can actually do with SC Dolphy.
 * Pure capability probing through PackageManager and the system services - nothing is transmitted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HardwareReportScreen(navController: NavController?) {
    val context = LocalContext.current
    val pm = remember { context.packageManager }

    fun feature(name: String): Boolean = runCatching { pm.hasSystemFeature(name) }.getOrDefault(false)

    val checks = remember {
        val nfcAdapter = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull()
        val btManager = runCatching {
            context.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager
        }.getOrNull()
        val adapter = btManager?.adapter
        val hasIr = feature(PackageManager.FEATURE_CONSUMER_IR)
        val hasNfc = feature(PackageManager.FEATURE_NFC)
        val hasBle = feature(PackageManager.FEATURE_BLUETOOTH_LE)
        val hasBt = adapter != null
        val hasWifi = feature(PackageManager.FEATURE_WIFI)
        val hasGps = feature(PackageManager.FEATURE_LOCATION_GPS)
        val hasUsb = feature(PackageManager.FEATURE_USB_HOST)
        val hasAccel = feature(PackageManager.FEATURE_SENSOR_ACCELEROMETER)
        val hasGyro = feature(PackageManager.FEATURE_SENSOR_GYROSCOPE)
        val hasMag = feature(PackageManager.FEATURE_SENSOR_COMPASS)
        val hasProx = feature(PackageManager.FEATURE_SENSOR_PROXIMITY)
        val hasCamera = feature(PackageManager.FEATURE_CAMERA_ANY)
        val hasMic = feature(PackageManager.FEATURE_MICROPHONE)
        val advSupported = runCatching { adapter?.isMultipleAdvertisementSupported == true }.getOrDefault(false)
        val nfcEnabled = runCatching { nfcAdapter?.isEnabled == true }.getOrDefault(false)
        val shizuku = runCatching { rikka.shizuku.Shizuku.pingBinder() }.getOrDefault(false)
        val root = runCatching {
            java.io.File("/system/bin/su").exists() || java.io.File("/system/xbin/su").exists()
        }.getOrDefault(false)

        listOf(
            Check("Infrared (IR blaster)", if (hasIr) "Built-in transmitter detected" else "No built-in IR; a USB-C IR dongle may work", hasIr, 2),
            Check("NFC", if (hasNfc) (if (nfcEnabled) "Present and enabled" else "Present, currently switched off") else "Not available on this phone", hasNfc, 2),
            Check("Bluetooth", if (hasBt) "Adapter present" else "Not available", hasBt),
            Check("BLE advertising", if (advSupported) "Can advertise as a peripheral" else "Advertising not supported", advSupported, 2),
            Check("Wi-Fi", if (hasWifi) "Wi-Fi radio present" else "Not available", hasWifi),
            Check("GPS", if (hasGps) "Location hardware present" else "Not available", hasGps),
            Check("USB host (OTG)", if (hasUsb) "Can drive USB devices" else "No USB host support", hasUsb),
            Check("Accelerometer", if (hasAccel) "Present" else "Missing", hasAccel),
            Check("Gyroscope", if (hasGyro) "Present" else "Missing", hasGyro),
            Check("Magnetometer", if (hasMag) "Present" else "Missing", hasMag),
            Check("Proximity sensor", if (hasProx) "Present" else "Missing", hasProx),
            Check("Camera", if (hasCamera) "Present" else "Missing", hasCamera),
            Check("Microphone", if (hasMic) "Present" else "Missing", hasMic),
            Check("Shizuku", if (shizuku) "Service reachable" else "Not running (optional, unlocks privileged tools)", shizuku),
            Check("Root", if (root) "su binary found" else "Not rooted (optional)", root),
        )
    }

    val earned = checks.filter { it.ok }.sumOf { it.weight }
    val total = checks.sumOf { it.weight }
    val score = if (total == 0) 0 else (earned * 100) / total
    val accent = MaterialTheme.colorScheme.primary

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.hardware_report_title)) },
                navigationIcon = {
                    if (navController != null) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$score%",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = stringResource(R.string.hardware_report_score, Build.MANUFACTURER, Build.MODEL),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { score / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.hardware_report_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(count = checks.size) { index ->
                val check = checks[index]
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (check.ok) Color(0xFF2E7D32).copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (check.ok) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = if (check.ok) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(check.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                check.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
