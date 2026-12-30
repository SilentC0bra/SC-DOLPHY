package com.droid.dolphy.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.droid.dolphy.R
import com.droid.dolphy.bottomBarContentPadding
import com.droid.dolphy.hub.HubGold
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginGeneratorScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var providerId by remember { mutableStateOf(AiKeyStore.selectedProvider(context)) }
    var model by remember(providerId) { mutableStateOf(AiKeyStore.model(context, providerId)) }
    var apiKey by remember(providerId) { mutableStateOf("") }
    var hasKey by remember(providerId) { mutableStateOf(AiKeyStore.has(context, providerId)) }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<PluginGenerator.GeneratedPlugin?>(null) }
    var installedName by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResourceSafe(R.string.ai_generator_title)) },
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = bottomBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResourceSafe(R.string.ai_generator_local_only),
                style = MaterialTheme.typography.bodySmall,
                color = HubGold,
            )
            Text(
                text = stringResourceSafe(R.string.ai_generator_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResourceSafe(R.string.ai_generator_provider),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProviders.all.forEach { provider ->
                            FilterChip(
                                selected = provider.id == providerId,
                                onClick = {
                                    providerId = provider.id
                                    AiKeyStore.setSelectedProvider(context, provider.id)
                                    model = AiKeyStore.model(context, provider.id)
                                    hasKey = AiKeyStore.has(context, provider.id)
                                    apiKey = ""
                                    result = null
                                    error = null
                                },
                                label = { Text(provider.label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = model,
                        onValueChange = {
                            model = it
                            AiKeyStore.setModel(context, providerId, it)
                        },
                        label = { Text(stringResourceSafe(R.string.ai_generator_model)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = {
                            Text(
                                if (hasKey) stringResourceSafe(R.string.ai_generator_key_saved)
                                else stringResourceSafe(R.string.ai_generator_key)
                            )
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                AiKeyStore.save(context, providerId, apiKey)
                                apiKey = ""
                                hasKey = AiKeyStore.has(context, providerId)
                            },
                            enabled = apiKey.isNotBlank(),
                        ) { Text(stringResourceSafe(R.string.ai_generator_key_save)) }
                        if (hasKey) {
                            OutlinedButton(
                                onClick = {
                                    AiKeyStore.clear(context, providerId)
                                    hasKey = false
                                },
                            ) { Text(stringResourceSafe(R.string.ai_generator_key_clear)) }
                        }
                    }
                    Text(
                        text = stringResourceSafe(R.string.ai_generator_key_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text(stringResourceSafe(R.string.ai_generator_prompt)) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val key = apiKey.ifBlank { AiKeyStore.load(context, providerId).orEmpty() }
                    if (key.isBlank()) {
                        error = "Save an API key for this provider first."
                        return@Button
                    }
                    busy = true
                    error = null
                    installedName = null
                    scope.launch {
                        val outcome = PluginGenerator.generate(context, prompt, providerId, model, key)
                        busy = false
                        outcome
                            .onSuccess { result = it }
                            .onFailure { error = it.message ?: "Generation failed" }
                    }
                },
                enabled = !busy && prompt.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(10.dp))
                }
                Text(stringResourceSafe(R.string.ai_generator_generate))
            }

            error?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            installedName?.let { name ->
                Text(
                    text = stringResourceSafe(R.string.ai_generator_installed) + " " + name,
                    color = Color(0xFF2E7D5B),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            result?.let { plugin ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(plugin.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = plugin.id + "  ·  " + plugin.providerId + "/" + plugin.model,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val report = plugin.report
                        if (report.ok) {
                            Text(
                                text = stringResourceSafe(R.string.ai_generator_review_ok),
                                color = Color(0xFF2E7D5B),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        report.errors.forEach { message ->
                            Text("• $message", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        report.warnings.forEach { message ->
                            Text("• $message", color = HubGold, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = stringResourceSafe(R.string.ai_generator_review_code),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp),
                        ) {
                            Text(
                                text = plugin.code,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val outcome = PluginGenerator.approve(context, plugin)
                                    outcome
                                        .onSuccess {
                                            installedName = it.name
                                            result = null
                                        }
                                        .onFailure { error = it.message ?: "Install failed" }
                                },
                                enabled = report.ok,
                            ) { Text(stringResourceSafe(R.string.ai_generator_approve)) }
                            TextButton(
                                onClick = {
                                    PluginGenerator.discard(plugin)
                                    result = null
                                },
                            ) { Text(stringResourceSafe(R.string.ai_generator_discard)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun stringResourceSafe(id: Int): String = androidx.compose.ui.res.stringResource(id)
