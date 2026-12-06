package com.example.healthmate

import com.example.healthmate.ai.HeartMetrics
import com.example.healthmate.ai.MetricLevel
import com.example.healthmate.ai.PpgProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

class PpgProcessorTest {

    /** Dạng sóng mạch: sườn lên nhanh, giảm dần, có "sóng dội" nhỏ. */
    private fun pulse(phase: Double): Double {
        val p = phase - floor(phase)
        return if (p < 0.15) sin(p / 0.15 * PI / 2)
        else exp(-(p - 0.15) * 4.0) + 0.15 * exp(-((p - 0.45) * (p - 0.45)) / 0.003)
    }

    /** Mô phỏng 20 s tín hiệu camera ~30 fps: độ sáng trôi chậm + mạch + nhiễu. */
    private fun simulate(bpm: Double, noise: Double, seed: Int): PpgProcessor {
        val rnd = Random(seed)
        val p = PpgProcessor()
        var t = 0.0
        while (t < 20_000) {
            val drift = 200 + 8 * sin(t / 7000.0) + t / 4000.0
            val v = drift - 1.5 * pulse(t / (60_000.0 / bpm)) + rnd.nextDouble(-noise, noise)
            p.addSample(t.toLong(), v)
            t += 33.3 + rnd.nextDouble(-6.0, 6.0)
        }
        return p
    }

    @Test
    fun estimatesHeartRateAcrossRange() {
        for (bpm in listOf(45.0, 60.0, 72.0, 88.0, 110.0, 140.0, 170.0)) {
            for (seed in 1..3) {
                val est = simulate(bpm, noise = 0.8, seed = seed).estimateBpm()
                assertNotNull("bpm=$bpm seed=$seed", est)
                assertTrue("bpm=$bpm → $est", abs(est!! - bpm) <= 3)
            }
        }
    }

    @Test
    fun pureNoiseGivesNoReading() {
        val rnd = Random(9)
        val p = PpgProcessor()
        var t = 0L
        while (t < 20_000) { p.addSample(t, 200 + rnd.nextDouble(-2.0, 2.0)); t += 33 }
        assertNull(p.estimateBpm())
    }

    @Test
    fun needsAtLeastFiveSeconds() {
        val p = PpgProcessor()
        var t = 0L
        while (t < 3_000) { p.addSample(t, 200 - 1.5 * pulse(t / 833.0)); t += 33 }
        assertNull(p.estimateBpm())
    }

    @Test
    fun fingerDetection() {
        assertTrue(PpgProcessor.isFingerCovering(redMean = 210.0, greenMean = 40.0))
        assertFalse(PpgProcessor.isFingerCovering(redMean = 120.0, greenMean = 110.0))
        assertFalse(PpgProcessor.isFingerCovering(redMean = 40.0, greenMean = 5.0))
    }

    @Test
    fun bloodPressureCategories() {
        assertEquals(MetricLevel.GOOD, HeartMetrics.bloodPressure(115, 75).level)
        assertEquals("Huyết áp hơi cao", HeartMetrics.bloodPressure(125, 78).text)
        assertEquals("Tăng huyết áp độ 1", HeartMetrics.bloodPressure(132, 82).text)
        assertEquals("Tăng huyết áp độ 2", HeartMetrics.bloodPressure(150, 95).text)
        assertEquals(MetricLevel.DANGER, HeartMetrics.bloodPressure(185, 110).level)
    }

    @Test
    fun restingHeartRateCategories() {
        assertEquals(MetricLevel.GOOD, HeartMetrics.restingHeartRate(72).level)
        assertEquals(MetricLevel.WARNING, HeartMetrics.restingHeartRate(55).level)
        assertEquals(MetricLevel.WARNING, HeartMetrics.restingHeartRate(110).level)
        assertEquals(MetricLevel.DANGER, HeartMetrics.restingHeartRate(130).level)
    }

    @Test
    fun hypertensiveCrisisAndAverage() {
        assertTrue(HeartMetrics.isHypertensiveCrisis(182, 100))
        assertTrue(HeartMetrics.isHypertensiveCrisis(150, 121))
        assertFalse(HeartMetrics.isHypertensiveCrisis(179, 119))
        assertNull(HeartMetrics.averageBloodPressure(emptyList()))
        assertEquals(125 to 81, HeartMetrics.averageBloodPressure(listOf(120 to 80, 131 to 82, 124 to 81)))
    }
}
