package com.droid.dolphy.netsuite

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.droid.dolphy.R
import com.droid.dolphy.bottomBarContentPadding
import com.droid.dolphy.hub.HubGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetSuiteScaffold(
    title: String,
    navController: NavController,
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        content(Modifier.padding(padding))
    }
}

private fun severityColor(severity: Int): Color = when (severity) {
    2 -> Color(0xFFE5534B)
    1 -> Color(0xFFF2A33C)
    else -> Color(0xFF3FB57A)
}

@Composable
private fun WifiPermissionGate(onGranted: @Composable () -> Unit) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(WifiSuite.hasPermission(context)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted = WifiSuite.hasPermission(context) }

    if (granted) {
        onGranted()
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.net_perm_needed),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.net_perm_wifi_detail),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = { launcher.launch(WifiSuite.requiredPermissions()) }) {
            Text(stringResource(R.string.net_perm_grant))
        }
    }
}

@Composable
fun WifiSecurityScreen(navController: NavController) {
    NetSuiteScaffold(stringResource(R.string.net_wifi_audit_title), navController) { modifier ->
        WifiPermissionGate {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var loading by remember { mutableStateOf(false) }
            var connected by remember { mutableStateOf<WifiNetwork?>(null) }
            var neighbours by remember { mutableStateOf<List<WifiNetwork>>(emptyList()) }
            var findings by remember { mutableStateOf<List<AuditFinding>>(emptyList()) }

            fun refresh() {
                scope.launch {
                    loading = true
                    connected = WifiSuite.connected(context)
                    neighbours = WifiSuite.scan(context)
                    findings = WifiSuite.audit(context, connected, neighbours)
                    loading = false
                }
            }

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .padding(bottom = bottomBarContentPadding()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(onClick = { refresh() }, enabled = !loading) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(stringResource(R.string.net_scan_now))
                }

                if (!WifiSuite.wifiEnabled(context)) {
                    Text(
                        text = stringResource(R.string.net_wifi_off),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                connected?.let { network ->
                    Card(
                        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                network.ssid.ifBlank { stringResource(R.string.net_name_hidden) },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "${network.security.name}  ·  ${WifiSuite.bandLabel(network.frequencyMhz)} ch ${WifiSuite.channelOf(network.frequencyMhz)}  ·  ${network.rssi?.let { "$it dBm" } ?: "—"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                network.bssid,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                findings.forEach { finding ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(10.dp)
                                .background(severityColor(finding.severity), RoundedCornerShape(50)),
                        )
                        Text(
                            text = auditText(finding),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (neighbours.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.net_nearby_networks),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    neighbours.take(20).forEach { network ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(network.ssid, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${network.security.name}  ·  ${WifiSuite.bandLabel(network.frequencyMhz)} ch ${WifiSuite.channelOf(network.frequencyMhz)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                "${network.rssi?.let { "$it dBm" } ?: "—"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if ((network.rssi ?: -127) > -67) Color(0xFF3FB57A) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun heatColor(rssi: Int?): Color = when {
    rssi == null -> Color(0xFF2A3442)
    rssi >= -50 -> Color(0xFF2E7D5B)
    rssi >= -60 -> Color(0xFF63A54B)
    rssi >= -70 -> Color(0xFFC9A227)
    rssi >= -80 -> Color(0xFFC9762B)
    else -> Color(0xFFB3402F)
}

@Composable
fun WifiHeatmapScreen(navController: NavController) {
    NetSuiteScaffold(stringResource(R.string.net_heatmap_title), navController) { modifier ->
        WifiPermissionGate {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val rows = 6
            val cols = 4
            var cells by remember { mutableStateOf<Map<Pair<Int, Int>, HeatCell>>(emptyMap()) }
            var sampling by remember { mutableStateOf<Pair<Int, Int>?>(null) }
            var sessions by remember { mutableStateOf(HeatmapStore.load(context)) }
            var notice by remember { mutableStateOf<String?>(null) }
            val formatter = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .padding(bottom = bottomBarContentPadding()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.net_heatmap_howto),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val snapshot = NetStatus.snapshot(context)
                val liveRssi = snapshot.rssi ?: WifiSuite.currentRssi(context)
                Text(
                    text = if (snapshot.onWifi) {
                        (snapshot.ssid?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.net_name_hidden)) +
                            (liveRssi?.let { "  ·  $it dBm" }
                                ?: "  ·  " + stringResource(R.string.net_no_signal))
                    } else {
                        stringResource(R.string.net_not_on_wifi)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!snapshot.onWifi) {
                    Text(
                        text = stringResource(R.string.net_heatmap_need_wifi),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                notice?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (col in 0 until cols) {
                            val cell = cells[row to col]
                            val isSampling = sampling == (row to col)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(heatColor(cell?.rssi), RoundedCornerShape(12.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                    .clickable(enabled = sampling == null) {
                                        if (!NetStatus.snapshot(context).onWifi) {
                                            notice = context.getString(R.string.net_heatmap_need_wifi)
                                        } else {
                                            notice = null
                                            sampling = row to col
                                            scope.launch {
                                                val samples = ArrayList<Int>(10)
                                                repeat(10) {
                                                    WifiSuite.currentRssi(context)?.let { samples += it }
                                                    delay(500)
                                                }
                                                if (samples.isNotEmpty()) {
                                                    val average = samples.average().toInt()
                                                    cells = cells + (row to col to HeatCell(row, col, average, samples.size))
                                                } else {
                                                    notice = context.getString(R.string.net_heatmap_no_samples)
                                                }
                                                sampling = null
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSampling) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                    )
                                } else {
                                    Text(
                                        text = cell?.rssi?.toString() ?: "—",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (cells.isEmpty()) return@Button
                            val session = HeatSession(
                                id = System.currentTimeMillis(),
                                ssid = NetStatus.snapshot(context).ssid?.takeIf { it.isNotBlank() }
                                    ?: context.getString(R.string.net_name_hidden),
                                createdAt = System.currentTimeMillis(),
                                rows = rows,
                                cols = cols,
                                cells = cells.values.toList(),
                            )
                            HeatmapStore.save(context, session)
                            sessions = HeatmapStore.load(context)
                            cells = emptyMap()
                        },
                        enabled = cells.isNotEmpty() && sampling == null,
                    ) { Text(stringResource(R.string.net_heatmap_save)) }
                    OutlinedButton(
                        onClick = { cells = emptyMap() },
                        enabled = cells.isNotEmpty() && sampling == null,
                    ) { Text(stringResource(R.string.net_heatmap_clear)) }
                }

                if (sessions.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.net_heatmap_saved),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    sessions.forEach { session ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(session.ssid, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    formatter.format(Date(session.createdAt)) + "  ·  " +
                                        "${session.cells.size} " + stringResource(R.string.net_heatmap_points),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = {
                                HeatmapStore.delete(context, session.id)
                                sessions = HeatmapStore.load(context)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = HubGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun auditRes(kind: AuditKind): Int = when (kind) {
    AuditKind.NOT_CONNECTED -> R.string.net_audit_not_connected
    AuditKind.OFFLINE -> R.string.net_audit_offline
    AuditKind.OPEN -> R.string.net_audit_open
    AuditKind.WEP -> R.string.net_audit_wep
    AuditKind.WPA -> R.string.net_audit_wpa
    AuditKind.WPA2 -> R.string.net_audit_wpa2
    AuditKind.WPA3 -> R.string.net_audit_wpa3
    AuditKind.UNKNOWN_SECURITY -> R.string.net_audit_unknown
    AuditKind.WPS -> R.string.net_audit_wps
    AuditKind.WEAK_SIGNAL -> R.string.net_audit_weak
    AuditKind.CROWDED -> R.string.net_audit_crowded
    AuditKind.FIVE_GHZ -> R.string.net_audit_five
    AuditKind.OPEN_NEARBY -> R.string.net_audit_open_nearby
}

@Composable
private fun auditText(finding: AuditFinding): String = when (finding.kind) {
    AuditKind.CROWDED -> {
        val parts = finding.value.split("|")
        stringResource(R.string.net_audit_crowded, parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" })
    }
    AuditKind.WEAK_SIGNAL -> stringResource(R.string.net_audit_weak, finding.value)
    AuditKind.OPEN_NEARBY -> stringResource(R.string.net_audit_open_nearby, finding.value)
    else -> stringResource(auditRes(finding.kind))
}
