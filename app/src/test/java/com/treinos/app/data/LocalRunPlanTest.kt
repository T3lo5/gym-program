package com.treinos.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalRunPlanTest {
    @Test
    fun `round trip preserves blocks`() {
        val plan = LocalRunPlan(
            name = "5k leve",
            blocks = listOf(
                LocalRunBlock("run_easy", "Rodagem", durationSeconds = 600, distanceMeters = 2000, notes = "Z2"),
                LocalRunBlock("run_interval", "Tiro", durationSeconds = 120, distanceMeters = 400, notes = null),
            ),
        )
        val decoded = decodeLocalRunPlan(encodeLocalRunPlan(plan))
        requireNotNull(decoded)
        assertEquals("5k leve", decoded.name)
        assertEquals(2, decoded.blocks.size)
        assertEquals(600, decoded.blocks[0].durationSeconds)
        assertEquals(2000, decoded.blocks[0].distanceMeters)
        assertEquals("Z2", decoded.blocks[0].notes)
        assertNull(decoded.blocks[1].notes)
    }

    @Test
    fun `decode invalid returns null`() {
        assertNull(decodeLocalRunPlan("{nope"))
        assertNull(decodeLocalRunPlan(""))
    }
}
