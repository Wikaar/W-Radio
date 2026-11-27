package de.wikaar.wikarradio

import de.wikaar.wikarradio.data.EqModel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class EqModelTest {
    @Test fun `five device bands map one to one`() {
        val centers = intArrayOf(60_000, 230_000, 910_000, 3_600_000, 14_000_000)
        val levels = EqModel.deviceLevels(centers, floatArrayOf(6f, 4f, 0f, -2f, 3f), -1500, 1500)
        assertArrayEquals(intArrayOf(600, 400, 0, -200, 300), levels)
    }

    @Test fun `levels are clamped to the device range and other band counts work`() {
        val centers = intArrayOf(100_000, 1_000_000, 10_000_000)
        val levels = EqModel.deviceLevels(centers, floatArrayOf(12f, 0f, 5f, 0f, -12f), -1000, 1000)
        assertArrayEquals(intArrayOf(1000, 500, -1000), levels)
    }

    @Test fun `gains parse with defaults and limits`() {
        val g = EqModel.parseGains("3, 40, x")
        assertEquals(3f, g[0]); assertEquals(12f, g[1]); assertEquals(0f, g[2]); assertEquals(5, g.size)
    }
}
