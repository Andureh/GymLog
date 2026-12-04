package com.gymlog.app.domain

import com.gymlog.app.data.MeasurementType
import com.gymlog.app.i18n.Strings
import com.gymlog.app.util.fmtNum

/** Medidas incluídas, pela ordem em que aparecem. A gordura corporal é em %; as restantes em cm. */
val BUILTIN_MEASUREMENTS = listOf(
    "waist", "hips", "chest", "shoulders", "neck", "arm_left", "arm_right",
    "forearm", "thigh_left", "thigh_right", "calf", "body_fat",
)

const val CM_PER_IN = 2.54

fun customMeasurementKey(id: Long) = "custom:$id"

/** Todas as medidas: as incluídas e as criadas pelo utilizador. */
fun allMeasurementKeys(customs: List<MeasurementType>) = BUILTIN_MEASUREMENTS + customs.map { customMeasurementKey(it.id) }

fun isPercentMeasurement(type: String, customs: List<MeasurementType>) =
    type == "body_fat" || customs.any { customMeasurementKey(it.id) == type && it.percent }

fun measurementLabel(type: String, customs: List<MeasurementType>, s: Strings) =
    customs.find { customMeasurementKey(it.id) == type }?.name ?: s.measurementName(type)

/** Valor guardado (cm ou %) → valor a mostrar (cm, polegadas ou %). */
fun toDisplayMeasurement(value: Double, percent: Boolean, inches: Boolean) =
    if (!percent && inches) value / CM_PER_IN else value

fun fromDisplayMeasurement(value: Double, percent: Boolean, inches: Boolean) =
    if (!percent && inches) value * CM_PER_IN else value

fun measurementUnit(percent: Boolean, inches: Boolean) = when {
    percent -> "%"
    inches -> "in"
    else -> "cm"
}

fun fmtMeasurement(value: Double, percent: Boolean, inches: Boolean) =
    "${fmtNum(toDisplayMeasurement(value, percent, inches), 1)} ${measurementUnit(percent, inches)}"
