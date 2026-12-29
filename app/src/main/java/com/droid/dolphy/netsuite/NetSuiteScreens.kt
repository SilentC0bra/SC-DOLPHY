package com.droid.dolphy.netsuite

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.droid.dolphy.R
import com.droid.dolphy.bottomBarContentPadding
import com.droid.dolphy.hub.HubGold
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTime(millis: Long): String =
    if (millis <= 0) "-" else SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(millis))

@Composable
fun NetworkInventoryScreen(navController: NavController) {
    NetSuiteScaffold(stringResource(R.string.net_inventory_title), navController) { modifier ->
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var devices by remember { mutableStateOf<List<NetDevice>>(emptyList()) }
        var scanning by remember { mutableStateOf(false) }
        var progress by remember { mutableStateOf(0 to 0) }
        var lastScan by remember { mutableStateOf(0L) }

        fun runScan() {
            scope.launch {
                scanning = true
                progress = 0 to 0
                val known = NetworkInventoryStore.load(context)
                val fresh = LanSweep.sweep(context) { done, total -> progress = done to total }
                val merged = NetworkInventoryStore.merge(known, fresh)
                NetworkInventoryStore.save(context, merged)
                devices = merged
                lastScan = System.currentTimeMillis()
                scanning = false
            }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = bottomBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.net_inventory_howto),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!NetStatus.snapshot(context).onWifi) {
                Text(
                    text = stringResource(R.string.net_inventory_need_wifi),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { runScan() }, enabled = !scanning) {
                    if (scanning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(stringResource(R.string.net_scan_now))
                }
                OutlinedButton(
                    onClick = {
                        NetworkInventoryStore.clear(context)
                        devices = emptyList()
                        lastScan = 0
                    },
                    enabled = !scanning,
                ) { Text(stringResource(R.string.net_inventory_forget)) }
            }
            if (scanning) {
                Text(
                    text = "${progress.first}/${progress.second}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HubGold,
                )
            }
            val newCount = devices.count { it.isNew }
            if (devices.isNotEmpty()) {
                Text(
                    text = "${devices.size} " + stringResource(R.string.net_inventory_devices) +
                        if (newCount > 0) "  ·  $newCount " + stringResource(R.string.net_inventory_new) else "",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            devices.forEach { device ->
                Card(
                    colors = CardDefaults.cardColors(
                        if (device.isNew) HubGold.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                device.ip,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (device.isNew) {
                                Text(
                                    stringResource(R.string.net_inventory_new_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HubGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        if (device.hostname.isNotBlank()) {
                            Text(device.hostname, style = MaterialTheme.typography.bodySmall)
                        }
                        if (device.openPorts.isNotEmpty()) {
                            Text(
                                device.openPorts.joinToString("  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            stringResource(R.string.net_inventory_first_seen) + " " + formatTime(device.firstSeen),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (lastScan > 0) {
                Text(
                    text = stringResource(R.string.net_inventory_last_scan) + " " + formatTime(lastScan),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun TrackerFinderScreen(navController: NavController) {
    NetSuiteScaffold(stringResource(R.string.net_tracker_title), navController) { modifier ->
        val context = LocalContext.current
        var granted by remember { mutableStateOf(TrackerScanner(context).permissionGranted()) }
        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { granted = TrackerScanner(context).permissionGranted() }

        if (!granted) {
            Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.net_perm_needed), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.net_tracker_perm_detail),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { launcher.launch(TrackerScanner(context).requiredPermissions()) }) {
                    Text(stringResource(R.string.net_perm_grant))
                }
            }
            return@NetSuiteScaffold
        }

        val scanner = remember { TrackerScanner(context) }
        var sightings by remember { mutableStateOf<List<TrackerSighting>>(emptyList()) }
        var scanning by remember { mutableStateOf(false) }

        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = bottomBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.net_tracker_howto),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (scanning) {
                            scanner.stop()
                            scanning = false
                        } else {
                            scanner.reset()
                            sightings = emptyList()
                            scanner.start { sightings = it }
                            scanning = true
                        }
                    },
                ) {
                    Text(
                        stringResource(
                            if (scanning) R.string.net_tracker_stop else R.string.net_tracker_start,
                        ),
                    )
                }
            }
            if (sightings.isEmpty()) {
                Text(
                    text = stringResource(if (scanning) R.string.net_tracker_waiting else R.string.net_tracker_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            sightings.forEach { sighting ->
                Card(
                    colors = CardDefaults.cardColors(
                        if (sighting.followsYou) Color(0x33E5534B) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            sighting.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            sighting.address,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "${sighting.rssi} dBm  ·  ${sighting.count} " +
                                stringResource(R.string.net_tracker_hits) + "  ·  ${sighting.minutesSeen} min",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (sighting.followsYou) {
                            Text(
                                stringResource(R.string.net_tracker_following),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE5534B),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HiddenCameraScreen(navController: NavController) {
    NetSuiteScaffold(stringResource(R.string.net_camera_title), navController) { modifier ->
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var scanning by remember { mutableStateOf(false) }
        var cameras by remember { mutableStateOf<List<NetDevice>>(emptyList()) }
        var suspiciousNetworks by remember { mutableStateOf<List<WifiNetwork>>(emptyList()) }
        var scanned by remember { mutableStateOf(false) }

        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = bottomBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.net_camera_howto),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!NetStatus.snapshot(context).onWifi) {
                Text(
                    text = stringResource(R.string.net_inventory_need_wifi),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = {
                    scope.launch {
                        scanning = true
                        val devices = LanSweep.sweep(context)
                        cameras = CameraFinder.camerasFrom(devices)
                        suspiciousNetworks = CameraFinder.suspiciousNetworks(WifiSuite.scan(context))
                        scanned = true
                        scanning = false
                    }
                },
                enabled = !scanning,
            ) {
                if (scanning) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                }
                Text(stringResource(R.string.net_scan_now))
            }

            if (scanned) {
                Text(
                    text = stringResource(R.string.net_camera_on_network) + " (${cameras.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (cameras.isEmpty()) {
                    Text(
                        stringResource(R.string.net_camera_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                cameras.forEach { camera ->
                    Card(
                        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(camera.ip, style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace)
                            if (camera.hostname.isNotBlank()) {
                                Text(camera.hostname, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                camera.openPorts.joinToString("  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (camera.vendor.isNotBlank()) {
                                Text(camera.vendor, style = MaterialTheme.typography.labelSmall, color = HubGold)
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.net_camera_networks) + " (${suspiciousNetworks.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp),
                )
                suspiciousNetworks.forEach { network ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(network.ssid, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            "${network.rssi?.let { "$it dBm" } ?: "—"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.net_camera_disclaimer),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

private data class SuiteCard(val title: String, val description: String, val route: String)

@Composable
fun NetworkSuiteScreen(navController: NavController) {
    NetSuiteScaffold(stringResource(R.string.net_suite_title), navController) { modifier ->
        val cards = listOf(
            SuiteCard(
                stringResource(R.string.net_wifi_audit_title),
                stringResource(R.string.net_wifi_audit_desc),
                "net_wifi_audit",
            ),
            SuiteCard(
                stringResource(R.string.net_heatmap_title),
                stringResource(R.string.net_heatmap_desc),
                "net_heatmap",
            ),
            SuiteCard(
                stringResource(R.string.net_inventory_title),
                stringResource(R.string.net_inventory_desc),
                "net_inventory",
            ),
            SuiteCard(
                stringResource(R.string.net_tracker_title),
                stringResource(R.string.net_tracker_desc),
                "net_trackers",
            ),
            SuiteCard(
                stringResource(R.string.net_camera_title),
                stringResource(R.string.net_camera_desc),
                "net_cameras",
            ),
        )
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = bottomBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            cards.forEach { card ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate(card.route) },
                    colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerHigh),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(card.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            card.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
