package com.example.healthmate.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.healthmate.ai.HeartDiseasePredictor
import com.example.healthmate.ai.HeartMetrics
import com.example.healthmate.ai.HeartRiskLevel
import com.example.healthmate.data.BloodPressureRecord
import com.example.healthmate.data.HeartCheckSummary
import com.example.healthmate.data.HeartRateRecord
import com.example.healthmate.screens.heartrate.color
import com.example.healthmate.ui.components.BubblyCard
import com.example.healthmate.ui.theme.AmberAccent
import com.example.healthmate.ui.theme.CoralAccent
import com.example.healthmate.ui.theme.CoralDark
import com.example.healthmate.ui.theme.MintGreenDark
import com.example.healthmate.ui.theme.OceanBlue
import com.example.healthmate.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Thẻ trung tâm của trang chủ: tóm tắt nguy cơ tim mạch (mô hình ML), huyết áp và
 * nhịp tim gần nhất, kèm lối tắt tới màn đo / ghi chép.
 */
@Composable
fun HeartHealthCard(
    summary: HeartCheckSummary?,
    lastBloodPressure: BloodPressureRecord?,
    lastHeartRate: HeartRateRecord?,
    onOpenHeartCheck: () -> Unit,
    onOpenBloodPressure: () -> Unit,
    onOpenHeartRate: () -> Unit
) {
    BubblyCard(
        modifier = Modifier.fillMaxWidth(),
        shadowColor = CoralDark.copy(alpha = 0.35f),
        cornerRadius = 20.dp,
        shadowHeight = 5.dp
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.MonitorHeart, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sức khỏe tim mạch", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))

            /* ── Nguy cơ (ML) ─────────────────────────────────────── */
            RiskRow(summary, onOpenHeartCheck)
            Spacer(Modifier.height(12.dp))

            /* ── Huyết áp & nhịp tim ──────────────────────────────── */
            // Lấy huyết áp mới nhất giữa nhật ký và lần dự đoán gần nhất
            val bp: Pair<Int, Int>? = when {
                lastBloodPressure != null && (summary == null || lastBloodPressure.timestamp >= summary.timestamp) ->
                    lastBloodPressure.systolic to lastBloodPressure.diastolic
                summary != null && summary.systolic > 0 -> summary.systolic to summary.diastolic
                else -> null
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val bpLabel = bp?.let { HeartMetrics.bloodPressure(it.first, it.second) }
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.MonitorHeart,
                    title = "Huyết áp",
                    value = bp?.let { "${it.first}/${it.second}" } ?: "Ghi ngay",
                    caption = bpLabel?.text ?: "Chưa có dữ liệu",
                    color = bpLabel?.level?.color() ?: OceanBlue,
                    onClick = onOpenBloodPressure
                )
                val hrLabel = lastHeartRate?.let { HeartMetrics.restingHeartRate(it.bpm) }
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Favorite,
                    title = "Nhịp tim",
                    value = lastHeartRate?.let { "${it.bpm} bpm" } ?: "Đo ngay",
                    caption = hrLabel?.text ?: "Đo bằng camera",
                    color = hrLabel?.level?.color() ?: OceanBlue,
                    onClick = onOpenHeartRate
                )
            }
        }
    }
}

@Composable
private fun RiskRow(summary: HeartCheckSummary?, onClick: () -> Unit) {
    val level = summary?.let { HeartDiseasePredictor.levelOf(it.probability) }
    val color = when (level) {
        HeartRiskLevel.LOW -> MintGreenDark
        HeartRiskLevel.MEDIUM -> AmberAccent
        HeartRiskLevel.HIGH -> CoralAccent
        null -> OceanBlue
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(30.dp)).background(color),
            contentAlignment = Alignment.Center
        ) {
            Text(
                summary?.let { "${(it.probability * 100).roundToInt()}%" } ?: "?",
                color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                when (level) {
                    HeartRiskLevel.LOW -> "Nguy cơ tim mạch thấp"
                    HeartRiskLevel.MEDIUM -> "Nguy cơ tim mạch trung bình"
                    HeartRiskLevel.HIGH -> "Nguy cơ tim mạch cao"
                    null -> "Chưa đánh giá nguy cơ"
                },
                fontWeight = FontWeight.Bold, color = color
            )
            Text(
                if (summary == null) "Chạm để dự đoán bằng mô hình học máy (≈1 phút)"
                else trendText(summary),
                fontSize = 12.sp, color = TextSecondary, lineHeight = 16.sp
            )
        }
    }
}

private fun trendText(s: HeartCheckSummary): String {
    val prev = s.previousProbability ?: return "Chạm để kiểm tra lại và xem xu hướng"
    val diff = ((s.probability - prev) * 100).roundToInt()
    return when {
        diff <= -1 -> "▼ Giảm ${-diff} điểm % so với lần trước"
        diff >= 1 -> "▲ Tăng $diff điểm % so với lần trước"
        else -> "Không đổi so với lần trước"
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    caption: String,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(title, fontSize = 12.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(4.dp))
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(caption, fontSize = 12.sp, color = color, maxLines = 1)
    }
}
