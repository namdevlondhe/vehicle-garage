package dev.namdev.garage.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecallTest {
    private val recall = Recall("19V182000", "AIR BAGS:FRONTAL:DRIVER SIDE:INFLATOR MODULE", "", "", "")

    @Test
    fun `component paths read as titles`() {
        assertEquals("Air bags › Frontal › Driver side › Inflator module", recall.title)
        assertEquals("Recall", recall.copy(component = " : ").title)
    }

    @Test
    fun `parking advice makes a recall urgent`() {
        assertFalse(recall.urgent)
        assertTrue(recall.copy(parkIt = true).urgent)
        assertTrue(recall.copy(parkOutside = true).urgent)
    }
}
