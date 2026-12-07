package com.example.healthmate

import com.example.healthmate.ai.HeartExercisePlanner
import com.example.healthmate.ai.HeartProfile
import com.example.healthmate.ai.Intensity
import com.example.healthmate.ai.SafetyLevel
import com.example.healthmate.ai.Suitability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeartExercisePlannerTest {

    private fun level(p: HeartProfile) = HeartExercisePlanner.safety(p).level

    @Test
    fun safetyLevels() {
        assertEquals(SafetyLevel.OPEN, level(HeartProfile(age = 25, restingHeartRate = 68, systolic = 115, diastolic = 75, riskProbability = 0.2f)))
        assertEquals(SafetyLevel.CAUTION, level(HeartProfile(systolic = 132, diastolic = 84)))
        assertEquals(SafetyLevel.CAUTION, level(HeartProfile(riskProbability = 0.45f)))
        assertEquals(SafetyLevel.LIGHT_ONLY, level(HeartProfile(systolic = 165, diastolic = 95)))
        assertEquals(SafetyLevel.LIGHT_ONLY, level(HeartProfile(riskProbability = 0.72f)))
        assertEquals(SafetyLevel.BLOCKED, level(HeartProfile(systolic = 185, diastolic = 100)))
        assertEquals(SafetyLevel.BLOCKED, level(HeartProfile(restingHeartRate = 130)))
        // Chưa có dữ liệu → thận trọng
        assertEquals(SafetyLevel.CAUTION, level(HeartProfile(age = 30)))
    }

    @Test
    fun suitabilityMatrix() {
        assertEquals(Suitability.AVOID, HeartExercisePlanner.suitability(Intensity.VIGOROUS, SafetyLevel.CAUTION))
        assertEquals(Suitability.RECOMMENDED, HeartExercisePlanner.suitability(Intensity.LIGHT, SafetyLevel.LIGHT_ONLY))
        assertEquals(Suitability.AVOID, HeartExercisePlanner.suitability(Intensity.LIGHT, SafetyLevel.BLOCKED))
        assertTrue(HeartExercisePlanner.allowedIntensities(SafetyLevel.BLOCKED).isEmpty())
    }

    @Test
    fun karvonenZone() {
        // 40 tuổi, nghỉ 70: max 180, dự trữ 110 → vừa 40–60% = 114–136
        val z = HeartExercisePlanner.targetZone(Intensity.MODERATE, 40, 70)
        assertEquals(114, z.minBpm)
        assertEquals(136, z.maxBpm)
        val v = HeartExercisePlanner.targetZone(Intensity.VIGOROUS, 40, 70)
        assertTrue(v.minBpm >= z.maxBpm)
    }

    @Test
    fun weeklyMinutes() {
        val day = 24L * 60 * 60 * 1000
        val start = 1_000_000_000L
        val days = HeartExercisePlanner.weeklyMinutesByDay(
            listOf(
                Triple(start + 1000, Intensity.MODERATE, 30),       // Thứ 2
                Triple(start + 2 * day + 5, Intensity.VIGOROUS, 20), // Thứ 4 → 40
                Triple(start + 2 * day + 9, Intensity.LIGHT, 30),    // Thứ 4 → +15
                Triple(start - 5, Intensity.MODERATE, 60),           // tuần trước → bỏ
                Triple(start + 8 * day, Intensity.MODERATE, 60)      // tuần sau → bỏ
            ),
            start
        )
        assertEquals(listOf(30, 0, 55, 0, 0, 0, 0), days)
    }
}
