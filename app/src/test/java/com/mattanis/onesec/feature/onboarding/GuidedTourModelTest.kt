package com.mattanis.onesec.feature.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuidedTourModelTest {

    @Test
    fun catalogCoversAllUniqueStepsWithHighlights() {
        val steps = GuidedTourCatalog.steps
        assertEquals(6, steps.size)
        assertEquals(steps.size, steps.map { it.id }.distinct().size)
        assertEquals(steps.size, steps.map { it.visual }.distinct().size)
        steps.forEach { step ->
            assertTrue(step.eyebrow.isNotBlank())
            assertTrue(step.title.isNotBlank())
            assertTrue(step.description.isNotBlank())
            assertTrue(step.highlights.isNotEmpty())
        }
    }

    @Test
    fun formatsStepCounterAndProgressCleanly() {
        assertEquals("01 / 06", GuidedTourCatalog.formatStepCounter(0))
        assertEquals("06 / 06", GuidedTourCatalog.formatStepCounter(5))
        assertEquals("01 / 06", GuidedTourCatalog.formatStepCounter(-3))
        assertEquals("06 / 06", GuidedTourCatalog.formatStepCounter(99))

        assertEquals(1f / 6f, GuidedTourCatalog.progressFraction(0), 0.001f)
        assertEquals(1f, GuidedTourCatalog.progressFraction(5), 0.001f)
    }
}
