package com.droid.dolphy.network

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.droid.dolphy.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * Read-only network diagnostics: what this phone is connected to, which networks are
 * around, and how strong they are. No packet injection, no password testing, no attacks.
 */
private data class WifiRow(
    val ssid: String,
    val level: Int,
    val frequency: Int,
    val capabilities: String,
    val bssid: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkDiagnosticsScreen(navController: NavController?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wifiManager = remember { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager }

    var networks by remember { mutableStateOf<List<WifiRow>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var connectionInfo by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        permissionDenied = result.values.any { !it }
        if (result.values.all { it }) {
            scanning = true
        }
    }

    fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES, Manifest.permission.ACCESS_FINE_LOCATION)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    fun hasPermissions(): Boolean = requiredPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun loadConnectionInfo() {
        connectionInfo = runCatching {
            val info = wifiManager?.connectionInfo ?: return@runCatching emptyList()
            val dhcp = runCatching { wifiManager?.dhcpInfo }.getOrNull()
            val ip = intToIp(info.ipAddress)
            val list = mutableListOf<Pair<String, String>>()
            if (info.ssid != null) list += "SSID" to info.ssid.trim('"')
            list += "IP" to ip
            list += "Gateway" to intToIp(dhcp?.gateway ?: 0)
            list += "DNS" to intToIp(dhcp?.dns1 ?: 0)
            list += "Link speed" to "${info.linkSpeed} Mbps"
            list += "Frequency" to "${info.frequency} MHz"
            list += "RSSI" to "${info.rssi} dBm"
            list
        }.getOrDefault(emptyList())
    }

    fun scanNetworks() {
        if (!hasPermissions()) {
            permissionLauncher.launch(requiredPermissions())
            return
        }
        scanning = true
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching { wifiManager?.startScan() }
                kotlinx.coroutines.delay(1200)
                val results = runCatching { wifiManager?.scanResults }.getOrNull().orEmpty()
                networks = results
                    .map { r ->
                        WifiRow(
                            ssid = r.SSID ?: "",
                            level = r.level,
                            frequency = r.frequency,
                            capabilities = r.capabilities ?: "",
                            bssid = r.BSSID ?: "",
                        )
                    }
                    .filter { it.ssid.isNotBlank() }
                    .sortedByDescending { it.level }
                loadConnectionInfo()
            }
            scanning = false
        }
    }

    LaunchedEffect(Unit) {
        loadConnectionInfo()
        if (hasPermissions()) scanNetworks()
    }

    val gateway = connectionInfo.firstOrNull { it.first == "Gateway" }?.second

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.network_diagnostics_title)) },
                navigationIcon = {
                    if (navController != null) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.Default.Router, contentDescription = null)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { scanNetworks() }) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.ir_search))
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.network_connection_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (connectionInfo.isEmpty()) {
                            Text(stringResource(R.string.network_no_connection), style = MaterialTheme.typography.bodyMedium)
                        } else {
                            connectionInfo.forEach { (k, v) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        if (!gateway.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("http://$gateway")))
                                }
                            }) {
                                Icon(Icons.Default.Router, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.network_admin_panel))
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.network_nearby_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (permissionDenied) {
                item {
                    Text(
                        text = stringResource(R.string.network_permission_needed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (scanning) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            }

            items(networks) { network ->
                val secured = !network.capabilities.contains("WPA") && !network.capabilities.contains("WEP")
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(network.ssid, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${network.frequency} MHz · ${if (secured) stringResource(R.string.network_open) else stringResource(R.string.network_secured)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${network.level} dBm",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clickable { navController?.navigate("other/lan_scanner") },
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Router, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.lan_tools_title), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

private fun intToIp(value: Int): String {
    if (value == 0) return "—"
    return "${value and 0xff}.${value shr 8 and 0xff}.${value shr 16 and 0xff}.${value shr 24 and 0xff}"
}

@Suppress("unused")
private fun localInterfaceAddresses(): List<String> = runCatching {
    NetworkInterface.getNetworkInterfaces().toList()
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>()
        .map { it.hostAddress ?: "" }
}.getOrDefault(emptyList())
