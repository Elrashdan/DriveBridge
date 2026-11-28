package dev.drivebridge.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.drivebridge.R
import dev.drivebridge.care.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class CareTab { MAINTENANCE, FUEL, EXPENSES, WORKSHOPS, SOS, PROFILE }

@Composable
internal fun CareScreen(data: CareData, repository: CareRepository) {
    var tab by remember { mutableStateOf(CareTab.MAINTENANCE) }
    var showAdd by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.care), style = MaterialTheme.typography.headlineSmall)
            Text("${stringResource(R.string.fuel_efficiency)}: ${data.averageKmPerLiter?.let { String.format(Locale.US, "%.2f", it) } ?: "—"} ${stringResource(R.string.km_per_l)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CareTabChip(CareTab.MAINTENANCE, tab, stringResource(R.string.maintenance)) { tab = it }
                    CareTabChip(CareTab.FUEL, tab, stringResource(R.string.fuel)) { tab = it }
                    CareTabChip(CareTab.EXPENSES, tab, stringResource(R.string.expenses)) { tab = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CareTabChip(CareTab.WORKSHOPS, tab, stringResource(R.string.workshops)) { tab = it }
                    CareTabChip(CareTab.SOS, tab, stringResource(R.string.emergency)) { tab = it }
                    CareTabChip(CareTab.PROFILE, tab, stringResource(R.string.car_profile)) { tab = it }
                }
            }
        }
        when (tab) {
            CareTab.MAINTENANCE -> {
                item { SectionHeader(stringResource(R.string.maintenance), stringResource(R.string.add_record)) { showAdd = true } }
                if (data.maintenance.isEmpty()) item { EmptyRecord() }
                items(data.maintenance.sortedByDescending { it.date }, key = { it.id }) { record ->
                    RecordCard(
                        title = record.type,
                        subtitle = "${record.date} • ${record.km} km${record.workshop.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()}",
                        trailing = record.cost.toMoney(),
                        onDelete = { scope.launch { repository.delete(record.id) } }
                    )
                }
            }
            CareTab.FUEL -> {
                item { SectionHeader(stringResource(R.string.fuel), stringResource(R.string.add_record)) { showAdd = true } }
                if (data.fuel.isEmpty()) item { EmptyRecord() }
                items(data.fuel.sortedByDescending { it.date }, key = { it.id }) { record ->
                    RecordCard("${record.liters} L", "${record.date} • ${record.km} km", record.cost.toMoney()) {
                        scope.launch { repository.delete(record.id) }
                    }
                }
            }
            CareTab.EXPENSES -> {
                item { SectionHeader(stringResource(R.string.expenses), stringResource(R.string.add_record)) { showAdd = true } }
                if (data.expenses.isEmpty()) item { EmptyRecord() }
                items(data.expenses.sortedByDescending { it.date }, key = { it.id }) { record ->
                    RecordCard(record.category, "${record.date}${record.notes.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()}", record.amount.toMoney()) {
                        scope.launch { repository.delete(record.id) }
                    }
                }
            }
            CareTab.WORKSHOPS -> {
                item { SectionHeader(stringResource(R.string.workshops), stringResource(R.string.add_workshop)) { showAdd = true } }
                if (data.workshops.isEmpty()) item { Text(stringResource(R.string.no_workshops), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(data.workshops, key = { it.id }) { workshop ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(workshop.name, style = MaterialTheme.typography.titleSmall)
                                Text("${workshop.phone} • ${workshop.address}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            if (workshop.phone.isNotBlank()) TextButton(onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${workshop.phone}"))) }
                            }) { Text(stringResource(R.string.call)) }
                            TextButton(onClick = { scope.launch { repository.delete(workshop.id) } }) { Text(stringResource(R.string.delete)) }
                        }
                    }
                }
            }
            CareTab.SOS -> {
                item { SectionHeader(stringResource(R.string.emergency), stringResource(R.string.add_record)) { showAdd = true } }
                if (data.emergencyContacts.isEmpty()) item { EmptyRecord() }
                items(data.emergencyContacts, key = { it.id }) { contact ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(contact.name, style = MaterialTheme.typography.titleSmall)
                                Text(contact.phone, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))) }
                            }) { Text(stringResource(R.string.call)) }
                            TextButton(onClick = { scope.launch { repository.delete(contact.id) } }) { Text(stringResource(R.string.delete)) }
                        }
                    }
                }
            }
            CareTab.PROFILE -> {
                item { ProfileEditor(data, repository) }
            }
        }
    }
    if (showAdd) {
        AddCareDialog(tab = tab, onDismiss = { showAdd = false }, onSave = { values ->
            scope.launch {
                val id = UUID.randomUUID().toString()
                when (tab) {
                    CareTab.MAINTENANCE -> repository.addMaintenance(MaintenanceRecord(id, values.date, values.km.toIntOrNull() ?: 0, values.name, values.cost.toDoubleOrNull() ?: 0.0, values.phone, values.notes))
                    CareTab.FUEL -> repository.addFuel(FuelRecord(id, values.date, values.km.toIntOrNull() ?: 0, values.liters.toDoubleOrNull() ?: 0.0, values.cost.toDoubleOrNull() ?: 0.0))
                    CareTab.EXPENSES -> repository.addExpense(ExpenseRecord(id, values.date, values.name, values.cost.toDoubleOrNull() ?: 0.0, values.notes))
                    CareTab.WORKSHOPS -> repository.addWorkshop(Workshop(id, values.name, values.phone, values.address))
                    CareTab.SOS -> repository.addEmergency(EmergencyContact(id, values.name, values.phone))
                    CareTab.PROFILE -> Unit
                }
                showAdd = false
            }
        })
    }
}

