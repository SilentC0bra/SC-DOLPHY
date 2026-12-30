package com.droid.dolphy.ir

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.droid.dolphy.IrRepository
import com.droid.dolphy.R
import com.droid.dolphy.bottomBarContentPadding
import com.droid.dolphy.UserIrRemoteStore
import com.droid.dolphy.hub.HubGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IrDatabaseScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    UserIrRemoteStore.ensureLoaded(context)

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<IrDbUpdater.Entry>()) }
    var updating by remember { mutableStateOf(false) }
    var progressText by remember { mutableStateOf("") }
    var count by remember { mutableStateOf(IrDbUpdater.installedCount(context)) }
    var lastUpdated by remember { mutableStateOf(IrDbUpdater.lastUpdated(context)) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refreshResults(text: String) {
        results = IrDbUpdater.search(context, text)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.irdb_title)) },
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.irdb_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        scope.launch {
                            updating = true
                            message = null
                            IrDbUpdater.update(context) { done, total, stage ->
                                progressText = when (stage) {
                                    "download" -> "$done / $total KB"
                                    "extract" -> "$done " + context.getString(R.string.irdb_extracted)
                                    else -> ""
                                }
                            }
                                .onSuccess {
                                    count = IrDbUpdater.installedCount(context)
                                    lastUpdated = IrDbUpdater.lastUpdated(context)
                                    message = context.getString(R.string.irdb_updated) + " $it"
                                    refreshResults(query)
                                }
                                .onFailure { error ->
                                    message = error.message ?: context.getString(R.string.irdb_failed)
                                }
                            updating = false
                        }
                    },
                    enabled = !updating,
                ) {
                    if (updating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.irdb_update))
                    }
                }
                if (updating) {
                    Text(progressText, style = MaterialTheme.typography.bodySmall, color = HubGold)
                }
                if (count > 0 && !updating) {
                    OutlinedButton(onClick = {
                        IrDbUpdater.clear(context)
                        count = 0
                        lastUpdated = 0
                        results = emptyList()
                    }) { Text(stringResource(R.string.irdb_clear)) }
                }
            }
            Text(
                text = count.toString() + " " + stringResource(R.string.irdb_models) +
                    if (lastUpdated > 0) {
                        "  ·  " + SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(lastUpdated))
                    } else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = HubGold)
            }
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    refreshResults(it)
                },
                label = { Text(stringResource(R.string.irdb_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (count == 0) {
                Text(
                    stringResource(R.string.irdb_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = bottomBarContentPadding()),
            ) {
                items(results) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                entry.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                entry.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(onClick = {
                            scope.launch {
                                val commands = withContext(Dispatchers.IO) {
                                    IrRepository.parseIrFile(entry.file)
                                }
                                if (commands.isEmpty()) {
                                    message = context.getString(R.string.irdb_import_failed)
                                } else {
                                    UserIrRemoteStore.addRemote(
                                        context = context,
                                        fileName = entry.brand + "_" + entry.model + ".ir",
                                        commands = commands,
                                    )
                                    message = context.getString(R.string.irdb_imported) + " ${commands.size}"
                                }
                            }
                        }) { Text(stringResource(R.string.irdb_import)) }
                    }
                }
            }
        }
    }
}
