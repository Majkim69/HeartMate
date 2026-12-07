package com.example.healthmate.ai

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/** Thông tin người dùng nhập để dự đoán nguy cơ bệnh tim mạch. */
data class HeartInput(
    val age: Int,
    val isMale: Boolean,
    val heightCm: Double,
    val weightKg: Double,
    val systolic: Int,          // ap_hi — huyết áp tâm thu
    val diastolic: Int,         // ap_lo — huyết áp tâm trương
    val cholesterol: Int,       // 1 bình thường, 2 cao, 3 rất cao
    val glucose: Int,           // 1 bình thường, 2 cao, 3 rất cao
    val smoke: Boolean,
    val alcohol: Boolean,
    val active: Boolean
) {
    val bmi: Double get() = weightKg / ((heightCm / 100.0) * (heightCm / 100.0))
}

enum class HeartRiskLevel { LOW, MEDIUM, HIGH }

data class HeartPrediction(
    /** Xác suất mắc bệnh tim mạch (0..1) do mô hình MLP dự đoán. */
    val probability: Float,
    val level: HeartRiskLevel,
    /** Các yếu tố nguy cơ phát hiện được, kèm lời khuyên. */
    val riskFactors: List<String>
)

/**
 * Dự đoán nguy cơ bệnh tim mạch bằng mô hình MLP (TFLite) huấn luyện trên bộ
 * Cardiovascular Disease Dataset (70 000 mẫu) — xem `ml/heart_disease_prediction.ipynb`.
 *
 * Đầu vào (12 đặc trưng, đúng thứ tự lúc huấn luyện):
 *   age, gender, height, weight, bmi, ap_hi, ap_lo, cholesterol, gluc, smoke, alco, active
 * Chuẩn hoá z-score bằng mean/std xuất từ notebook. Đầu ra: sigmoid [1, 1].
 */
class HeartDiseasePredictor(context: Context) {

    private var interpreter: Interpreter? = try {
        Interpreter(loadModelFile(context))
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }

    // Tham số StandardScaler sinh ra từ notebook (ml/export/heart_model_meta.json)
    private val mean = floatArrayOf(
        53.273472f, 1.349532f, 164.448256f, 74.108643f, 27.437488f, 126.641107f, 81.288637f, 1.367817f, 1.226628f, 0.088341f, 0.054034f, 0.802131f
    )
    private val std = floatArrayOf(
        6.759229f, 0.476822f, 7.864086f, 14.210414f, 5.167606f, 16.620777f, 9.391825f, 0.680901f, 0.572529f, 0.283790f, 0.226084f, 0.398393f
    )

    val isReady: Boolean get() = interpreter != null

    private fun loadModelFile(context: Context): MappedByteBuffer {
        val fd = context.assets.openFd(MODEL_FILE)
        return FileInputStream(fd.fileDescriptor).channel.use { channel ->
            channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        }
    }

    fun buildFeatures(input: HeartInput): FloatArray = floatArrayOf(
        input.age.toFloat(),
        if (input.isMale) 2f else 1f,
        input.heightCm.toFloat(),
        input.weightKg.toFloat(),
        input.bmi.toFloat(),
        input.systolic.toFloat(),
        input.diastolic.toFloat(),
        input.cholesterol.toFloat(),
        input.glucose.toFloat(),
        if (input.smoke) 1f else 0f,
        if (input.alcohol) 1f else 0f,
        if (input.active) 1f else 0f
    )

    /** @return null nếu không tải được mô hình. */
    fun predict(input: HeartInput): HeartPrediction? {
        val interp = interpreter ?: return null
        val raw = buildFeatures(input)
        val scaled = FloatArray(raw.size) { i -> (raw[i] - mean[i]) / std[i] }
        val output = Array(1) { FloatArray(1) }
        interp.run(arrayOf(scaled), output)
        val p = output[0][0].coerceIn(0f, 1f)
        return HeartPrediction(p, levelOf(p), explainRiskFactors(input))
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }

    companion object {
        const val MODEL_FILE = "heart_disease_model.tflite"

        fun levelOf(p: Float): HeartRiskLevel = when {
            p < 0.35f -> HeartRiskLevel.LOW
            p < 0.60f -> HeartRiskLevel.MEDIUM
            else -> HeartRiskLevel.HIGH
        }

        /**
         * Giải thích kết quả bằng luật y khoa (theo ngưỡng của WHO / AHA) — bổ sung cho
         * mô hình học máy vốn là "hộp đen", giúp người dùng biết cần cải thiện gì.
         */
        fun explainRiskFactors(i: HeartInput): List<String> = buildList {
            when {
                i.systolic >= 140 || i.diastolic >= 90 ->
                    add("Huyết áp cao (${i.systolic}/${i.diastolic} mmHg) — nên giảm muối và khám bác sĩ.")
                i.systolic >= 130 || i.diastolic >= 80 ->
                    add("Huyết áp hơi cao (${i.systolic}/${i.diastolic} mmHg) — theo dõi thường xuyên.")
            }
            when (i.cholesterol) {
                3 -> add("Cholesterol rất cao — hạn chế mỡ động vật, đồ chiên rán.")
                2 -> add("Cholesterol cao — tăng rau xanh, chất xơ.")
            }
            if (i.glucose >= 2) add("Đường huyết cao — hạn chế đồ ngọt, kiểm tra tiểu đường.")
            val bmi = i.bmi
            when {
                bmi >= 30 -> add("Béo phì (BMI %.1f) — giảm cân giúp giảm đáng kể nguy cơ tim mạch.".format(bmi))
                bmi >= 25 -> add("Thừa cân (BMI %.1f) — duy trì vận động và ăn uống hợp lý.".format(bmi))
            }
            if (i.smoke) add("Hút thuốc — bỏ thuốc là cách hiệu quả nhất để bảo vệ tim.")
            if (i.alcohol) add("Uống rượu bia — nên hạn chế.")
            if (!i.active) add("Ít vận động — nên tập thể dục ít nhất 150 phút/tuần.")
            if (i.age >= 55) add("Tuổi ${i.age} — nên khám tim mạch định kỳ hằng năm.")
        }
    }
}
