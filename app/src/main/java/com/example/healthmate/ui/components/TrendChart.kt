package com.example.healthmate.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.example.healthmate.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Một đường trên biểu đồ: giá trị tại từng mốc thời gian. */
data class ChartSeries(val values: List<Float>, val color: Color)

/** Đường ngưỡng nằm ngang (nét đứt) kèm nhãn, ví dụ 130 mmHg. */
data class ChartThreshold(val value: Float, val label: String, val color: Color)

/**
 * Biểu đồ đường đơn giản theo thời gian (vẽ bằng Canvas, không cần thư viện ngoài).
 * Trục X theo thời gian thật nên các lần đo thưa/dày hiện đúng khoảng cách.
 *
 * @param timestamps mốc thời gian (ms) dùng chung cho mọi [series], tăng dần
 */
@Composable
fun TrendChart(
    timestamps: List<Long>,
    series: List<ChartSeries>,
    yMin: Float,
    yMax: Float,
    modifier: Modifier = Modifier,
    thresholds: List<ChartThreshold> = emptyList(),
    height: Dp = 180.dp,
    emptyText: String = "Chưa có dữ liệu"
) {
    if (timestamps.isEmpty()) {
        Box(modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
            Text(emptyText, color = TextSecondary)
        }
        return
    }

    val dateFmt = SimpleDateFormat("dd/MM", Locale.getDefault())
    val labelColor = TextSecondary.toArgb()

    Canvas(modifier.fillMaxWidth().height(height)) {
        val leftPad = 36.dp.toPx()
        val bottomPad = 20.dp.toPx()
        val topPad = 8.dp.toPx()
        val rightPad = 8.dp.toPx()
        val w = size.width - leftPad - rightPad
        val h = size.height - topPad - bottomPad

        val t0 = timestamps.first()
        val t1 = timestamps.last()
        val span = (t1 - t0).coerceAtLeast(1L).toFloat()
        fun x(t: Long) = if (timestamps.size == 1) leftPad + w / 2 else leftPad + (t - t0) / span * w
        fun y(v: Float) = topPad + (1f - ((v - yMin) / (yMax - yMin)).coerceIn(0f, 1f)) * h

        val textPaint = android.graphics.Paint().apply {
            color = labelColor
            textSize = 10.dp.toPx()
            isAntiAlias = true
        }

        // Lưới ngang + nhãn trục Y (4 khoảng)
        for (i in 0..4) {
            val v = yMin + (yMax - yMin) * i / 4f
            val yy = y(v)
            drawLine(Color.LightGray.copy(alpha = 0.4f), Offset(leftPad, yy), Offset(leftPad + w, yy), 1f)
            drawContext.canvas.nativeCanvas.drawText(
                v.toInt().toString(), 0f, yy + textPaint.textSize / 3, textPaint
            )
        }

        // Ngưỡng
        thresholds.forEach { th ->
            val yy = y(th.value)
            drawLine(
                th.color, Offset(leftPad, yy), Offset(leftPad + w, yy), 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
            val p = android.graphics.Paint(textPaint).apply { color = th.color.toArgb() }
            drawContext.canvas.nativeCanvas.drawText(
                th.label, leftPad + w - p.measureText(th.label), yy - 4.dp.toPx(), p
            )
        }

        // Các đường dữ liệu
        series.forEach { s ->
            val path = Path()
            s.values.forEachIndexed { i, v ->
                val p = Offset(x(timestamps[i]), y(v))
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            if (s.values.size > 1) {
                drawPath(path, s.color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }
            s.values.forEachIndexed { i, v ->
                drawCircle(s.color, 4.dp.toPx(), Offset(x(timestamps[i]), y(v)))
                drawCircle(Color.White, 2.dp.toPx(), Offset(x(timestamps[i]), y(v)))
            }
        }

        // Nhãn ngày đầu / cuối trên trục X
        val baseY = size.height - 4.dp.toPx()
        val first = dateFmt.format(Date(t0))
        drawContext.canvas.nativeCanvas.drawText(first, leftPad, baseY, textPaint)
        if (timestamps.size > 1) {
            val last = dateFmt.format(Date(t1))
            drawContext.canvas.nativeCanvas.drawText(
                last, leftPad + w - textPaint.measureText(last), baseY, textPaint
            )
        }
    }
}
