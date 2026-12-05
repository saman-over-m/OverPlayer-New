package com.overplayer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerMappingTest {
    @Test fun mapsGraphicCurveToActualDeviceBandCount() {
        val curve = List(31) { 0f }.toMutableList().also { it[15] = 6f }
        val mapped = EqualizerMapping.mapToHardwareBands(curve, listOf(60000, 800000, 10000000))
        assertEquals(3, mapped.size)
        assertTrue(mapped[1] > mapped[0])
        assertTrue(mapped[1] > mapped[2])
    }

    @Test fun returnsNoBandsWhenDeviceExposesNoEqualizerBands() {
        assertTrue(EqualizerMapping.mapToHardwareBands(List(31) { 0f }, emptyList()).isEmpty())
    }

    @Test fun invalidGraphicCurveFailsSafeToFlat() {
        assertEquals(listOf(0f, 0f), EqualizerMapping.mapToHardwareBands(listOf(1f), listOf(100000, 1000000)))
    }
}
