package com.example.healthmate.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.util.Date

/** Một lần đo nhịp tim. [source] = "camera" (đo bằng camera) hoặc "manual" (tự nhập). */
data class HeartRateRecord(
    val bpm: Int,
    val source: String,
    val timestamp: Long
)

/** Tóm tắt lần dự đoán nguy cơ gần nhất (và lần trước đó để so sánh xu hướng). */
data class HeartCheckSummary(
    val probability: Float,
    val previousProbability: Float?,
    val systolic: Int,
    val diastolic: Int,
    val timestamp: Long,
    val age: Int? = null
)

/** Một lần đo huyết áp trong nhật ký. [pulse] có thể trống nếu máy đo không ghi mạch. */
data class BloodPressureRecord(
    val id: String,
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int?,
    val timestamp: Long
)

/** Một điểm trên biểu đồ xu hướng nguy cơ. */
data class RiskPoint(
    val probability: Float,
    val timestamp: Long
)

/** Câu báo lỗi dễ hiểu cho người dùng khi đọc/ghi Firestore thất bại. */
fun saveErrorMessage(e: Exception): String {
    val code = (e as? FirebaseFirestoreException)?.code
    return when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Không có quyền lưu dữ liệu (Firestore rules chưa cho phép). Hãy cập nhật rules trên Firebase Console."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Mất kết nối tới máy chủ. Kiểm tra mạng rồi thử lại."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại."
        else -> "Lưu thất bại: ${e.localizedMessage ?: "lỗi không xác định"}"
    }
}

/**
 * Đọc/ghi dữ liệu tim mạch trên Firestore:
 *  - users/{uid}/heart_rates  : các lần đo nhịp tim
 *  - users/{uid}/heart_checks : các lần dự đoán nguy cơ (ghi bởi HeartCheckViewModel)
 *  - users/{uid}/blood_pressure : nhật ký huyết áp
 */
object HeartRepository {

    private fun userDoc(uid: String) = Firebase.firestore.collection("users").document(uid)
    private fun heartRatesCol(uid: String) = userDoc(uid).collection("heart_rates")
    private fun heartChecksCol(uid: String) = userDoc(uid).collection("heart_checks")
    private fun bloodPressureCol(uid: String) = userDoc(uid).collection("blood_pressure")

    suspend fun saveHeartRate(uid: String, bpm: Int, source: String) {
        heartRatesCol(uid).add(
            hashMapOf(
                "bpm" to bpm,
                "source" to source,
                "timestamp" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun getRecentHeartRates(uid: String, limit: Long = 10): List<HeartRateRecord> =
        heartRatesCol(uid)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit)
            .get().await()
            .documents.mapNotNull { d ->
                val bpm = d.getLong("bpm")?.toInt() ?: return@mapNotNull null
                HeartRateRecord(
                    bpm = bpm,
                    source = d.getString("source") ?: "manual",
                    timestamp = d.getTimestamp("timestamp")?.toDate()?.time ?: System.currentTimeMillis()
                )
            }

    suspend fun getHeartCheckSummary(uid: String): HeartCheckSummary? {
        val docs = heartChecksCol(uid)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(2)
            .get().await()
            .documents
        val latest = docs.firstOrNull() ?: return null
        return HeartCheckSummary(
            probability = (latest.getDouble("probability") ?: return null).toFloat(),
            previousProbability = docs.getOrNull(1)?.getDouble("probability")?.toFloat(),
            systolic = (latest.getLong("systolic") ?: 0L).toInt(),
            diastolic = (latest.getLong("diastolic") ?: 0L).toInt(),
            timestamp = latest.getTimestamp("timestamp")?.toDate()?.time ?: System.currentTimeMillis(),
            age = latest.getLong("age")?.toInt()
        )
    }

    /* ── Nhật ký huyết áp ──────────────────────────────────────────── */

    suspend fun saveBloodPressure(uid: String, systolic: Int, diastolic: Int, pulse: Int?) {
        val data = hashMapOf<String, Any>(
            "systolic" to systolic,
            "diastolic" to diastolic,
            "timestamp" to FieldValue.serverTimestamp()
        )
        if (pulse != null) data["pulse"] = pulse
        bloodPressureCol(uid).add(data).await()
    }

    suspend fun deleteBloodPressure(uid: String, id: String) {
        bloodPressureCol(uid).document(id).delete().await()
    }

    /** Các lần đo từ [sinceMs] tới nay, mới nhất trước. */
    suspend fun getBloodPressures(uid: String, sinceMs: Long): List<BloodPressureRecord> =
        bloodPressureCol(uid)
            .whereGreaterThanOrEqualTo("timestamp", Timestamp(Date(sinceMs)))
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get().await()
            .documents.mapNotNull { d ->
                BloodPressureRecord(
                    id = d.id,
                    systolic = d.getLong("systolic")?.toInt() ?: return@mapNotNull null,
                    diastolic = d.getLong("diastolic")?.toInt() ?: return@mapNotNull null,
                    pulse = d.getLong("pulse")?.toInt(),
                    timestamp = d.getTimestamp("timestamp")?.toDate()?.time ?: System.currentTimeMillis()
                )
            }

    suspend fun getLatestBloodPressure(uid: String): BloodPressureRecord? =
        bloodPressureCol(uid)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(1)
            .get().await()
            .documents.firstOrNull()?.let { d ->
                BloodPressureRecord(
                    id = d.id,
                    systolic = d.getLong("systolic")?.toInt() ?: return@let null,
                    diastolic = d.getLong("diastolic")?.toInt() ?: return@let null,
                    pulse = d.getLong("pulse")?.toInt(),
                    timestamp = d.getTimestamp("timestamp")?.toDate()?.time ?: System.currentTimeMillis()
                )
            }

    /* ── Xu hướng nguy cơ ──────────────────────────────────────────── */

    /** Tối đa [limit] lần dự đoán gần nhất, xếp theo thời gian tăng dần (để vẽ biểu đồ). */
    suspend fun getRiskHistory(uid: String, limit: Long = 30): List<RiskPoint> =
        heartChecksCol(uid)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit)
            .get().await()
            .documents.mapNotNull { d ->
                RiskPoint(
                    probability = d.getDouble("probability")?.toFloat() ?: return@mapNotNull null,
                    timestamp = d.getTimestamp("timestamp")?.toDate()?.time ?: return@mapNotNull null
                )
            }
            .reversed()
}
