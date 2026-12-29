package com.droid.dolphy.hub

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.ConsumerIrManager
import android.nfc.NfcAdapter
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.droid.dolphy.R

/** One hardware or permission capability the tools depend on. */
data class ReadinessItem(
    val label: String,
    val ready: Boolean,
    val detail: String,
)

/** Gold used for pinned tools and the hub accents. */
val HubGold = Color(0xFFF2C14E)

private fun granted(context: Context, permission: String): Boolean =
    context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

private fun bluetoothState(context: Context): Pair<Boolean, String> {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val adapter = manager?.adapter ?: return false to "no adapter"
    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    if (needsPermission && !granted(context, Manifest.permission.BLUETOOTH_CONNECT)) {
        return false to "permission"
    }
    return adapter.isEnabled to if (adapter.isEnabled) "on" else "off"
}

private fun readiness(context: Context): List<ReadinessItem> {
    val items = ArrayList<ReadinessItem>(5)

    val ir = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    val hasIr = ir?.hasIrEmitter() == true
    items += ReadinessItem("Infrared", hasIr, if (hasIr) "emitter ready" else "no emitter")

    val nfcAdapter = NfcAdapter.getDefaultAdapter(context)
    val nfcOn = nfcAdapter?.isEnabled == true
    items += ReadinessItem("NFC", nfcOn, if (nfcAdapter == null) "no hardware" else if (nfcOn) "on" else "off")

    val (btOn, btDetail) = bluetoothState(context)
    items += ReadinessItem("Bluetooth", btOn, btDetail)

    val location = granted(context, Manifest.permission.ACCESS_FINE_LOCATION)
    items += ReadinessItem("Location", location, if (location) "granted" else "needed for scans")

    val nfcPermission = granted(context, Manifest.permission.NFC)
    items += ReadinessItem("NFC access", nfcPermission, if (nfcPermission) "granted" else "not granted")

    return items
}

/**
 * Device readiness card: what the tools in this app can actually do right now,
 * shown above the pinned tools on the hub.
 */
@Composable
fun DeviceReadinessCard(
    modifier: Modifier = Modifier,
    onOpenDetails: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val items = remember { readiness(context) }
    val readyCount = items.count { it.ready }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.hub_readiness_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.hub_readiness_count, readyCount, items.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = HubGold,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.size(10.dp))
            items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .size(18.dp)
                            .background(
                                color = if (item.ready) Color(0xFF2E7D5B) else MaterialTheme.colorScheme.error,
                                shape = CircleShape,
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (item.ready) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (onOpenDetails != null) {
                TextButton(onClick = onOpenDetails, modifier = Modifier.padding(top = 4.dp)) {
                    Text(stringResource(R.string.hub_readiness_details), color = HubGold)
                }
            }
        }
    }
}
