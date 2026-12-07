package com.example.healthmate.ai

import kotlin.math.roundToInt

/* ═══════════════════════════════════════════════════════════════════════
 *  GỢI Ý LUYỆN TẬP THEO TÌNH TRẠNG TIM MẠCH
 * ═══════════════════════════════════════════════════════════════════════
 *  Kết hợp kết quả mô hình dự đoán nguy cơ (MLP), huyết áp và nhịp tim
 *  lúc nghỉ để:
 *   1. Xác định mức an toàn khi tập (được tập những cường độ nào)
 *   2. Tính vùng nhịp tim mục tiêu theo công thức Karvonen
 *   3. Tính số phút tập trong tuần theo khuyến cáo WHO/AHA
 *      (≥150 phút cường độ vừa, 1 phút cường độ mạnh = 2 phút vừa)
 *  Chỉ mang tính tham khảo, không thay thế chỉ định của bác sĩ.
 * ═══════════════════════════════════════════════════════════════════════ */

/** Cường độ bài tập. Mã 1/2/3 trùng với "difficulty" trong ExerciseRepository. */
enum class Intensity(val code: Int, val label: String) {
    LIGHT(1, "Nhẹ"),
    MODERATE(2, "Vừa"),
    VIGOROUS(3, "Mạnh");

    companion object {
        fun fromCode(code: Int): Intensity = entries.firstOrNull { it.code == code } ?: MODERATE
    }
}

/** Dữ liệu tim mạch gần nhất của người dùng (null = chưa đo). */
data class HeartProfile(
    val age: Int? = null,
    val restingHeartRate: Int? = null,
    val systolic: Int? = null,
    val diastolic: Int? = null,
    /** Xác suất nguy cơ từ mô hình, 0..1. */
    val riskProbability: Float? = null
) {
    val hasAnyData: Boolean
        get() = restingHeartRate != null || systolic != null || riskProbability != null
}

/** Mức cho phép tập, từ thoải mái tới tạm ngừng. */
enum class SafetyLevel {
    /** Được tập mọi cường độ. */
    OPEN,
    /** Nên tập nhẹ → vừa, tránh cường độ mạnh. */
    CAUTION,
    /** Chỉ nên tập nhẹ. */
    LIGHT_ONLY,
    /** Tạm ngừng tập, cần nghỉ ngơi / đi khám. */
    BLOCKED
}

data class SafetyAdvice(
    val level: SafetyLevel,
    val title: String,
    val message: String,
    /** Các lý do dẫn tới mức này (để hiển thị cho người dùng). */
    val reasons: List<String>
)

/** Mức độ phù hợp của một bài tập với người dùng hiện tại. */
enum class Suitability { RECOMMENDED, OK, AVOID }

data class HeartRateZone(val minBpm: Int, val maxBpm: Int)

object HeartExercisePlanner {

    const val WEEKLY_GOAL_MIN = 150
    const val DEFAULT_AGE = 30
    const val DEFAULT_RESTING_HR = 70

    /* ── 1. Mức an toàn ─────────────────────────────────────────────── */

    fun safety(p: HeartProfile): SafetyAdvice {
        val sys = p.systolic
        val dia = p.diastolic
        val risk = p.riskProbability
        val hr = p.restingHeartRate

        // Tạm ngừng: huyết áp nghỉ rất cao hoặc nhịp tim nghỉ quá nhanh
        val blocked = buildList {
            if (sys != null && dia != null && (sys >= 180 || dia >= 110)) add("Huyết áp gần nhất $sys/$dia mmHg")
            if (hr != null && hr > 120) add("Nhịp tim lúc nghỉ $hr bpm")
        }
        if (blocked.isNotEmpty()) return SafetyAdvice(
            SafetyLevel.BLOCKED,
            "Tạm ngừng tập hôm nay",
            "Chỉ số tim mạch đang ở mức không an toàn để vận động. Hãy ngồi nghỉ, đo lại sau 15–30 phút; " +
                    "nếu vẫn cao hoặc có đau ngực, khó thở, chóng mặt — hãy đi khám ngay.",
            blocked
        )

        val lightOnly = buildList {
            if (sys != null && dia != null && (sys >= 160 || dia >= 100)) add("Huyết áp $sys/$dia mmHg")
            if (risk != null && risk >= 0.60f) add("Nguy cơ tim mạch cao (${pct(risk)})")
            if (hr != null && hr > 100) add("Nhịp tim lúc nghỉ $hr bpm")
        }
        if (lightOnly.isNotEmpty()) return SafetyAdvice(
            SafetyLevel.LIGHT_ONLY,
            "Ưu tiên bài tập nhẹ",
            "Đi bộ, kéo giãn, yoga nhẹ nhàng là lựa chọn an toàn. Tránh bài nặng, nín thở khi gắng sức. " +
                    "Nên hỏi ý kiến bác sĩ trước khi tăng cường độ.",
            lightOnly
        )

        val caution = buildList {
            if (sys != null && dia != null && (sys >= 130 || dia >= 80)) add("Huyết áp $sys/$dia mmHg")
            if (risk != null && risk >= 0.35f) add("Nguy cơ tim mạch trung bình (${pct(risk)})")
        }
        if (caution.isNotEmpty()) return SafetyAdvice(
            SafetyLevel.CAUTION,
            "Tập cường độ vừa phải",
            "Bài cardio vừa sức (đi bộ nhanh, đạp xe, bơi) giúp hạ huyết áp và tăng sức bền tim. " +
                    "Tạm tránh HIIT và bài quá nặng cho tới khi chỉ số ổn định.",
            caution
        )

        return if (p.hasAnyData) SafetyAdvice(
            SafetyLevel.OPEN,
            "Tim mạch ổn định — tập thoải mái",
            "Duy trì ≥150 phút cường độ vừa mỗi tuần, có thể xen kẽ bài cường độ mạnh để nâng sức bền.",
            emptyList()
        ) else SafetyAdvice(
            SafetyLevel.CAUTION,
            "Chưa có chỉ số tim mạch",
            "Hãy đo nhịp tim, ghi huyết áp và dự đoán nguy cơ để nhận gợi ý chính xác. " +
                    "Trong lúc chờ, nên bắt đầu với bài nhẹ và vừa.",
            emptyList()
        )
    }

