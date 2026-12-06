package com.example.healthmate.screens.bloodpressure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healthmate.ai.HeartMetrics
import com.example.healthmate.data.BloodPressureRecord
import com.example.healthmate.data.HeartRepository
import com.example.healthmate.data.saveErrorMessage
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BloodPressureUiState(
    /** Số ngày đang xem: 7 hoặc 30. */
    val rangeDays: Int = 7,
    /** Các lần đo trong khoảng đang xem, mới nhất trước. */
    val records: List<BloodPressureRecord> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    /** Lần vừa lưu ở mức khủng hoảng → hiện cảnh báo. */
    val crisisAlert: Pair<Int, Int>? = null,
    val error: String? = null
) {
    val average: Pair<Int, Int>?
        get() = HeartMetrics.averageBloodPressure(records.map { it.systolic to it.diastolic })
}

class BloodPressureViewModel : ViewModel() {

    private val _state = MutableStateFlow(BloodPressureUiState())
    val state: StateFlow<BloodPressureUiState> = _state.asStateFlow()

    private val uid get() = FirebaseAuth.getInstance().currentUser?.uid

    init { load() }

    fun setRange(days: Int) {
        if (days == _state.value.rangeDays) return
        _state.update { it.copy(rangeDays = days) }
        load()
    }

    fun load() {
        val uid = uid ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val since = System.currentTimeMillis() - _state.value.rangeDays * DAY_MS
                val list = HeartRepository.getBloodPressures(uid, since)
                _state.update { it.copy(records = list, isLoading = false) }
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { it.copy(isLoading = false, error = saveErrorMessage(e).replace("lưu", "tải").replace("Lưu", "Tải")) }
            }
        }
    }

    /** @return true nếu dữ liệu hợp lệ và bắt đầu lưu. */
    fun add(systolic: Int, diastolic: Int, pulse: Int?): Boolean {
        if (!isValid(systolic, diastolic, pulse)) return false
        val uid = uid ?: run {
            _state.update { it.copy(error = "Bạn chưa đăng nhập nên không thể lưu.") }
            return false
        }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                HeartRepository.saveBloodPressure(uid, systolic, diastolic, pulse)
                _state.update {
                    it.copy(
                        isSaving = false,
                        crisisAlert = if (HeartMetrics.isHypertensiveCrisis(systolic, diastolic))
                            systolic to diastolic else null
                    )
                }
                load()
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { it.copy(isSaving = false, error = saveErrorMessage(e)) }
            }
        }
        return true
    }

    fun delete(record: BloodPressureRecord) {
        val uid = uid ?: return
        viewModelScope.launch {
            try {
                HeartRepository.deleteBloodPressure(uid, record.id)
                _state.update { s -> s.copy(records = s.records.filterNot { it.id == record.id }) }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun dismissAlert() = _state.update { it.copy(crisisAlert = null) }
    fun clearError() = _state.update { it.copy(error = null) }

    companion object {
        private const val DAY_MS = 24L * 60 * 60 * 1000

        fun isValid(systolic: Int, diastolic: Int, pulse: Int?): Boolean =
            systolic in 60..260 && diastolic in 30..160 && systolic > diastolic &&
                (pulse == null || pulse in 30..220)
    }
}
