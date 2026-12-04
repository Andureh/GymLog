@file:OptIn(ExperimentalMaterial3Api::class)

package com.gymlog.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.gymlog.app.app
import com.gymlog.app.data.Measurement
import com.gymlog.app.data.MeasurementType
import com.gymlog.app.domain.allMeasurementKeys
import com.gymlog.app.domain.fmtMeasurement
import com.gymlog.app.domain.fromDisplayMeasurement
import com.gymlog.app.domain.isPercentMeasurement
import com.gymlog.app.domain.measurementLabel
import com.gymlog.app.domain.measurementUnit
import com.gymlog.app.domain.toDisplayMeasurement
import com.gymlog.app.i18n.LocalStrings
import com.gymlog.app.ui.components.Card
import com.gymlog.app.ui.components.ChartPoint
import com.gymlog.app.ui.components.ConfirmDialog
import com.gymlog.app.ui.components.EmptyState
import com.gymlog.app.ui.components.HealthReferenceCard
import com.gymlog.app.ui.components.LineChart
import com.gymlog.app.ui.components.SectionTitle
import com.gymlog.app.util.fmtDate
import com.gymlog.app.util.fmtDateShort
import com.gymlog.app.util.fmtNum
import com.gymlog.app.util.parseDecimal
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.abs

/** Lista de medidas (incluídas + personalizadas) com o último valor e a evolução. */
@Composable
fun MeasurementsScreen(nav: NavController) {
    val app = LocalContext.current.app
    val s = LocalStrings.current
    val settings by app.settings.flow.collectAsStateWithLifecycle()
    val inches = settings.useLbs
    val all by remember { app.repo.measurements() }.collectAsStateWithLifecycle(emptyList())
    val customs by remember { app.repo.measurementTypes() }.collectAsStateWithLifecycle(emptyList())
    var logging by remember { mutableStateOf(false) }
    var newType by remember { mutableStateOf(false) }
    val byType = remember(all) { all.groupBy { it.type } }
    // Medidas já registadas primeiro, pela data do último registo
    val keys = remember(byType, customs) {
        allMeasurementKeys(customs).sortedByDescending { byType[it]?.maxOf { m -> m.date } ?: Long.MIN_VALUE }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.measurements) },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
                actions = { IconButton(onClick = { newType = true }) { Icon(Icons.Default.Add, s.newMeasurement) } },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { logging = true },
                icon = { Icon(Icons.Default.Straighten, null) }, text = { Text(s.logMeasurements) },
            )
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
            item { HealthReferenceCard() }
            if (all.isEmpty()) item { EmptyState(Icons.Default.Straighten, s.measurements, s.measurementsEmpty) }
            items(keys, key = { it }) { type ->
                val entries = byType[type].orEmpty()
                val percent = isPercentMeasurement(type, customs)
                val last = entries.maxByOrNull { it.date }
                ListItem(
                    headlineContent = { Text(measurementLabel(type, customs, s)) },
                    supportingContent = {
                        Column {
                            Text(
                                last?.let { "${fmtMeasurement(it.value, percent, inches)} · ${fmtDate(it.date)}" } ?: s.noEntriesTitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            changeLineText(entries, percent, inches)?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.clickable { nav.navigate("measurement/" + Uri.encode(type)) },
                )
            }
        }
    }

    if (logging) LogMeasurementsDialog(keys = keys, customs = customs, latest = byType, onDismiss = { logging = false })
    if (newType) NewMeasurementDialog(onDismiss = { newType = false })
}

