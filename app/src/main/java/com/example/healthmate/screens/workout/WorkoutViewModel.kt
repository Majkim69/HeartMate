package com.example.healthmate.screens.workout

import androidx.lifecycle.ViewModel
import com.example.healthmate.ai.HeartExercisePlanner
import com.example.healthmate.ai.SafetyLevel
import com.example.healthmate.ai.WorkoutGeneticAlgorithm
import com.example.healthmate.ai.WorkoutPlan
import com.example.healthmate.data.ExerciseRepository
import com.example.healthmate.data.model.ExerciseItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WorkoutViewModel : ViewModel() {

    private val _plan = MutableStateFlow<WorkoutPlan?>(null)
    val plan: StateFlow<WorkoutPlan?> = _plan.asStateFlow()

    /**
     * Tạo lịch tập bằng thuật toán di truyền, chỉ dùng các bài có cường độ an toàn
     * với tình trạng tim mạch hiện tại; mục tiêu calo cũng giảm theo mức an toàn.
     */
    fun generatePlan(level: SafetyLevel) {
        if (level == SafetyLevel.BLOCKED) {
            _plan.value = null
            return
        }
        val allowed = HeartExercisePlanner.allowedIntensities(level).map { it.code }.toSet()
        val ids = ExerciseRepository.getAllExercises()
            .filter { it.difficulty in allowed }
            .map { it.id }
            .toSet()
        val ga = WorkoutGeneticAlgorithm(HeartExercisePlanner.sessionCalorieTarget(level), ids)
        _plan.value = ga.run()
    }

    /* ── Exercise data from repository ──────────────────────────────── */

    val allExercises: List<ExerciseItem> = ExerciseRepository.getAllExercises()

    fun getExercisesByDifficulty(difficulty: Int): List<ExerciseItem> {
        return ExerciseRepository.getExercisesByDifficulty(difficulty)
    }

    /* ── Category filtering ───────────────────────────────────────── */

    /** 0 = tất cả, 1/2/3 = nhẹ/vừa/mạnh, [CATEGORY_SUITABLE] = phù hợp với tôi. */
    private val _selectedCategory = MutableStateFlow(CATEGORY_SUITABLE)
    val selectedCategory: StateFlow<Int> = _selectedCategory.asStateFlow()

    fun selectCategory(index: Int) {
        _selectedCategory.value = index
    }

    fun clearAllData() {
        _plan.value = null
        _selectedCategory.value = CATEGORY_SUITABLE
    }

    companion object {
        const val CATEGORY_SUITABLE = 4
    }
}