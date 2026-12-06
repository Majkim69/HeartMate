package com.example.healthmate.ai

import kotlin.math.roundToInt

/**
 * Ước lượng nhịp tim từ tín hiệu PPG (photoplethysmography) của camera.
 *
 * Nguyên lý: đặt ngón tay che camera, bật đèn flash. Mỗi nhịp tim, lượng máu ở
 * đầu ngón tay tăng lên làm ảnh tối đi một chút. Độ sáng kênh đỏ trung bình của
 * mỗi khung hình vì vậy dao động theo nhịp tim.
 *
 * Các bước xử lý:
 *  1. Lưu mẫu (thời gian, độ sáng đỏ) trong cửa sổ trượt [windowMs].
 *  2. Khử xu hướng: trừ trung bình trượt ~3 s (loại bỏ thay đổi chậm do lực ấn, ánh sáng).
 *  3. Đảo dấu (máu nhiều → tối hơn) và làm mượt bằng trung bình trượt ngắn.
 *  4. Nội suy về lưới đều 50 Hz, tính tự tương quan chuẩn hoá với độ trễ 0,3–1,5 s.
 *  5. Chu kỳ = độ trễ của đỉnh tự tương quan (nội suy parabol);
 *     nhịp tim = 60 000 / chu kỳ. Đỉnh thấp hơn [MIN_CONFIDENCE] ⇒ tín hiệu không đủ tin cậy.
 *     Tự tương quan dùng cả dạng sóng nên không bị "sóng dội" (dicrotic notch) đếm thành nhịp riêng.
 *
 * Lớp này là Kotlin thuần (không phụ thuộc Android) để có thể kiểm thử đơn vị.
 */
class PpgProcessor(private val windowMs: Long = 12_000L) {

    private val times = ArrayDeque<Long>()
    private val values = ArrayDeque<Double>()

    fun reset() {
        times.clear()
        values.clear()
    }

    /** Thời lượng tín hiệu hiện có (ms). */
    val durationMs: Long
        get() = if (times.size < 2) 0L else times.last() - times.first()

    fun addSample(timestampMs: Long, redMean: Double) {
        if (times.isNotEmpty() && timestampMs <= times.last()) return
        times.addLast(timestampMs)
        values.addLast(redMean)
        while (times.isNotEmpty() && timestampMs - times.first() > windowMs) {
            times.removeFirst()
            values.removeFirst()
        }
    }

    /** Tín hiệu đã lọc (khử xu hướng, đảo dấu, làm mượt), cùng độ dài với số mẫu. */
    fun filteredSignal(): DoubleArray {
        val n = values.size
        if (n < 5) return DoubleArray(0)
        val t = times.toLongArray()
        val v = values.toDoubleArray()

        // 2. Khử xu hướng bằng trung bình trượt ±DETREND_HALF_MS
        val detrended = DoubleArray(n)
        var lo = 0
        var hi = 0
        var sum = 0.0
        for (i in 0 until n) {
            while (hi < n && t[hi] - t[i] <= DETREND_HALF_MS) { sum += v[hi]; hi++ }
            while (t[i] - t[lo] > DETREND_HALF_MS) { sum -= v[lo]; lo++ }
            detrended[i] = -(v[i] - sum / (hi - lo))   // 3. đảo dấu
        }

        // 3. Làm mượt: trung bình trượt 5 mẫu (~0,17 s ở 30 fps)
        val smooth = DoubleArray(n)
        for (i in 0 until n) {
            var s = 0.0
            var c = 0
            for (j in (i - 2).coerceAtLeast(0)..(i + 2).coerceAtMost(n - 1)) { s += detrended[j]; c++ }
            smooth[i] = s / c
        }
        return smooth
    }

    /**
     * Nhịp tim ước lượng (nhịp/phút) bằng tự tương quan, hoặc null nếu tín hiệu
     * chưa đủ dài hoặc không có tính tuần hoàn rõ (ngón tay cử động, nhiễu).
     */
    fun estimateBpm(): Int? = estimate()?.first

    /** Độ tin cậy 0..1 của lần ước lượng gần nhất (đỉnh tự tương quan chuẩn hoá). */
    fun confidence(): Double = estimate()?.second ?: 0.0

