package com.example.healthmate.screens.heart

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.healthmate.ai.HeartDiseasePredictor
import com.example.healthmate.ai.HeartInput
import com.example.healthmate.ai.HeartPrediction
import com.example.healthmate.data.await
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Trạng thái biểu mẫu nhập liệu (lưu dạng String cho TextField). */
data class HeartForm(
    val age: String = "",
    val isMale: Boolean = true,
    val height: String = "",
    val weight: String = "",
    val systolic: String = "120",
    val diastolic: String = "80",
    val cholesterol: Int = 1,
    val glucose: Int = 1,
    val smoke: Boolean = false,
    val alcohol: Boolean = false,
    val active: Boolean = true
)

data class HeartCheckRecord(
    val probability: Float,
    val systolic: Int,
    val diastolic: Int,
    val timestamp: Long
)

class HeartCheckViewModel(application: Application) : AndroidViewModel(application) {

    private val predictor = HeartDiseasePredictor(application)

    private val _form = MutableStateFlow(HeartForm())
    val form: StateFlow<HeartForm> = _form.asStateFlow()

    private val _result = MutableStateFlow<HeartPrediction?>(null)
    val result: StateFlow<HeartPrediction?> = _result.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _history = MutableStateFlow<List<HeartCheckRecord>>(emptyList())
    val history: StateFlow<List<HeartCheckRecord>> = _history.asStateFlow()

    private var prefilled = false

    init {
        loadHistory()
    }

    fun updateForm(transform: (HeartForm) -> HeartForm) {
        _form.update(transform)
        _error.value = null
    }

    /** Điền sẵn chiều cao / cân nặng từ hồ sơ người dùng (chỉ một lần). */
    fun prefillBody(heightCm: Double, weightKg: Double) {
        if (prefilled || heightCm <= 0 || weightKg <= 0) return
        prefilled = true
        _form.update {
            it.copy(
                height = if (it.height.isBlank()) "%.0f".format(heightCm) else it.height,
                weight = if (it.weight.isBlank()) "%.1f".format(weightKg) else it.weight
            )
        }
    }

    /** Kiểm tra dữ liệu, chạy mô hình, lưu kết quả lên Firestore. */
    fun predict() {
        val f = _form.value
        val age = f.age.toIntOrNull()
        val height = f.height.replace(',', '.').toDoubleOrNull()
        val weight = f.weight.replace(',', '.').toDoubleOrNull()
        val sys = f.systolic.toIntOrNull()
        val dia = f.diastolic.toIntOrNull()

        val err = when {
            age == null || age !in 18..100 -> "Tuổi phải từ 18 đến 100."
            height == null || height !in 120.0..220.0 -> "Chiều cao phải từ 120 đến 220 cm."
            weight == null || weight !in 30.0..200.0 -> "Cân nặng phải từ 30 đến 200 kg."
            sys == null || sys !in 70..250 -> "Huyết áp tâm thu phải từ 70 đến 250 mmHg."
            dia == null || dia !in 40..150 -> "Huyết áp tâm trương phải từ 40 đến 150 mmHg."
            sys!! <= dia!! -> "Huyết áp tâm thu phải lớn hơn tâm trương."
            else -> null
        }
        if (err != null) {
            _error.value = err
            return
        }

        val input = HeartInput(
            age = age!!, isMale = f.isMale, heightCm = height!!, weightKg = weight!!,
            systolic = sys!!, diastolic = dia!!, cholesterol = f.cholesterol, glucose = f.glucose,
            smoke = f.smoke, alcohol = f.alcohol, active = f.active
        )
        val prediction = predictor.predict(input)
        if (prediction == null) {
            _error.value = "Không tải được mô hình dự đoán."
            return
        }
        _result.value = prediction
        saveCheck(input, prediction)
    }

    fun clearResult() {
        _result.value = null
    }

    /* ── Firestore: users/{uid}/heart_checks ─────────────────────────── */

    private fun checksCol(uid: String) =
        Firebase.firestore.collection("users").document(uid).collection("heart_checks")

    private fun saveCheck(input: HeartInput, prediction: HeartPrediction) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                val data = hashMapOf(
                    "age" to input.age,
                    "gender" to if (input.isMale) 2 else 1,
                    "heightCm" to input.heightCm,
                    "weightKg" to input.weightKg,
                    "systolic" to input.systolic,
                    "diastolic" to input.diastolic,
                    "cholesterol" to input.cholesterol,
                    "glucose" to input.glucose,
                    "smoke" to input.smoke,
                    "alcohol" to input.alcohol,
                    "active" to input.active,
                    "probability" to prediction.probability.toDouble(),
                    "riskLevel" to prediction.level.name,
                    "timestamp" to FieldValue.serverTimestamp()
                )
                checksCol(uid).add(data).await()
                loadHistory()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun loadHistory() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                val docs = checksCol(uid)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(30)   // đủ cho biểu đồ xu hướng
                    .get().await().documents
                _history.value = docs.map { d ->
                    HeartCheckRecord(
                        probability = (d.getDouble("probability") ?: 0.0).toFloat(),
                        systolic = (d.getLong("systolic") ?: 0L).toInt(),
                        diastolic = (d.getLong("diastolic") ?: 0L).toInt(),
                        timestamp = d.getTimestamp("timestamp")?.toDate()?.time
                            ?: System.currentTimeMillis()
                    )
                }
                // Điền lại biểu mẫu từ lần kiểm tra gần nhất (tuổi, giới tính, thói quen…)
                docs.firstOrNull()?.let { d ->
                    if (_form.value.age.isBlank()) {
                        _form.update {
                            it.copy(
                                age = d.getLong("age")?.toString() ?: it.age,
                                isMale = (d.getLong("gender") ?: 2L) == 2L,
                                cholesterol = (d.getLong("cholesterol") ?: 1L).toInt(),
                                glucose = (d.getLong("glucose") ?: 1L).toInt(),
                                smoke = d.getBoolean("smoke") ?: false,
                                alcohol = d.getBoolean("alcohol") ?: false,
                                active = d.getBoolean("active") ?: true
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        predictor.close()
    }
}
