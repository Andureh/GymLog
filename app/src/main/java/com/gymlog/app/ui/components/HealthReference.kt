package com.gymlog.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymlog.app.app
import com.gymlog.app.domain.CM_PER_IN
import com.gymlog.app.domain.bmi
import com.gymlog.app.domain.bmiLevel
import com.gymlog.app.domain.fmtMeasurement
import com.gymlog.app.domain.healthyWeightRange
import com.gymlog.app.domain.maxWaistCm
import com.gymlog.app.domain.waistToHeight
import com.gymlog.app.domain.whtrLevel
import com.gymlog.app.i18n.LocalStrings
import com.gymlog.app.util.fmtNum
import com.gymlog.app.util.fmtWeight
import com.gymlog.app.util.parseDecimal

/** Altura para mostrar: cm, ou polegadas se a app estiver em libras. */
fun fmtHeight(cm: Double, inches: Boolean) = if (inches) "${fmtNum(cm / CM_PER_IN, 1)} in" else "${fmtNum(cm, 0)} cm"

/**
 * Barra de referência: o intervalo recomendado destacado, os limites marcados por baixo e o teu valor.
 * Cores neutras de propósito (é uma referência, não um alarme).
 */
@Composable
private fun ReferenceBar(value: Double, min: Double, max: Double, okFrom: Double, okTo: Double, cuts: List<Double>, label: (Double) -> String) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val ok = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val tick = MaterialTheme.colorScheme.outline
    val marker = MaterialTheme.colorScheme.onSurface
    val ring = MaterialTheme.colorScheme.surfaceContainer
    val tm = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    Canvas(Modifier.fillMaxWidth().height(34.dp)) {
        val barH = 8.dp.toPx()
        val top = 6.dp.toPx()
        fun x(v: Double) = (((v.coerceIn(min, max) - min) / (max - min)) * size.width).toFloat()
        val r = CornerRadius(barH / 2, barH / 2)
        drawRoundRect(track, Offset(0f, top), Size(size.width, barH), r)
        drawRoundRect(ok, Offset(x(okFrom), top), Size(x(okTo) - x(okFrom), barH), r)
        cuts.forEach { c ->
            drawLine(tick, Offset(x(c), top - 2.dp.toPx()), Offset(x(c), top + barH + 2.dp.toPx()), strokeWidth = 1.dp.toPx())
            val t = tm.measure(label(c), style)
            drawText(t, topLeft = Offset((x(c) - t.size.width / 2f).coerceIn(0f, size.width - t.size.width), top + barH + 4.dp.toPx()))
        }
        val cx = x(value)
        drawCircle(ring, radius = 8.dp.toPx(), center = Offset(cx, top + barH / 2))
        drawCircle(marker, radius = 6.dp.toPx(), center = Offset(cx, top + barH / 2))
    }
}

/** Diálogo para indicar a altura (cm ou polegadas). */
@Composable
fun HeightDialog(onDismiss: () -> Unit) {
    val app = LocalContext.current.app
    val s = LocalStrings.current
    val inches = app.settings.current.useLbs
    val current = app.settings.current.heightCm
    var text by remember {
        mutableStateOf(if (current > 0) fmtNum(if (inches) current / CM_PER_IN else current, 1) else "")
    }
    val v = parseDecimal(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.height) },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                label = { Text("${s.height} (${if (inches) "in" else "cm"})") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        },
        confirmButton = {
            TextButton(enabled = v != null && v > 0, onClick = {
                val cm = if (inches) v!! * CM_PER_IN else v!!
                app.settings.update { it.copy(heightCm = cm) }
                onDismiss()
            }) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}

/**
 * Cartão "Referência de saúde": relação cintura/altura e IMC, se está dentro do esperado e o intervalo
 * para a tua altura. Só aparece com a opção ligada (Perfil → Corpo).
 */
@Composable
fun HealthReferenceCard() {
    val app = LocalContext.current.app
    val s = LocalStrings.current
    val settings by app.settings.flow.collectAsStateWithLifecycle()
    if (!settings.healthRefs) return
    val lbs = settings.useLbs
    val measurements by remember { app.repo.measurements() }.collectAsStateWithLifecycle(emptyList())
    val weights by remember { app.repo.bodyWeights() }.collectAsStateWithLifecycle(emptyList())
    val waist = measurements.filter { it.type == "waist" }.maxByOrNull { it.date }?.value
    val weight = weights.maxByOrNull { it.date }?.weightKg
    val h = settings.heightCm
    var editHeight by remember { mutableStateOf(false) }
    val note = MaterialTheme.colorScheme.onSurfaceVariant

    Card {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.healthRefs, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { editHeight = true }) {
                    Text(if (h > 0) "${s.height}: ${fmtHeight(h, lbs)} ✎" else s.height)
                }
            }
            if (h <= 0) {
                Text(s.setHeight, color = note)
                return@Column
            }

            // ---------- Relação cintura/altura ----------
            Text(s.whtr, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
            if (waist == null) {
                Text(s.needWaist, style = MaterialTheme.typography.bodySmall, color = note)
            } else {
                val ratio = waistToHeight(waist, h)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmtNum(ratio, 2), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(10.dp))
                    Text(s.refLevel(whtrLevel(ratio)), modifier = Modifier.padding(bottom = 4.dp))
                }
                ReferenceBar(ratio, 0.35, 0.7, 0.4, 0.5, listOf(0.4, 0.5, 0.6)) { fmtNum(it, 1) }
                Text(
                    s.whtrForHeight(fmtHeight(h, lbs), fmtMeasurement(maxWaistCm(h), percent = false, inches = lbs)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(s.whtrNote, style = MaterialTheme.typography.bodySmall, color = note, modifier = Modifier.padding(top = 4.dp))

            // ---------- IMC ----------
            if (settings.showBmi) {
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Text(s.bmiTitle, style = MaterialTheme.typography.labelLarge)
                if (weight == null) {
                    Text(s.needWeight, style = MaterialTheme.typography.bodySmall, color = note)
                } else {
                    val value = bmi(weight, h)
                    val range = healthyWeightRange(h)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(fmtNum(value, 1), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Text(s.refLevel(bmiLevel(value)), modifier = Modifier.padding(bottom = 4.dp))
                    }
                    ReferenceBar(value, 15.0, 35.0, 18.5, 25.0, listOf(18.5, 25.0, 30.0)) { fmtNum(it, 1) }
                    Text(
                        s.bmiForHeight(fmtHeight(h, lbs), fmtWeight(range.start, lbs, 1), fmtWeight(range.endInclusive, lbs, 1)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(s.bmiNote, style = MaterialTheme.typography.bodySmall, color = note, modifier = Modifier.padding(top = 4.dp))
            }

            Text(s.healthDisclaimer, style = MaterialTheme.typography.labelSmall, color = note, modifier = Modifier.padding(top = 12.dp))
        }
    }

    if (editHeight) HeightDialog(onDismiss = { editHeight = false })
}
