package org.andrewdev.webwallet.core.ui

import androidx.compose.ui.unit.sp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SteppedFloorTest {
    @Test
    fun `the floor lands on a step counted down from the full size`() {
        // 60 % of 16 sp is 9.6 sp: counted up from there in halves the sizes would stop at 15.6, never 16
        assertEquals(10f, steppedFloor(16.sp, 9.6.sp, 0.5.sp).value, TOLERANCE)
        assertEquals(13.5f, steppedFloor(22.sp, 13.2.sp, 0.5.sp).value, TOLERANCE)
    }

    @Test
    fun `a floor already on a step stays`() {
        assertEquals(12f, steppedFloor(20.sp, 12.sp, 0.5.sp).value, TOLERANCE)
    }

    private companion object {
        const val TOLERANCE = 0.001f
    }
}
