package net.prototux.aare.car

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartFocusTest {
    @Test
    fun asksUntilTheCarShowedItOnceOrTheWindowEnds() {
        assertTrue(StartFocus.shouldAsk(shownOnce = false, sinceStartMs = 3_000))
        assertTrue("long after the old three asks", StartFocus.shouldAsk(shownOnce = false, sinceStartMs = 60_000))
        assertFalse("then the car's own screen is the driver's choice", StartFocus.shouldAsk(shownOnce = true, sinceStartMs = 3_000))
        assertFalse(StartFocus.shouldAsk(shownOnce = false, sinceStartMs = StartFocus.WINDOW_MS))
    }

    @Test
    fun quickAtFirstThenSlower() {
        assertEquals(listOf(3_000L, 3_000L, 5_000L, 5_000L), (1..4).map(StartFocus::waitAfter))
    }
}
