package com.example.healthmate

import com.example.healthmate.ai.HeartDiseasePredictor
import com.example.healthmate.ai.HeartInput
import com.example.healthmate.ai.HeartRiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeartDiseasePredictorTest {

    private fun input(
        systolic: Int = 120, diastolic: Int = 80, cholesterol: Int = 1, glucose: Int = 1,
        weightKg: Double = 60.0, smoke: Boolean = false, active: Boolean = true, age: Int = 30
    ) = HeartInput(
        age = age, isMale = true, heightCm = 170.0, weightKg = weightKg,
        systolic = systolic, diastolic = diastolic, cholesterol = cholesterol, glucose = glucose,
        smoke = smoke, alcohol = false, active = active
    )

    @Test
    fun riskLevelThresholds() {
        assertEquals(HeartRiskLevel.LOW, HeartDiseasePredictor.levelOf(0.10f))
        assertEquals(HeartRiskLevel.MEDIUM, HeartDiseasePredictor.levelOf(0.35f))
        assertEquals(HeartRiskLevel.MEDIUM, HeartDiseasePredictor.levelOf(0.59f))
        assertEquals(HeartRiskLevel.HIGH, HeartDiseasePredictor.levelOf(0.60f))
    }

    @Test
    fun healthyProfileHasNoRiskFactors() {
        assertTrue(HeartDiseasePredictor.explainRiskFactors(input()).isEmpty())
    }

    @Test
    fun riskyProfileListsAllFactors() {
        val factors = HeartDiseasePredictor.explainRiskFactors(
            input(systolic = 160, diastolic = 100, cholesterol = 3, glucose = 2,
                weightKg = 95.0, smoke = true, active = false, age = 60)
        )
        // huyết áp, cholesterol, đường huyết, béo phì, hút thuốc, ít vận động, tuổi
        assertEquals(7, factors.size)
    }

    @Test
    fun bmiIsComputedFromHeightAndWeight() {
        assertEquals(20.76, input().bmi, 0.01)
    }
}
