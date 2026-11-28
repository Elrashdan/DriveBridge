package dev.drivebridge.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import dev.drivebridge.R
import dev.drivebridge.aa.AaIdentity
import dev.drivebridge.aa.AaServiceDiscovery
import dev.drivebridge.aa.AndroidAutoServer
import dev.drivebridge.app.LocalDiagnostics
import dev.drivebridge.care.CareData
import dev.drivebridge.care.CareRepository
import dev.drivebridge.connection.ConnectionPhase
import dev.drivebridge.connection.ConnectionSnapshot
import dev.drivebridge.connection.ConnectionStateHolder
import dev.drivebridge.settings.AppSettings
import dev.drivebridge.settings.SettingsRepository
import dev.drivebridge.link.UsbAccessoryPermission
import dev.drivebridge.wireless.NearbyCarScanner
import dev.drivebridge.wireless.RememberedCar
import dev.drivebridge.wireless.RememberedCarStore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class AppScreen { HOME, DASHBOARD, CARE, NEARBY, SETTINGS, SETUP, HELP, ABOUT }

@Composable
fun DriveBridgeRoot(
    onRequestPermissions: () -> Unit,
    onOpenAndroidAuto: () -> Unit,
    onShareLogs: () -> Unit
) {
    val context = LocalContext.current
    val logger = LocalDiagnostics.current
    val settingsRepository = remember { SettingsRepository(context) }
    val careRepository = remember { CareRepository(context) }
    val settings by settingsRepository.settings.collectAsState(initial = AppSettings())
    val careData by careRepository.data.collectAsState(initial = CareData())
    val connection = remember { ConnectionStateHolder() }
    val snapshot by connection.state.collectAsState()
    val scope = rememberCoroutineScope()
    val aaServer = remember { AndroidAutoServer(AaIdentity(context), AaServiceDiscovery()) }
    var screen by rememberSaveable { mutableStateOf(AppScreen.SETUP.name) }
    val currentScreen = runCatching { AppScreen.valueOf(screen) }.getOrDefault(AppScreen.HOME)

    val connectAction: () -> Unit = {
        scope.launch {
            connection.update(ConnectionPhase.CONNECTING)
            try {
                aaServer.start(settings.aaHost, settings.aaPort)
                connection.update(ConnectionPhase.CONNECTED, "Android Auto session established")
            } catch (error: Throwable) {
                logger.error("Connection", error)
                connection.update(ConnectionPhase.FAILED, error.message ?: "Connection failed")
            }
        }
    }
    val disconnectAction: () -> Unit = {
        scope.launch {
            runCatching { aaServer.stop() }
            connection.reset()
        }
    }

    DriveBridgeTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (currentScreen !in setOf(AppScreen.SETUP, AppScreen.HELP, AppScreen.ABOUT)) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        val items = listOf(
                            Triple(AppScreen.HOME, R.string.home, Icons.Filled.Home),
                            Triple(AppScreen.DASHBOARD, R.string.dashboard, Icons.Filled.Dashboard),
                            Triple(AppScreen.CARE, R.string.care, Icons.Filled.Build),
                            Triple(AppScreen.NEARBY, R.string.nearby, Icons.Filled.LocationSearching),
                            Triple(AppScreen.SETTINGS, R.string.settings, Icons.Filled.Settings)
                        )
                        items.forEach { item ->
                            NavigationBarItem(
                                selected = currentScreen == item.first,
                                onClick = { screen = item.first.name },
                                icon = { Icon(item.third, contentDescription = null) },
                                label = { Text(stringResource(item.second), maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (currentScreen !in setOf(AppScreen.SETUP)) {
                    Header(
                        onHelp = { screen = AppScreen.HELP.name },
                        onAbout = { screen = AppScreen.ABOUT.name }
                    )
                }
                when (currentScreen) {
                    AppScreen.SETUP -> SetupScreen(
                        onRequestPermissions = onRequestPermissions,
                        onOpenAndroidAuto = onOpenAndroidAuto,
                        onFinish = { screen = AppScreen.HOME.name }
                    )
                    AppScreen.HOME -> HomeScreen(
                        snapshot = snapshot,
                        onConnect = connectAction,
                        onDisconnect = disconnectAction,
                        onOpenAndroidAuto = onOpenAndroidAuto,
                        onSetup = { screen = AppScreen.SETUP.name },
                        onDashboard = { screen = AppScreen.DASHBOARD.name },
                        onCare = { screen = AppScreen.CARE.name },
                        onShareLogs = onShareLogs
                    )
                    AppScreen.DASHBOARD -> DashboardScreen(careData)
                    AppScreen.CARE -> CareScreen(careData, careRepository)
                    AppScreen.NEARBY -> NearbyScreen(context)
                    AppScreen.SETTINGS -> SettingsScreen(settings, settingsRepository)
                    AppScreen.HELP -> HelpScreen()
                    AppScreen.ABOUT -> AboutScreen()
                }
            }
        }
    }
}

@Composable
private fun Header(onHelp: () -> Unit, onAbout: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.tagline), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onHelp) { Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.help)) }
        IconButton(onClick = onAbout) { Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.about)) }
    }
}

