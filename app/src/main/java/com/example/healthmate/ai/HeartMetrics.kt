package com.example.healthmate.ai

/** Mức độ để chọn màu hiển thị: tốt / cần chú ý / nguy hiểm. */
enum class MetricLevel { GOOD, WARNING, DANGER }

data class MetricLabel(val text: String, val level: MetricLevel)

/**
 * Phân loại các chỉ số tim mạch theo khuyến cáo AHA/ACC 2017 (huyết áp)
 * và ngưỡng nhịp tim lúc nghỉ thông dụng cho người trưởng thành.
 */
object HeartMetrics {

    /** Phân loại huyết áp (mmHg). */
    fun bloodPressure(systolic: Int, diastolic: Int): MetricLabel = when {
        systolic >= 180 || diastolic >= 120 -> MetricLabel("Khủng hoảng tăng huyết áp", MetricLevel.DANGER)
        systolic >= 140 || diastolic >= 90 -> MetricLabel("Tăng huyết áp độ 2", MetricLevel.DANGER)
        systolic >= 130 || diastolic >= 80 -> MetricLabel("Tăng huyết áp độ 1", MetricLevel.WARNING)
        systolic >= 120 -> MetricLabel("Huyết áp hơi cao", MetricLevel.WARNING)
        systolic < 90 || diastolic < 60 -> MetricLabel("Huyết áp thấp", MetricLevel.WARNING)
        else -> MetricLabel("Bình thường", MetricLevel.GOOD)
    }

    /** Phân loại nhịp tim lúc nghỉ (nhịp/phút). */
    fun restingHeartRate(bpm: Int): MetricLabel = when {
        bpm < 40 -> MetricLabel("Rất chậm", MetricLevel.DANGER)
        bpm < 60 -> MetricLabel("Chậm", MetricLevel.WARNING)
        bpm <= 100 -> MetricLabel("Bình thường", MetricLevel.GOOD)
        bpm <= 120 -> MetricLabel("Nhanh", MetricLevel.WARNING)
        else -> MetricLabel("Rất nhanh", MetricLevel.DANGER)
    }

    /** Lời khuyên ngắn kèm theo kết quả đo nhịp tim. */
    fun heartRateAdvice(bpm: Int): String = when {
        bpm < 40 -> "Nhịp tim rất chậm. Nếu kèm chóng mặt, mệt lả, hãy đi khám ngay."
        bpm < 60 -> "Nhịp hơi chậm — thường gặp ở người hay tập thể thao. Nếu thấy mệt, chóng mặt hãy hỏi bác sĩ."
        bpm <= 100 -> "Nhịp tim lúc nghỉ trong giới hạn bình thường (60–100 nhịp/phút)."
        bpm <= 120 -> "Nhịp hơi nhanh. Hãy ngồi nghỉ 5 phút, thở đều rồi đo lại."
        else -> "Nhịp tim rất nhanh khi nghỉ. Nếu kèm hồi hộp, khó thở, đau ngực hãy đi khám ngay."
    }

    /** Ngưỡng khủng hoảng tăng huyết áp — cần cảnh báo ngay. */
    fun isHypertensiveCrisis(systolic: Int, diastolic: Int): Boolean =
        systolic >= 180 || diastolic >= 120

    /** Lời khuyên ngắn kèm theo một lần đo huyết áp. */
    fun bloodPressureAdvice(systolic: Int, diastolic: Int): String = when {
        isHypertensiveCrisis(systolic, diastolic) ->
            "Huyết áp ở mức nguy hiểm. Ngồi nghỉ 5 phút rồi đo lại; nếu vẫn ≥180/120 hoặc kèm đau ngực, " +
                "khó thở, yếu tay chân, nói khó — gọi 115 hoặc đến cơ sở y tế ngay."
        systolic >= 140 || diastolic >= 90 ->
            "Huyết áp cao độ 2. Nên đi khám để được tư vấn điều trị, giảm muối và theo dõi mỗi ngày."
        systolic >= 130 || diastolic >= 80 ->
            "Huyết áp cao độ 1. Giảm muối, tập thể dục đều, hạn chế rượu bia và theo dõi thường xuyên."
        systolic >= 120 ->
            "Huyết áp hơi cao. Điều chỉnh ăn uống, vận động để tránh tiến triển thành tăng huyết áp."
        systolic < 90 || diastolic < 60 ->
            "Huyết áp thấp. Uống đủ nước, đứng dậy từ từ; nếu hay chóng mặt, ngất hãy đi khám."
        else -> "Huyết áp bình thường. Tiếp tục duy trì lối sống lành mạnh."
    }

    /**
     * Huyết áp trung bình của các lần đo (làm tròn), null nếu không có lần nào.
     * Bác sĩ thường dựa trên trung bình nhiều lần đo hơn là một lần lẻ.
     */
    fun averageBloodPressure(readings: List<Pair<Int, Int>>): Pair<Int, Int>? {
        if (readings.isEmpty()) return null
        val sys = readings.sumOf { it.first }.toDouble() / readings.size
        val dia = readings.sumOf { it.second }.toDouble() / readings.size
        return Math.round(sys).toInt() to Math.round(dia).toInt()
    }
}
