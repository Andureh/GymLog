package com.gymlog.app

import com.gymlog.app.ai.buildTrainingContext
import com.gymlog.app.data.Measurement
import com.gymlog.app.data.MeasurementType
import com.gymlog.app.domain.BUILTIN_MEASUREMENTS
import com.gymlog.app.domain.allMeasurementKeys
import com.gymlog.app.domain.fmtMeasurement
import com.gymlog.app.domain.fromDisplayMeasurement
import com.gymlog.app.domain.isPercentMeasurement
import com.gymlog.app.domain.measurementLabel
import com.gymlog.app.i18n.En
import com.gymlog.app.i18n.I18n
import com.gymlog.app.i18n.Pt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeasurementsTest {
    private val customs = listOf(MeasurementType(id = 3, name = "Glúteo", percent = false), MeasurementType(id = 4, name = "Água", percent = true))

    @Test fun units() {
        assertEquals("80 cm", fmtMeasurement(80.0, percent = false, inches = false))
        assertEquals("31.5 in", fmtMeasurement(80.0, percent = false, inches = true))
        assertEquals("15.5 %", fmtMeasurement(15.5, percent = true, inches = true))
        assertEquals(76.2, fromDisplayMeasurement(30.0, percent = false, inches = true), 1e-9)
        assertEquals(15.0, fromDisplayMeasurement(15.0, percent = true, inches = true), 1e-9)
    }

    @Test fun keysAndLabels() {
        assertEquals(BUILTIN_MEASUREMENTS.size + 2, allMeasurementKeys(customs).size)
        assertTrue(isPercentMeasurement("body_fat", customs))
        assertTrue(isPercentMeasurement("custom:4", customs))
        assertFalse(isPercentMeasurement("custom:3", customs))
        assertEquals("Cintura", measurementLabel("waist", customs, Pt))
        assertEquals("Waist", measurementLabel("waist", customs, En))
        assertEquals("Glúteo", measurementLabel("custom:3", customs, En))
    }

    @Test fun everyLanguageNamesEveryMeasurement() {
        I18n.all.forEach { s -> BUILTIN_MEASUREMENTS.forEach { k -> assertNotEquals("${s.code} $k", k, s.measurementName(k)) } }
    }

    @Test fun coachSeesMeasurements() {
        val day = 86_400_000L
        val m = listOf(
            Measurement(1, 1_700_000_000_000, "waist", 82.0),
            Measurement(2, 1_700_000_000_000 + 60 * day, "waist", 80.5),
            Measurement(3, 1_700_000_000_000, "custom:3", 98.0),
        )
        val txt = buildTrainingContext(emptyList(), emptyList(), En, false, null, m, customs)
        assertTrue(txt, txt.contains("Waist 80.5 cm"))
        assertTrue(txt, txt.contains("first 82 cm"))
        assertTrue(txt, txt.contains("Glúteo 98 cm"))
    }
}
