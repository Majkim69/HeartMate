package com.example.healthmate.screens.heartrate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healthmate.ai.PpgProcessor
import com.example.healthmate.data.HeartRateRecord
import com.example.healthmate.data.HeartRepository
import com.example.healthmate.data.saveErrorMessage
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MeasurePhase { IDLE, WAITING_FINGER, MEASURING, DONE, FAILED }

data class MeasureState(
    val phase: MeasurePhase = MeasurePhase.IDLE,
    /** Tiến độ của lần đo hiện tại, 0..1. */
    val progress: Float = 0f,
    /** Nhịp tim ước lượng tạm thời trong lúc đo. */
    val liveBpm: Int? = null,
    /** Sóng PPG đã chuẩn hoá -1..1 để vẽ. */
    val waveform: List<Float> = emptyList(),
    /** Kết quả cuối cùng khi [phase] = DONE. */
    val resultBpm: Int? = null,
    val noFlash: Boolean = false
)

class HeartRateViewModel : ViewModel() {

    private val processor = PpgProcessor()
    private val lock = Any()

    private val _state = MutableStateFlow(MeasureState())
    val state: StateFlow<MeasureState> = _state.asStateFlow()

    private val _history = MutableStateFlow<List<HeartRateRecord>>(emptyList())
    val history: StateFlow<List<HeartRateRecord>> = _history.asStateFlow()

    private val _saved = MutableStateFlow(false)
    /** true sau khi lưu thành công một kết quả (màn hình dùng để báo / quay lại). */
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    /** Thông báo lỗi khi lưu thất bại (hiển thị trên màn hình). */
    val error: StateFlow<String?> = _error.asStateFlow()

    private var measureStartMs = 0L
    private var lastEstimateMs = 0L
    private var frameCount = 0

    init { loadHistory() }

    fun startMeasuring() {
        synchronized(lock) {
            processor.reset()
            frameCount = 0
            _saved.value = false
            _state.value = MeasureState(phase = MeasurePhase.WAITING_FINGER)
        }
    }

    fun cancel() {
        synchronized(lock) {
            processor.reset()
            _state.value = MeasureState()
        }
    }

    fun onNoFlash() {
        _state.update { it.copy(noFlash = true) }
    }

    /**
     * Gọi từ luồng phân tích ảnh của camera cho mỗi khung hình.
     * @param timestampMs thời điểm chụp khung hình (ms)
     */
    fun onFrame(timestampMs: Long, redMean: Double, greenMean: Double) = synchronized(lock) {
        val s = _state.value
        if (s.phase != MeasurePhase.WAITING_FINGER && s.phase != MeasurePhase.MEASURING) return@synchronized

        if (!PpgProcessor.isFingerCovering(redMean, greenMean)) {
            // Nhấc ngón tay ra → đo lại từ đầu
            if (s.phase == MeasurePhase.MEASURING) {
                processor.reset()
                _state.value = s.copy(phase = MeasurePhase.WAITING_FINGER, progress = 0f, liveBpm = null, waveform = emptyList())
            }
            return@synchronized
        }

        if (s.phase == MeasurePhase.WAITING_FINGER) {
            measureStartMs = timestampMs
            lastEstimateMs = timestampMs
        }
        // Bỏ qua ~1 giây đầu: camera đang tự chỉnh phơi sáng sau khi bật đèn
        val elapsed = timestampMs - measureStartMs
        if (elapsed >= WARMUP_MS) processor.addSample(timestampMs, redMean)
        frameCount++

        val progress = (elapsed.toFloat() / MEASURE_DURATION_MS).coerceIn(0f, 1f)

        var live = s.liveBpm
        if (timestampMs - lastEstimateMs >= ESTIMATE_EVERY_MS) {
            lastEstimateMs = timestampMs
            processor.estimateBpm()?.let { live = it }
        }

        if (elapsed >= MEASURE_DURATION_MS) {
            val result = processor.estimateBpm()
            _state.value = if (result != null)
                s.copy(phase = MeasurePhase.DONE, progress = 1f, liveBpm = result, resultBpm = result, waveform = processor.waveform())
            else
                s.copy(phase = MeasurePhase.FAILED, progress = 1f, waveform = emptyList())
            return@synchronized
        }

        _state.value = s.copy(
            phase = MeasurePhase.MEASURING,
            progress = progress,
            liveBpm = live,
            // Vẽ lại sóng mỗi 2 khung hình là đủ mượt
            waveform = if (frameCount % 2 == 0) processor.waveform() else s.waveform
        )
    }

    fun saveResult(bpm: Int, source: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            _error.value = "Bạn chưa đăng nhập nên không thể lưu kết quả."
            return
        }
        _error.value = null
        viewModelScope.launch {
            try {
                HeartRepository.saveHeartRate(uid, bpm, source)
                _saved.value = true
                _state.value = MeasureState()
                loadHistory()
            } catch (e: Exception) {
                e.printStackTrace()
                _error.value = saveErrorMessage(e)
            }
        }
    }

    private fun loadHistory() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                _history.value = HeartRepository.getRecentHeartRates(uid, 7)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    companion object {
        const val MEASURE_DURATION_MS = 20_000L
        private const val ESTIMATE_EVERY_MS = 500L
        private const val WARMUP_MS = 1_000L
    }
}
