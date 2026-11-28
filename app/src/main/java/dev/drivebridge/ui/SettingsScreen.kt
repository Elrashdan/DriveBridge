package dev.drivebridge.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import dev.drivebridge.R
import dev.drivebridge.settings.AppSettings
import dev.drivebridge.settings.SettingsRepository
import kotlinx.coroutines.launch

@Composable
internal fun SettingsScreen(settings: AppSettings, repository: SettingsRepository) {
    val scope = rememberCoroutineScope()
    var host by remember(settings.aaHost) { mutableStateOf(settings.aaHost) }
    var port by remember(settings.aaPort) { mutableStateOf(settings.aaPort.toString()) }
    var customWidth by remember(settings.customWidth) { mutableStateOf(settings.customWidth.toString()) }
    var customHeight by remember(settings.customHeight) { mutableStateOf(settings.customHeight.toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsCard(stringResource(R.string.video)) {
                Text(stringResource(R.string.resolution), style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    listOf("800x480", "1280x720", "Custom"),
                    selected = if (settings.resolution == "CUSTOM") "Custom" else settings.resolution,
                    onSelect = { value ->
                        scope.launch { repository.update { it.copy(resolution = if (value == "Custom") "CUSTOM" else value) } }
                    }
                )
                if (settings.resolution == "CUSTOM") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(customWidth, { customWidth = it.filter(Char::isDigit) }, label = { Text("Width") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(customHeight, { customHeight = it.filter(Char::isDigit) }, label = { Text("Height") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Button(onClick = {
                        scope.launch {
                            repository.update {
                                it.copy(customWidth = customWidth.toIntOrNull()?.coerceIn(320, 3840) ?: it.customWidth,
                                    customHeight = customHeight.toIntOrNull()?.coerceIn(240, 2160) ?: it.customHeight)
                            }
                        }
                    }) { Text(stringResource(R.string.save)) }
                }
                Text("${stringResource(R.string.fps)}: ${settings.fps}")
                Slider(value = settings.fps.toFloat(), onValueChange = { v -> scope.launch { repository.update { it.copy(fps = v.toInt()) } } }, valueRange = 15f..60f, steps = 2)
                Text(stringResource(R.string.orientation))
                ChoiceChips(listOf("landscape", "portrait"), settings.orientation) { value -> scope.launch { repository.update { it.copy(orientation = value) } } }
                Text(stringResource(R.string.fill_mode))
                ChoiceChips(listOf("fit", "fill"), settings.fillMode) { value -> scope.launch { repository.update { it.copy(fillMode = value) } } }
            }
        }
        item {
            SettingsCard(stringResource(R.string.audio)) {
                ChoiceChips(listOf("phone", "bluetooth"), settings.audioRoute) { value -> scope.launch { repository.update { it.copy(audioRoute = value) } } }
                Text(
                    if (settings.audioRoute == "bluetooth") stringResource(R.string.bluetooth) else stringResource(R.string.phone_speaker),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            SettingsCard(stringResource(R.string.advanced)) {
                OutlinedTextField(host, { host = it }, label = { Text(stringResource(R.string.aa_host)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, label = { Text(stringResource(R.string.aa_port)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text(stringResource(R.string.tls_role))
                ChoiceChips(listOf("auto", "client", "server"), settings.tlsRole) { value -> scope.launch { repository.update { it.copy(tlsRole = value) } } }
                Button(onClick = {
                    scope.launch {
                        repository.update { it.copy(aaHost = host.trim().ifBlank { "127.0.0.1" }, aaPort = port.toIntOrNull()?.coerceIn(1, 65535) ?: 5288) }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
                Text(stringResource(R.string.certificates), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.cert_missing), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            SettingsCard(stringResource(R.string.language)) {
                val context = LocalContext.current
                ChoiceChips(listOf("system", "ar", "en"), settings.language) { value ->
                    scope.launch { repository.update { it.copy(language = value) } }
                    AppCompatDelegate.setApplicationLocales(
                        if (value == "system") LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(value)
                    )
                }
            }
        }
        item {
            SettingsCard(stringResource(R.string.diagnostics)) {
                Text(stringResource(R.string.protocol_sniffer))
                Text(stringResource(R.string.warning_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        })
    }
}

@Composable
private fun ChoiceChips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = selected.equals(option, ignoreCase = true),
                onClick = { onSelect(option) },
                label = {
                    Text(when (option) {
                        "phone" -> stringResource(R.string.phone_speaker)
                        "bluetooth" -> stringResource(R.string.bluetooth)
                        "auto" -> stringResource(R.string.auto)
                        "client" -> stringResource(R.string.client)
                        "server" -> stringResource(R.string.server)
                        "fit" -> stringResource(R.string.fit)
                        "fill" -> stringResource(R.string.fill)
                        "landscape" -> stringResource(R.string.landscape)
                        "portrait" -> stringResource(R.string.portrait)
                        "system" -> "System"
                        "ar" -> stringResource(R.string.arabic)
                        "en" -> stringResource(R.string.english)
                        else -> option
                    })
                }
            )
        }
    }
}
