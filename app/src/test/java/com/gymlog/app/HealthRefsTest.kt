package com.gymlog.app

import com.gymlog.app.ai.buildTrainingContext
import com.gymlog.app.domain.RefLevel
import com.gymlog.app.domain.bmi
import com.gymlog.app.domain.bmiLevel
import com.gymlog.app.domain.healthyWeightRange
import com.gymlog.app.domain.maxWaistCm
import com.gymlog.app.domain.waistToHeight
import com.gymlog.app.domain.whtrLevel
import com.gymlog.app.i18n.En
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthRefsTest {
    @Test fun waistToHeightRatio() {
        assertEquals(0.45, waistToHeight(78.75, 175.0), 1e-9)
        assertEquals(87.5, maxWaistCm(175.0), 1e-9)
        assertEquals(RefLevel.BELOW, whtrLevel(0.39))
        assertEquals(RefLevel.WITHIN, whtrLevel(0.40))
        assertEquals(RefLevel.WITHIN, whtrLevel(0.499))
        assertEquals(RefLevel.ABOVE, whtrLevel(0.50))
        assertEquals(RefLevel.WELL_ABOVE, whtrLevel(0.60))
    }

    @Test fun bodyMassIndex() {
        assertEquals(22.86, bmi(70.0, 175.0), 0.01)
        assertEquals(RefLevel.BELOW, bmiLevel(18.4))
        assertEquals(RefLevel.WITHIN, bmiLevel(18.5))
        assertEquals(RefLevel.WITHIN, bmiLevel(24.9))
        assertEquals(RefLevel.ABOVE, bmiLevel(25.0))
        assertEquals(RefLevel.WELL_ABOVE, bmiLevel(30.0))
        val r = healthyWeightRange(175.0)
        assertEquals(56.66, r.start, 0.01)
        assertEquals(76.26, r.endInclusive, 0.01)
    }

    @Test fun coachSeesHeight() {
        assertTrue(buildTrainingContext(emptyList(), emptyList(), En, false, null, heightCm = 175.0).contains("Height: 175 cm"))
    }
}