private data class CareFormValues(
    val name: String = "",
    val date: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val km: String = "",
    val cost: String = "",
    val liters: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = ""
)

@Composable
private fun AddCareDialog(tab: CareTab, onDismiss: () -> Unit, onSave: (CareFormValues) -> Unit) {
    var values by remember { mutableStateOf(CareFormValues()) }
    val title = when (tab) {
        CareTab.MAINTENANCE -> stringResource(R.string.maintenance)
        CareTab.FUEL -> stringResource(R.string.fuel)
        CareTab.EXPENSES -> stringResource(R.string.expenses)
        CareTab.WORKSHOPS -> stringResource(R.string.add_workshop)
        CareTab.SOS -> stringResource(R.string.emergency)
        CareTab.PROFILE -> stringResource(R.string.car_profile)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (tab) {
                    CareTab.MAINTENANCE -> {
                        FormField(values.name, { values = values.copy(name = it) }, stringResource(R.string.type))
                        FormField(values.date, { values = values.copy(date = it) }, stringResource(R.string.date))
                        FormField(values.km, { values = values.copy(km = it.filter(Char::isDigit)) }, stringResource(R.string.km))
                        FormField(values.cost, { values = values.copy(cost = it) }, stringResource(R.string.cost))
                        FormField(values.phone, { values = values.copy(phone = it) }, stringResource(R.string.workshops))
                        FormField(values.notes, { values = values.copy(notes = it) }, stringResource(R.string.notes))
                    }
                    CareTab.FUEL -> {
                        FormField(values.date, { values = values.copy(date = it) }, stringResource(R.string.date))
                        FormField(values.km, { values = values.copy(km = it.filter(Char::isDigit)) }, stringResource(R.string.km))
                        FormField(values.liters, { values = values.copy(liters = it) }, stringResource(R.string.liters))
                        FormField(values.cost, { values = values.copy(cost = it) }, stringResource(R.string.cost))
                    }
                    CareTab.EXPENSES -> {
                        FormField(values.name, { values = values.copy(name = it) }, stringResource(R.string.type))
                        FormField(values.date, { values = values.copy(date = it) }, stringResource(R.string.date))
                        FormField(values.cost, { values = values.copy(cost = it) }, stringResource(R.string.cost))
                        FormField(values.notes, { values = values.copy(notes = it) }, stringResource(R.string.notes))
                    }
                    CareTab.WORKSHOPS -> {
                        FormField(values.name, { values = values.copy(name = it) }, stringResource(R.string.type))
                        FormField(values.phone, { values = values.copy(phone = it) }, stringResource(R.string.phone))
                        FormField(values.address, { values = values.copy(address = it) }, stringResource(R.string.address))
                    }
                    CareTab.SOS -> {
                        FormField(values.name, { values = values.copy(name = it) }, stringResource(R.string.type))
                        FormField(values.phone, { values = values.copy(phone = it) }, stringResource(R.string.phone))
                    }
                    CareTab.PROFILE -> Unit
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(values) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun FormField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(value, onValueChange, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
}

@Composable
private fun ProfileEditor(data: CareData, repository: CareRepository) {
    var name by remember(data.carName) { mutableStateOf(data.carName) }
    var plate by remember(data.plateNumber) { mutableStateOf(data.plateNumber) }
    var inspection by remember(data.inspectionDueDate) { mutableStateOf(data.inspectionDueDate) }
    val scope = rememberCoroutineScope()
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.car_profile), style = MaterialTheme.typography.titleMedium)
            FormField(name, { name = it }, stringResource(R.string.car_name))
            FormField(plate, { plate = it }, stringResource(R.string.plate))
            FormField(inspection, { inspection = it }, stringResource(R.string.inspection_due))
            Button(onClick = { scope.launch { repository.updateProfile(name, plate, inspection) } }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.save))
            }
        }
    }
}

@Composable
private fun CareTabChip(tabValue: CareTab, current: CareTab, label: String, onClick: (CareTab) -> Unit) {
    FilterChip(selected = current == tabValue, onClick = { onClick(tabValue) }, label = { Text(label) })
}

@Composable
private fun SectionHeader(title: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onClick) { Text("+ $action") }
    }
}

@Composable
private fun EmptyRecord() {
    Text(stringResource(R.string.no_records), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp))
}

@Composable
private fun RecordCard(title: String, subtitle: String, trailing: String, onDelete: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (trailing.isNotBlank()) Text(trailing, color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
        }
    }
}

private fun Double.toMoney(): String = String.format(Locale.US, "%.2f", this)
