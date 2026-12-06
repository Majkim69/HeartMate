package com.example.healthmate.screens.heart

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.healthmate.ai.HeartPrediction
import com.example.healthmate.ai.HeartRiskLevel
import com.example.healthmate.ui.components.BubblyButton
import com.example.healthmate.ui.components.BubblyCard
import com.example.healthmate.ui.components.ChartSeries
import com.example.healthmate.ui.components.ChartThreshold
import com.example.healthmate.ui.components.TrendChart
import kotlin.math.roundToInt
import com.example.healthmate.ui.theme.AmberAccent
import com.example.healthmate.ui.theme.CardShadow
import com.example.healthmate.ui.theme.CoralAccent
import com.example.healthmate.ui.theme.CoralDark
import com.example.healthmate.ui.theme.MintGreen
import com.example.healthmate.ui.theme.MintGreenDark
import com.example.healthmate.ui.theme.OceanBlue
import com.example.healthmate.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun HeartRiskLevel.color(): Color = when (this) {
    HeartRiskLevel.LOW -> MintGreen
    HeartRiskLevel.MEDIUM -> AmberAccent
    HeartRiskLevel.HIGH -> CoralAccent
}

private fun HeartRiskLevel.label(): String = when (this) {
    HeartRiskLevel.LOW -> "Nguy cơ thấp"
    HeartRiskLevel.MEDIUM -> "Nguy cơ trung bình"
    HeartRiskLevel.HIGH -> "Nguy cơ cao"
}

@Composable
fun HeartCheckScreen(
    heightCm: Double,
    weightKg: Double,
    onBack: () -> Unit,
    viewModel: HeartCheckViewModel = viewModel()
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    LaunchedEffect(heightCm, weightKg) { viewModel.prefillBody(heightCm, weightKg) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(40.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
            }
            Text(
                "Sức khỏe tim mạch",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            "Dự đoán nguy cơ bệnh tim mạch bằng mô hình học máy chạy ngay trên điện thoại.",
            color = TextSecondary, fontSize = 14.sp
        )
        Spacer(Modifier.height(16.dp))

        result?.let {
            ResultCard(it)
            Spacer(Modifier.height(16.dp))
        }

        /* ── Thông tin cơ bản ─────────────────────────────────────── */
        SectionCard("Thông tin cơ bản") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OptionChip("Nam", form.isMale) { viewModel.updateForm { it.copy(isMale = true) } }
                OptionChip("Nữ", !form.isMale) { viewModel.updateForm { it.copy(isMale = false) } }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Tuổi", form.age, Modifier.weight(1f)) { v -> viewModel.updateForm { it.copy(age = v) } }
                NumberField("Cao (cm)", form.height, Modifier.weight(1f), decimal = true) { v -> viewModel.updateForm { it.copy(height = v) } }
                NumberField("Nặng (kg)", form.weight, Modifier.weight(1f), decimal = true) { v -> viewModel.updateForm { it.copy(weight = v) } }
            }
        }

        /* ── Chỉ số y tế ──────────────────────────────────────────── */
        SectionCard("Chỉ số y tế") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Tâm thu", form.systolic, Modifier.weight(1f)) { v -> viewModel.updateForm { it.copy(systolic = v) } }
                NumberField("Tâm trương", form.diastolic, Modifier.weight(1f)) { v -> viewModel.updateForm { it.copy(diastolic = v) } }
            }
            Text("Huyết áp (mmHg), ví dụ 120/80", color = TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            LevelSelector("Cholesterol", form.cholesterol) { v -> viewModel.updateForm { it.copy(cholesterol = v) } }
            Spacer(Modifier.height(6.dp))
            LevelSelector("Đường huyết", form.glucose) { v -> viewModel.updateForm { it.copy(glucose = v) } }
        }

        /* ── Lối sống ─────────────────────────────────────────────── */
        SectionCard("Lối sống") {
            ToggleRow("Hút thuốc", form.smoke) { v -> viewModel.updateForm { it.copy(smoke = v) } }
            ToggleRow("Uống rượu bia thường xuyên", form.alcohol) { v -> viewModel.updateForm { it.copy(alcohol = v) } }
            ToggleRow("Vận động thể chất đều đặn", form.active) { v -> viewModel.updateForm { it.copy(active = v) } }
        }

        error?.let {
            Text(it, color = CoralDark, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp))
        }

        Spacer(Modifier.height(8.dp))
        BubblyButton(
            text = "Dự đoán nguy cơ",
            onClick = { viewModel.predict() },
            modifier = Modifier.fillMaxWidth(),
            containerColor = CoralAccent,
            shadowColor = CoralDark,
            leadingIcon = Icons.Default.Favorite
        )

        if (history.size >= 2) {
            Spacer(Modifier.height(24.dp))
            RiskTrendCard(history)
        }

        if (history.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text("Lịch sử kiểm tra", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            history.take(10).forEach { r ->
                val level = com.example.healthmate.ai.HeartDiseasePredictor.levelOf(r.probability)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(10.dp).background(level.color(), MaterialTheme.shapes.small))
                    Spacer(Modifier.width(10.dp))
                    Text(fmt.format(Date(r.timestamp)), Modifier.weight(1f), fontSize = 14.sp)
                    Text("${r.systolic}/${r.diastolic}", color = TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.width(12.dp))
                    Text("${(r.probability * 100).toInt()}%", fontWeight = FontWeight.Bold, color = level.color())
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "⚠️ Kết quả chỉ mang tính tham khảo, không thay thế chẩn đoán của bác sĩ. " +
                "Mô hình MLP huấn luyện trên 70.000 hồ sơ bệnh nhân (Cardiovascular Disease Dataset).",
            color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp
        )
        Spacer(Modifier.height(32.dp))
    }
}