    fun suitability(intensity: Intensity, level: SafetyLevel): Suitability = when (level) {
        SafetyLevel.OPEN ->
            if (intensity == Intensity.MODERATE) Suitability.RECOMMENDED else Suitability.OK
        SafetyLevel.CAUTION -> when (intensity) {
            Intensity.VIGOROUS -> Suitability.AVOID
            Intensity.MODERATE -> Suitability.RECOMMENDED
            Intensity.LIGHT -> Suitability.OK
        }
        SafetyLevel.LIGHT_ONLY ->
            if (intensity == Intensity.LIGHT) Suitability.RECOMMENDED else Suitability.AVOID
        SafetyLevel.BLOCKED -> Suitability.AVOID
    }

    /** Các cường độ được dùng khi tạo kế hoạch tập tự động. */
    fun allowedIntensities(level: SafetyLevel): Set<Intensity> = when (level) {
        SafetyLevel.OPEN -> Intensity.entries.toSet()
        SafetyLevel.CAUTION -> setOf(Intensity.LIGHT, Intensity.MODERATE)
        SafetyLevel.LIGHT_ONLY -> setOf(Intensity.LIGHT)
        SafetyLevel.BLOCKED -> emptySet()
    }

    /** Mục tiêu calo cho một buổi tập do thuật toán di truyền tạo. */
    fun sessionCalorieTarget(level: SafetyLevel): Int = when (level) {
        SafetyLevel.OPEN -> 500
        SafetyLevel.CAUTION -> 380
        SafetyLevel.LIGHT_ONLY -> 300   // 3 bài nhẹ ≈ 60 phút
        SafetyLevel.BLOCKED -> 0
    }

    /* ── 2. Vùng nhịp tim (Karvonen) ────────────────────────────────── */

    fun maxHeartRate(age: Int): Int = 220 - age

    /**
     * Nhịp tim mục tiêu = nhịp nghỉ + %HRR × (nhịp tối đa − nhịp nghỉ).
     * %HRR (heart rate reserve): nhẹ 30–40 %, vừa 40–60 %, mạnh 60–80 %.
     */
    fun targetZone(intensity: Intensity, age: Int?, restingHr: Int?): HeartRateZone {
        val a = (age ?: DEFAULT_AGE).coerceIn(10, 100)
        val rest = (restingHr ?: DEFAULT_RESTING_HR).coerceIn(35, 120)
        val reserve = (maxHeartRate(a) - rest).coerceAtLeast(20)
        val (lo, hi) = when (intensity) {
            Intensity.LIGHT -> 0.30 to 0.40
            Intensity.MODERATE -> 0.40 to 0.60
            Intensity.VIGOROUS -> 0.60 to 0.80
        }
        return HeartRateZone(
            (rest + lo * reserve).roundToInt(),
            (rest + hi * reserve).roundToInt()
        )
    }

    /* ── 3. Phút tập trong tuần (WHO/AHA) ───────────────────────────── */

    /** Phút "quy đổi cường độ vừa": bài mạnh tính gấp đôi, bài nhẹ tính một nửa. */
    fun creditedMinutes(intensity: Intensity, minutes: Int): Int = when (intensity) {
        Intensity.LIGHT -> minutes / 2
        Intensity.MODERATE -> minutes
        Intensity.VIGOROUS -> minutes * 2
    }

    /**
     * Phút quy đổi của từng ngày trong tuần hiện tại (Thứ 2 → Chủ nhật).
     * @param sessions (thời điểm ms, cường độ, số phút)
     * @param weekStartMs 00:00 thứ Hai đầu tuần
     */
    fun weeklyMinutesByDay(
        sessions: List<Triple<Long, Intensity, Int>>,
        weekStartMs: Long
    ): List<Int> {
        val day = 24L * 60 * 60 * 1000
        val result = IntArray(7)
        sessions.forEach { (t, intensity, min) ->
            val idx = ((t - weekStartMs) / day).toInt()
            if (t >= weekStartMs && idx in 0..6) result[idx] += creditedMinutes(intensity, min)
        }
        return result.toList()
    }

    private fun pct(p: Float) = "${(p * 100).roundToInt()}%"
}