/** Gráfico e registos de uma medida. */
@Composable
fun MeasurementDetailScreen(nav: NavController, type: String) {
    val app = LocalContext.current.app
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val settings by app.settings.flow.collectAsStateWithLifecycle()
    val inches = settings.useLbs
    val all by remember { app.repo.measurements() }.collectAsStateWithLifecycle(emptyList())
    val customs by remember { app.repo.measurementTypes() }.collectAsStateWithLifecycle(emptyList())
    var range by rememberSaveable { mutableStateOf(Range.ALL) }
    var logging by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val entries = remember(all, type) { all.filter { it.type == type }.sortedByDescending { it.date } }
    val percent = isPercentMeasurement(type, customs)
    val custom = customs.find { "custom:${it.id}" == type }
    val unit = measurementUnit(percent, inches)
    val points = remember(entries, range, inches) {
        val cutoff = range.days?.let { System.currentTimeMillis() - it * 86_400_000L } ?: Long.MIN_VALUE
        entries.filter { it.date >= cutoff }.sortedBy { it.date }.map { ChartPoint(it.date, toDisplayMeasurement(it.value, percent, inches)) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(measurementLabel(type, customs, s)) },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
                actions = {
                    if (custom != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, s.delete) }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { logging = true }, icon = { Icon(Icons.Default.Add, null) }, text = { Text(s.logAction) })
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
            if (entries.isEmpty()) {
                item { EmptyState(Icons.Default.Straighten, measurementLabel(type, customs, s), s.measurementsEmpty) }
                return@LazyColumn
            }
            item {
                Card {
                    Column {
                        LineChart(points, yFormat = { "${fmtNum(it, 1)} $unit" }, xFormat = ::fmtDateShort)
                        Spacer(Modifier.height(8.dp))
                        RangeSelector(range) { range = it }
                    }
                }
            }
            changeLineText(entries, percent, inches)?.let { line ->
                item {
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
            }
            item { SectionTitle(s.entries) }
            items(entries, key = { it.id }) { m ->
                ListItem(
                    headlineContent = { Text(fmtMeasurement(m.value, percent, inches), fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(fmtDate(m.date)) },
                    trailingContent = {
                        IconButton(onClick = { scope.launch { app.repo.deleteMeasurement(m.id) } }) {
                            Icon(Icons.Default.Delete, s.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                )
            }
        }
    }

    if (logging) {
        LogMeasurementsDialog(
            keys = listOf(type), customs = customs, latest = mapOf(type to entries), onDismiss = { logging = false },
        )
    }
    if (confirmDelete && custom != null) {
        ConfirmDialog(
            title = s.deleteMeasurementTitle, text = s.deleteMeasurementText(custom.name),
            confirmText = s.delete, destructive = true,
            onConfirm = { scope.launch { app.repo.deleteMeasurementType(custom.id); nav.popBackStack() } },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Diferença entre o primeiro e o último registo, ex.: "−2,5 cm desde 1 out 2026". */
private fun changeLineText(entries: List<Measurement>, percent: Boolean, inches: Boolean): String? {
    if (entries.size < 2) return null
    val s = com.gymlog.app.i18n.I18n.current
    val first = entries.minBy { it.date }
    val last = entries.maxBy { it.date }
    val diff = last.value - first.value
    return s.sinceFirst((if (diff >= 0) "+" else "−") + fmtMeasurement(abs(diff), percent, inches), fmtDate(first.date))
}

/**
 * Registo de medições de um dia: um campo por medida (preenches só as que mediste).
 * O último valor de cada uma aparece como sugestão.
 */
@Composable
private fun LogMeasurementsDialog(
    keys: List<String>,
    customs: List<MeasurementType>,
    latest: Map<String, List<Measurement>>,
    onDismiss: () -> Unit,
) {
    val app = LocalContext.current.app
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val inches = app.settings.current.useLbs
    val values = remember { mutableStateMapOf<String, String>() }
    val today = remember { LocalDate.now() }
    var day by remember { mutableStateOf(today) }
    var pickDate by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(s.logMeasurements) },
                        navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, s.close) } },
                        actions = {
                            TextButton(
                                enabled = values.values.any { (parseDecimal(it) ?: 0.0) > 0 },
                                onClick = {
                                    // Hoje → agora; outro dia → meio-dia desse dia
                                    val date = if (day == today) System.currentTimeMillis()
                                    else day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                    val map = values.mapNotNull { (k, v) ->
                                        parseDecimal(v)?.takeIf { it > 0 }?.let { k to fromDisplayMeasurement(it, isPercentMeasurement(k, customs), inches) }
                                    }.toMap()
                                    scope.launch { app.repo.addMeasurements(date, map) }
                                    onDismiss()
                                },
                            ) { Text(s.save) }
                        },
                    )
                },
            ) { pad ->
                LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedButton(onClick = { pickDate = true }) {
                            Icon(Icons.Default.CalendarMonth, null)
                            Spacer(Modifier.width(8.dp))
                            Text("${s.date}: " + fmtDate(day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()))
                        }
                        if (keys.size > 1) {
                            Text(s.measurementsHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                    items(keys, key = { it }) { k ->
                        val percent = isPercentMeasurement(k, customs)
                        val last = latest[k]?.maxByOrNull { it.date }
                        OutlinedTextField(
                            value = values[k] ?: "",
                            onValueChange = { values[k] = it },
                            label = { Text("${measurementLabel(k, customs, s)} (${measurementUnit(percent, inches)})") },
                            placeholder = last?.let { { Text(fmtNum(toDisplayMeasurement(it.value, percent, inches), 1)) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (pickDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val chosen = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        if (!chosen.isAfter(today)) day = chosen
                    }
                    pickDate = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text(s.cancel) } },
        ) { DatePicker(state) }
    }
}

/** Criar uma medida personalizada (comprimento ou percentagem). */
@Composable
private fun NewMeasurementDialog(onDismiss: () -> Unit) {
    val app = LocalContext.current.app
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var percent by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.newMeasurement) },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, label = { Text(s.measurementName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(!percent, { percent = false }, label = { Text(s.lengthUnit) })
                    FilterChip(percent, { percent = true }, label = { Text(s.percentUnit) })
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                scope.launch { app.repo.addMeasurementType(name.trim(), percent) }
                onDismiss()
            }) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}