@Composable
private fun HomeScreen(
    snapshot: ConnectionSnapshot,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenAndroidAuto: () -> Unit,
    onSetup: () -> Unit,
    onDashboard: () -> Unit,
    onCare: () -> Unit,
    onShareLogs: () -> Unit
) {
    val phaseText = when (snapshot.phase) {
        ConnectionPhase.IDLE -> stringResource(R.string.idle)
        ConnectionPhase.SEARCHING -> stringResource(R.string.searching)
        ConnectionPhase.FOUND_NEARBY -> stringResource(R.string.found_nearby)
        ConnectionPhase.CONNECTING -> stringResource(R.string.connecting)
        ConnectionPhase.NEEDS_TAP -> stringResource(R.string.needs_tap)
        ConnectionPhase.CONNECTED -> stringResource(R.string.connected)
        ConnectionPhase.FAILED -> stringResource(R.string.failed)
        ConnectionPhase.NOT_FOUND -> stringResource(R.string.not_found)
        ConnectionPhase.WIFI_OFF -> stringResource(R.string.wifi_off)
    }
    val statusColor = when (snapshot.phase) {
        ConnectionPhase.CONNECTED -> MaterialTheme.colorScheme.primary
        ConnectionPhase.CONNECTING, ConnectionPhase.SEARCHING -> MaterialTheme.colorScheme.secondary
        ConnectionPhase.FAILED, ConnectionPhase.WIFI_OFF -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(26.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusOrb(statusColor, snapshot.phase == ConnectionPhase.CONNECTING || snapshot.phase == ConnectionPhase.SEARCHING)
                    Spacer(Modifier.height(10.dp))
                    Text(phaseText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        snapshot.message ?: stringResource(R.string.connection_status),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(16.dp))
                    when (snapshot.phase) {
                        ConnectionPhase.CONNECTED -> OutlinedButton(onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.disconnect))
                        }
                        else -> Button(onClick = onConnect, modifier = Modifier.fillMaxWidth(), enabled = snapshot.phase != ConnectionPhase.CONNECTING) {
                            Text(stringResource(R.string.try_again))
                        }
                    }
                    OutlinedButton(onClick = onOpenAndroidAuto, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.open_android_auto))
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.warning_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.connection_limit), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            Text(stringResource(R.string.connect_usb), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.usb_instruction), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction(Modifier.weight(1f), stringResource(R.string.setup), Icons.Filled.Settings, onSetup)
                QuickAction(Modifier.weight(1f), stringResource(R.string.dashboard), Icons.Filled.Dashboard, onDashboard)
                QuickAction(Modifier.weight(1f), stringResource(R.string.care), Icons.Filled.Build, onCare)
            }
        }
        item {
            OutlinedButton(onClick = onShareLogs, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.send_logs)) }
        }
    }
}

@Composable
private fun StatusOrb(color: Color, active: Boolean) {
    Canvas(Modifier.size(118.dp)) {
        val c = center
        val radius = size.minDimension / 2f
        drawCircle(color.copy(alpha = .08f), radius = radius)
        drawCircle(color.copy(alpha = .22f), radius = radius * .78f, style = Stroke(width = 3.dp.toPx()))
        drawArc(color, -90f, if (active) 280f else 270f, false, style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round), topLeft = androidx.compose.ui.geometry.Offset(c.x - radius * .72f, c.y - radius * .72f), size = androidx.compose.ui.geometry.Size(radius * 1.44f, radius * 1.44f))
        drawCircle(color, radius = radius * .37f)
    }
}

@Composable
private fun QuickAction(modifier: Modifier, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SetupScreen(onRequestPermissions: () -> Unit, onOpenAndroidAuto: () -> Unit, onFinish: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var usbMessage by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { (step + 1) / 3f }, modifier = Modifier.fillMaxWidth())
        val title = when (step) {
            0 -> stringResource(R.string.step_permissions)
            1 -> stringResource(R.string.step_android_auto)
            else -> stringResource(R.string.step_car)
        }
        Text("${step + 1}/3  •  $title", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillWidthOrExpand()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (step) {
                    0 -> {
                        Text(stringResource(R.string.permissions_explain))
                        Button(onClick = onRequestPermissions, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.grant_permissions)) }
                    }
                    1 -> {
                        Text(stringResource(R.string.start_head_unit))
                        Button(onClick = onOpenAndroidAuto, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.open_aa_settings)) }
                    }
                    else -> {
                        Text(stringResource(R.string.usb_instruction))
                        OutlinedButton(onClick = {
                            usbMessage = UsbAccessoryPermission.request(context)
                        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.request_usb_permission)) }
                        if (usbMessage.isNotBlank()) Text(usbMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (step > 0) OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.back)) }
            Button(onClick = { if (step < 2) step++ else onFinish() }, modifier = Modifier.weight(1f)) {
                Text(if (step == 2) stringResource(R.string.finish) else stringResource(R.string.next))
            }
        }
    }
}