    private fun estimate(): Pair<Int, Double>? {
        if (durationMs < MIN_DURATION_MS) return null
        val y = filteredSignal()
        if (y.size < 10) return null
        val t = times.toLongArray()

        // Nội suy tuyến tính về lưới đều RESAMPLE_MS (camera không cho khung hình đều nhau)
        val t0 = t.first()
        val m = ((t.last() - t0) / RESAMPLE_MS).toInt() + 1
        val u = DoubleArray(m)
        var j = 0
        for (k in 0 until m) {
            val tk = t0 + k * RESAMPLE_MS
            while (j < t.size - 2 && t[j + 1] < tk) j++
            val span = (t[j + 1] - t[j]).toDouble()
            val a = if (span > 0) ((tk - t[j]) / span).coerceIn(0.0, 1.0) else 0.0
            u[k] = y[j] + a * (y[j + 1] - y[j])
        }
        val mean = u.average()
        for (k in 0 until m) u[k] -= mean
        val energy = u.sumOf { it * it } / m
        if (energy < 1e-12) return null

        // Tự tương quan chuẩn hoá trên dải chu kỳ hợp lệ (40–200 nhịp/phút)
        val minLag = (MIN_INTERVAL_MS / RESAMPLE_MS).toInt()
        val maxLag = (MAX_INTERVAL_MS / RESAMPLE_MS).toInt().coerceAtMost(m / 2)
        if (maxLag <= minLag + 2) return null
        val r = DoubleArray(maxLag + 2)
        for (lag in (minLag - 1)..(maxLag + 1)) {
            var s = 0.0
            for (i in 0 until m - lag) s += u[i] * u[i + lag]
            r[lag] = s / (m - lag) / energy
        }

        // Các đỉnh cục bộ; chọn đỉnh có độ trễ nhỏ nhất đạt ≥ 85% đỉnh cao nhất
        // (tránh nhầm sang bội số chu kỳ, tức một nửa nhịp tim thật)
        val peaks = (minLag..maxLag).filter { r[it] > r[it - 1] && r[it] >= r[it + 1] }
        val best = peaks.maxOfOrNull { r[it] } ?: return null
        if (best < MIN_CONFIDENCE) return null
        val lag = peaks.first { r[it] >= 0.85 * best }

        // Nội suy parabol quanh đỉnh để có độ trễ lẻ
        val denom = r[lag - 1] - 2 * r[lag] + r[lag + 1]
        val delta = if (denom < 0) (0.5 * (r[lag - 1] - r[lag + 1]) / denom).coerceIn(-0.5, 0.5) else 0.0
        val periodMs = (lag + delta) * RESAMPLE_MS
        val bpm = (60_000.0 / periodMs).roundToInt()
        return if (bpm in MIN_BPM..MAX_BPM) bpm to r[lag].coerceIn(0.0, 1.0) else null
    }

    /** [points] giá trị gần nhất của tín hiệu đã lọc, chuẩn hoá về -1..1 để vẽ sóng. */
    fun waveform(points: Int = 90): List<Float> {
        val y = filteredSignal()
        if (y.isEmpty()) return emptyList()
        val recent = y.takeLast(points)
        val maxAbs = recent.maxOf { kotlin.math.abs(it) }.takeIf { it > 1e-9 } ?: return recent.map { 0f }
        return recent.map { (it / maxAbs).toFloat() }
    }

    companion object {
        const val MIN_BPM = 40
        const val MAX_BPM = 200
        const val MIN_INTERVAL_MS = 300L     // 200 nhịp/phút
        const val MAX_INTERVAL_MS = 1500L    // 40 nhịp/phút
        const val MIN_DURATION_MS = 5_000L
        private const val DETREND_HALF_MS = 1_500L
        private const val RESAMPLE_MS = 20L          // lưới 50 Hz cho tự tương quan
        private const val MIN_CONFIDENCE = 0.35

        /**
         * Kiểm tra ngón tay có che kín camera không: khi có đèn flash xuyên qua
         * ngón tay, ảnh gần như toàn màu đỏ (đỏ sáng, xanh lá rất tối).
         */
        fun isFingerCovering(redMean: Double, greenMean: Double): Boolean =
            redMean > 90.0 && redMean > greenMean * 2.0
    }
}