/** Biểu đồ nguy cơ (%) qua các lần kiểm tra, kèm so sánh lần đầu và lần gần nhất. */
@Composable
private fun RiskTrendCard(history: List<HeartCheckRecord>) {
    val chrono = history.reversed()   // history: mới nhất trước
    val first = chrono.first().probability
    val last = chrono.last().probability
    val diff = ((last - first) * 100).roundToInt()
    BubblyCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Xu hướng nguy cơ", fontWeight = FontWeight.Bold)
            Text(
                when {
                    diff <= -3 -> "Giảm ${-diff} điểm % so với lần đầu (${chrono.size} lần kiểm tra) — đang tiến bộ!"
                    diff >= 3 -> "Tăng $diff điểm % so với lần đầu (${chrono.size} lần kiểm tra) — cần chú ý."
                    else -> "Ổn định qua ${chrono.size} lần kiểm tra."
                },
                fontSize = 13.sp,
                color = when {
                    diff <= -3 -> MintGreenDark
                    diff >= 3 -> CoralDark
                    else -> TextSecondary
                }
            )
            Spacer(Modifier.height(12.dp))
            TrendChart(
                timestamps = chrono.map { it.timestamp },
                series = listOf(ChartSeries(chrono.map { it.probability * 100f }, CoralAccent)),
                yMin = 0f,
                yMax = 100f,
                thresholds = listOf(
                    ChartThreshold(60f, "cao 60%", CoralDark),
                    ChartThreshold(35f, "TB 35%", AmberAccent)
                )
            )
        }
    }
}

@Composable
private fun ResultCard(p: HeartPrediction) {
    val color = p.level.color()
    val animated by animateFloatAsState(p.probability, tween(900), label = "risk")
    BubblyCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(CardShadow, 135f, 270f, false, style = stroke)
                    drawArc(color, 135f, 270f * animated, false, style = stroke)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(animated * 100).toInt()}%", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = color)
                    Text("nguy cơ", color = TextSecondary, fontSize = 13.sp)
                }
            }
            Text(p.level.label(), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
            Spacer(Modifier.height(12.dp))
            if (p.riskFactors.isEmpty()) {
                Text("Các chỉ số của bạn đều tốt. Hãy duy trì lối sống lành mạnh! 💚", fontSize = 14.sp)
            } else {
                Text(
                    "Yếu tố cần lưu ý",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                p.riskFactors.forEach {
                    Text("• $it", fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    BubblyCard(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OceanBlue)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    decimal: Boolean = false,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.length <= 6 && v.all { it.isDigit() || (decimal && (it == '.' || it == ',')) }) onChange(v) },
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier
    )
}

@Composable
private fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = OceanBlue,
            selectedLabelColor = Color.White
        )
    )
}

@Composable
private fun LevelSelector(label: String, value: Int, onSelect: (Int) -> Unit) {
    Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(1 to "Bình thường", 2 to "Cao", 3 to "Rất cao").forEach { (lvl, text) ->
            OptionChip(text, value == lvl) { onSelect(lvl) }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), fontSize = 15.sp)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = MintGreen, checkedThumbColor = Color.White,
                checkedBorderColor = MintGreenDark)
        )
    }
}