@Composable
private fun DashboardScreen(data: CareData) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.speed), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SpeedGauge()
                    Text(stringResource(R.string.live_data_unavailable), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(Modifier.weight(1f), stringResource(R.string.odometer), "—", stringResource(R.string.km))
                MetricCard(Modifier.weight(1f), stringResource(R.string.fuel_efficiency), data.averageKmPerLiter?.let { String.format(Locale.US, "%.1f", it) } ?: "—", stringResource(R.string.km_per_l))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.vehicle_status), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.live_data_unavailable), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.next_service), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.unknown), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SpeedGauge() {
    Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 13.dp.toPx()
            drawArc(Color(0xFF293747), 135f, 270f, false, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(Color(0xFFB5F247), 135f, 10f, false, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("—", fontSize = 56.sp, fontWeight = FontWeight.Light)
            Text(stringResource(R.string.kmh), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MetricCard(modifier: Modifier, label: String, value: String, unit: String) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(unit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NearbyScreen(context: Context) {
    val logger = LocalDiagnostics.current
    val scanner = remember { NearbyCarScanner(context, logger) }
    val store = remember { RememberedCarStore(context) }
    val savedCars by store.cars.collectAsState(initial = emptyList())
    var scanMessage by remember { mutableStateOf("—") }
    var scanning by remember { mutableStateOf(false) }
    var showAddCar by remember { mutableStateOf(false) }
    var newCarName by remember { mutableStateOf("") }
    var newCarAddress by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        scanning = true
        val result = scanner.scan()
        scanMessage = result.message
        scanning = false
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.nearby), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(scanMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = {
                        scope.launch {
                            scanning = true
                            scanMessage = scanner.scan().message
                            scanning = false
                        }
                    }, enabled = !scanning, modifier = Modifier.fillMaxWidth()) {
                        if (scanning) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text(stringResource(R.string.try_again))
                    }
                    OutlinedButton(onClick = { showAddCar = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.add_car))
                    }
                }
            }
        }
        item { Text(stringResource(R.string.choose_car), style = MaterialTheme.typography.titleMedium) }
        if (savedCars.isEmpty()) item { Text(stringResource(R.string.no_records), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(savedCars, key = { it.id }) { car ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(car.name, fontWeight = FontWeight.SemiBold)
                        Text("${car.transport} • ${car.address}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { scope.launch { store.delete(car.id) } }) { Text(stringResource(R.string.delete)) }
                }
            }
        }
    }
    if (showAddCar) {
        AlertDialog(
            onDismissRequest = { showAddCar = false },
            title = { Text(stringResource(R.string.add_car)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newCarName, { newCarName = it }, label = { Text(stringResource(R.string.car_name)) }, singleLine = true)
                    OutlinedTextField(newCarAddress, { newCarAddress = it }, label = { Text(stringResource(R.string.car_address)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newCarName.isNotBlank()) {
                        scope.launch { store.save(RememberedCar(id = UUID.randomUUID().toString(), name = newCarName.trim(), address = newCarAddress.trim(), transport = "tcp")) }
                        newCarName = ""
                        newCarAddress = ""
                        showAddCar = false
                    }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { showAddCar = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun HelpScreen() {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.faq_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { FaqCard(R.string.faq_no_screen, R.string.faq_no_screen_answer) }
        item { FaqCard(R.string.faq_tap, R.string.faq_tap_answer) }
        item { FaqCard(R.string.faq_usb, R.string.faq_usb_answer) }
        item { FaqCard(R.string.faq_setup, R.string.faq_setup_answer) }
    }
}

@Composable
private fun FaqCard(question: Int, answer: Int) {
    var expanded by remember { mutableStateOf(false) }
    Card(onClick = { expanded = !expanded }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(question), fontWeight = FontWeight.SemiBold)
            if (expanded) Text(stringResource(answer), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AboutScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("0.1.0", color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.about_text))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.warning_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.warning_body))
            }
        }
    }
}

private fun Modifier.fillWidthOrExpand(): Modifier = this.fillMaxWidth()
