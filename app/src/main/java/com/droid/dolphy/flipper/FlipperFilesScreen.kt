package com.droid.dolphy.flipper

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.droid.dolphy.R
import com.droid.dolphy.bottomBarContentPadding
import com.droid.dolphy.UserIrRemote
import com.droid.dolphy.UserIrRemoteStore
import com.droid.dolphy.hub.HubGold
import com.droid.dolphy.qr.QrGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.io.File

private fun shareFile(context: Context, file: File, mime: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlipperFilesScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    UserIrRemoteStore.ensureLoaded(context)

    var files by remember { mutableStateOf(FlipperFileStore.list(context)) }
    var preview by remember { mutableStateOf<Pair<String, String>?>(null) }
    var qr by remember { mutableStateOf<Pair<UserIrRemote, String>?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingExport by remember { mutableStateOf<UserIrRemote?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        val remote = pendingExport
        pendingExport = null
        if (uri != null && remote != null) {
            scope.launch(Dispatchers.IO) {
                val text = IrExporter.toIrText(remote)
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(text.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess { message = context.getString(R.string.flipper_export_done) }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            var failed = 0
            uris.forEach { uri ->
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
                FlipperFileStore.importUri(context, uri, name).onFailure { failed++ }
            }
            files = FlipperFileStore.list(context)
            if (failed > 0) message = context.getString(R.string.flipper_import_failed)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.flipper_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = bottomBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.flipper_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = HubGold)
            }

            Text(
                text = stringResource(R.string.flipper_my_remotes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp),
            )
            val remotes = UserIrRemoteStore.remotes()
            if (remotes.isEmpty()) {
                Text(
                    stringResource(R.string.flipper_no_remotes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            remotes.forEach { remote ->
                Card(
                    colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerHigh),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            remote.fileName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "${remote.commands.size} " + stringResource(R.string.flipper_buttons),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                pendingExport = remote
                                exportLauncher.launch(IrExporter.suggestedFileName(remote))
                            }) { Text(stringResource(R.string.flipper_export)) }
                            OutlinedButton(onClick = {
                                val text = IrExporter.toIrText(remote)
                                val dir = File(context.cacheDir, "shared_ir").apply { mkdirs() }
                                val file = File(dir, IrExporter.suggestedFileName(remote))
                                runCatching { file.writeText(text) }
                                shareFile(context, file, "text/plain")
                            }) { Text(stringResource(R.string.flipper_share)) }
                            OutlinedButton(onClick = {
                                val payload = IrQrPayload.encode(remote)
                                if (payload == null) {
                                    message = context.getString(R.string.flipper_qr_too_big)
                                } else {
                                    qr = remote to payload
                                }
                            }) { Text(stringResource(R.string.flipper_qr)) }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.flipper_files),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp),
            )
            Button(onClick = {
                importLauncher.launch(
                    arrayOf(
                        "application/octet-stream",
                        "text/plain",
                        "*/*",
                    ),
                )
            }) { Text(stringResource(R.string.flipper_import)) }
            if (files.isEmpty()) {
                Text(
                    stringResource(R.string.flipper_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            files.forEach { entry ->
                Card(
                    colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerHigh),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                entry.kind.uppercase() + "  ·  " + (entry.size / 1024) + " KB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = {
                            preview = entry.name to (FlipperFileStore.read(context, entry.name) ?: "")
                        }) { Text(stringResource(R.string.flipper_view)) }
                        IconButton(onClick = {
                            FlipperFileStore.delete(context, entry.name)
                            files = FlipperFileStore.list(context)
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = HubGold)
                        }
                    }
                }
            }
        }
    }

    preview?.let { (name, text) ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text(name) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .size(width = 320.dp, height = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(text.take(6000), fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { preview = null }) { Text(stringResource(R.string.flipper_close)) }
            },
        )
    }

    qr?.let { (remote, payload) ->
        val bitmap = remember(payload) { QrGenerator.generateQrCode(payload, 720) }
        AlertDialog(
            onDismissRequest = { qr = null },
            title = { Text(remote.fileName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (bitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(androidx.compose.ui.graphics.Color.White),
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.flipper_qr_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { qr = null }) { Text(stringResource(R.string.flipper_close)) }
            },
        )
    }
}
