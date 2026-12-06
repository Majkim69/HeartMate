package com.example.healthmate.screens.activeworkout

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class WorkoutStatus { READY, RUNNING, PAUSED, DONE }

/** Toàn bộ trạng thái màn hình tập luyện. */
data class WorkoutUiState(
    val status: WorkoutStatus = WorkoutStatus.READY,
    val elapsedMs: Long = 0L,
    val totalSec: Int = 0,
    val targetCalories: Int = 0
) {
    val elapsedSec: Int get() = (elapsedMs / 1000).toInt().coerceAtMost(totalSec)
    val remainingSec: Int get() = (totalSec - elapsedSec).coerceAtLeast(0)

    /** Tỉ lệ hoàn thành 0..1 (vòng tiến độ đầy dần). */
    val progress: Float get() = if (totalSec > 0) elapsedSec.toFloat() / totalSec else 0f

    /** Calo/phút của bài tập = calo mục tiêu / thời lượng. */
    val kcalPerMin: Double get() = if (totalSec > 0) targetCalories * 60.0 / totalSec else 0.0

    /** Calo đã đốt, tăng đều theo thời gian tập thực tế. */
    val caloriesBurned: Double get() = kcalPerMin * elapsedSec / 60.0

    val isStarted: Boolean get() = status != WorkoutStatus.READY
}

class ActiveWorkoutViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val exerciseName: String =
        savedStateHandle.get<String>("exerciseName") ?: "Bài tập"
    private val durationMin: Int =
        savedStateHandle.get<String>("durationMin")?.toIntOrNull()?.coerceAtLeast(1) ?: 10
    private val calories: Int =
        savedStateHandle.get<String>("calories")?.toIntOrNull() ?: (durationMin * 8)

    private val _state = MutableStateFlow(
        WorkoutUiState(totalSec = durationMin * 60, targetCalories = calories)
    )
    val state: StateFlow<WorkoutUiState> = _state.asStateFlow()

    private var tickJob: Job? = null

    /** Mốc thời gian (elapsedRealtime) lúc bắt đầu / tiếp tục, và số ms đã tập trước đó. */
    private var resumedAt = 0L
    private var accumulatedMs = 0L

    fun getExerciseName(): String = exerciseName
    fun getCalories(): Int = calories
    fun getDurationMin(): Int = durationMin

    /** Calo thực tế theo thời gian đã tập (làm tròn). */
    fun getActualCalories(): Int = _state.value.caloriesBurned.roundToInt()

    /** Số phút đã tập thực tế (tối thiểu 1 nếu đã tập). */
    fun getActualDurationMin(): Int {
        val sec = _state.value.elapsedSec
        return if (sec <= 0) 0 else ((sec + 30) / 60).coerceAtLeast(1)
    }

    fun start() {
        val s = _state.value
        if (s.status == WorkoutStatus.RUNNING || s.status == WorkoutStatus.DONE) return
        resumedAt = SystemClock.elapsedRealtime()
        _state.update { it.copy(status = WorkoutStatus.RUNNING) }
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            // Tính theo đồng hồ hệ thống nên không bị trôi giờ như delay(1000) cộng dồn
            while (isActive) {
                val elapsed = accumulatedMs + (SystemClock.elapsedRealtime() - resumedAt)
                val total = _state.value.totalSec * 1000L
                if (elapsed >= total) {
                    accumulatedMs = total
                    _state.update { it.copy(elapsedMs = total, status = WorkoutStatus.DONE) }
                    break
                }
                _state.update { it.copy(elapsedMs = elapsed) }
                delay(200)
            }
        }
    }

    fun pause() {
        if (_state.value.status != WorkoutStatus.RUNNING) return
        tickJob?.cancel()
        accumulatedMs += SystemClock.elapsedRealtime() - resumedAt
        _state.update { it.copy(status = WorkoutStatus.PAUSED, elapsedMs = accumulatedMs) }
    }

    fun togglePause() {
        when (_state.value.status) {
            WorkoutStatus.RUNNING -> pause()
            WorkoutStatus.READY, WorkoutStatus.PAUSED -> start()
            WorkoutStatus.DONE -> Unit
        }
    }

    /** Dừng đồng hồ (khi mở bảng tổng kết hoặc thoát). */
    fun finishWorkout() {
        pause()
    }

    override fun onCleared() {
        tickJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun formatTime(seconds: Int): String {
            val h = seconds / 3600
            val m = (seconds % 3600) / 60
            val s = seconds % 60
            return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
        }
    }
}
