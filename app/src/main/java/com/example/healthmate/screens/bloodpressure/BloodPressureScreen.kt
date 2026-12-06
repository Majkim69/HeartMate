package com.example.healthmate.screens.bloodpressure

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.healthmate.ai.HeartMetrics
import com.example.healthmate.data.BloodPressureRecord
import com.example.healthmate.screens.heartrate.color
import com.example.healthmate.ui.components.BubblyButton
import com.example.healthmate.ui.components.BubblyCard
import com.example.healthmate.ui.components.ChartSeries
import com.example.healthmate.ui.components.ChartThreshold
import com.example.healthmate.ui.components.TrendChart
import com.example.healthmate.ui.theme.AmberAccent
import com.example.healthmate.ui.theme.CoralAccent
import com.example.healthmate.ui.theme.CoralDark
import com.example.healthmate.ui.theme.MintGreen
import com.example.healthmate.ui.theme.MintGreenDark
import com.example.healthmate.ui.theme.OceanBlue
import com.example.healthmate.ui.theme.OceanBlueDark
import com.example.healthmate.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BloodPressureScreen(
    onBack: () -> Unit,
    viewModel: BloodPressureViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<BloodPressureRecord?>(null) }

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
            Text("Nhật ký huyết áp", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(16.dp))

        /* ── Trung bình ───────────────────────────────────────────── */
        AverageCard(state)
        Spacer(Modifier.height(16.dp))

        /* ── Biểu đồ ──────────────────────────────────────────────── */
        BubblyCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Biểu đồ", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    RangeChip("7 ngày", state.rangeDays == 7) { viewModel.setRange(7) }
                    Spacer(Modifier.width(8.dp))
                    RangeChip("30 ngày", state.rangeDays == 30) { viewModel.setRange(30) }
                }
                Spacer(Modifier.height(12.dp))
                val chrono = state.records.reversed()
                val maxSys = chrono.maxOfOrNull { it.systolic } ?: 140
                TrendChart(
                    timestamps = chrono.map { it.timestamp },
                    series = listOf(
                        ChartSeries(chrono.map { it.systolic.toFloat() }, CoralAccent),
                        ChartSeries(chrono.map { it.diastolic.toFloat() }, OceanBlue)
                    ),
                    yMin = 40f,
                    yMax = maxOf(180, ((maxSys + 19) / 20) * 20).toFloat(),
                    thresholds = listOf(
                        ChartThreshold(130f, "130", AmberAccent),
                        ChartThreshold(80f, "80", AmberAccent)
                    ),
                    emptyText = if (state.isLoading) "Đang tải…" else "Chưa có lần đo nào trong ${state.rangeDays} ngày"
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(CoralAccent, "Tâm thu")
                    Spacer(Modifier.width(16.dp))
                    LegendDot(OceanBlue, "Tâm trương")
                    Spacer(Modifier.width(16.dp))
                    LegendDot(AmberAccent, "Ngưỡng 130/80")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        BubblyButton(
            text = "Thêm lần đo",
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth(),
            containerColor = CoralAccent,
            shadowColor = CoralDark,
            leadingIcon = Icons.Default.Add
        )

        state.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = CoralDark, fontSize = 13.sp)
        }

        /* ── Danh sách ────────────────────────────────────────────── */
        if (state.records.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text("Các lần đo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
            state.records.forEach { r ->
                val label = HeartMetrics.bloodPressure(r.systolic, r.diastolic)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(label.level.color()))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${r.systolic}/${r.diastolic} mmHg" + (r.pulse?.let { " · $it bpm" } ?: ""),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${fmt.format(Date(r.timestamp))} · ${label.text}",
                            fontSize = 12.sp, color = label.level.color()
                        )
                    }
                    IconButton(onClick = { toDelete = r }) {
                        Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = TextSecondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Mẹo: đo vào cùng giờ mỗi ngày (sáng trước khi ăn và uống thuốc, tối trước khi ngủ), " +
                "ngồi nghỉ 5 phút, tay đặt ngang tim. Phân loại theo AHA/ACC 2017, chỉ để tham khảo.",
            color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp
        )
        Spacer(Modifier.height(32.dp))
    }

    if (showAdd) {
        AddDialog(
            saving = state.isSaving,
            onDismiss = { showAdd = false },
            onSave = { s, d, p -> if (viewModel.add(s, d, p)) showAdd = false }
        )
    }

    toDelete?.let { r ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Xóa lần đo?") },
            text = { Text("${r.systolic}/${r.diastolic} mmHg sẽ bị xóa khỏi nhật ký.") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(r); toDelete = null }) { Text("Xóa", color = CoralDark) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Hủy") } }
        )
    }

    state.crisisAlert?.let { (s, d) ->
        AlertDialog(
            onDismissRequest = viewModel::dismissAlert,
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = CoralAccent) },
            title = { Text("Huyết áp rất cao: $s/$d", fontWeight = FontWeight.Bold) },
            text = { Text(HeartMetrics.bloodPressureAdvice(s, d)) },
            confirmButton = { TextButton(onClick = viewModel::dismissAlert) { Text("Tôi đã hiểu") } }
        )
    }
}

@Composable
private fun AverageCard(state: BloodPressureUiState) {
    val avg = state.average
    BubblyCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Trung bình ${state.rangeDays} ngày", color = TextSecondary, fontSize = 13.sp)
            if (avg == null) {
                Text("--/-- mmHg", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("Hãy thêm lần đo đầu tiên.", fontSize = 13.sp, color = TextSecondary)
            } else {
                val label = HeartMetrics.bloodPressure(avg.first, avg.second)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${avg.first}/${avg.second}",
                        fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = label.level.color()
                    )
                    Text(" mmHg", color = TextSecondary, modifier = Modifier.padding(bottom = 6.dp))
                    Spacer(Modifier.weight(1f))
                    Text("${state.records.size} lần đo", color = TextSecondary, fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 6.dp))
                }
                Text(label.text, fontWeight = FontWeight.Bold, color = label.level.color())
                Spacer(Modifier.height(4.dp))
                Text(HeartMetrics.bloodPressureAdvice(avg.first, avg.second), fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun RangeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) OceanBlue else Color.Transparent)
    ) {
        Text(text, color = if (selected) Color.White else TextSecondary, fontSize = 13.sp)
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(text, fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
private fun AddDialog(
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int?) -> Unit
) {
    var sys by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var pulse by remember { mutableStateOf("") }
    val s = sys.toIntOrNull()
    val d = dia.toIntOrNull()
    val p = pulse.toIntOrNull()
    val pulseOk = pulse.isEmpty() || p != null
    val valid = s != null && d != null && pulseOk && BloodPressureViewModel.isValid(s, d, p)

    fun digits(v: String) = v.length <= 3 && v.all { it.isDigit() }

    Dialog(onDismissRequest = onDismiss) {
        BubblyCard(cornerRadius = 24.dp) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Thêm lần đo huyết áp", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = sys, onValueChange = { if (digits(it)) sys = it },
                        label = { Text("Tâm thu") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dia, onValueChange = { if (digits(it)) dia = it },
                        label = { Text("Tâm trương") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pulse, onValueChange = { if (digits(it)) pulse = it },
                    label = { Text("Mạch (không bắt buộc)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (s != null && d != null) {
                    Spacer(Modifier.height(8.dp))
                    if (valid) {
                        val label = HeartMetrics.bloodPressure(s, d)
                        Text(label.text, color = label.level.color(), fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            "Kiểm tra lại: tâm thu 60–260, tâm trương 30–160 và tâm thu lớn hơn tâm trương; mạch 30–220.",
                            color = CoralDark, fontSize = 12.sp, textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                BubblyButton(
                    text = if (saving) "Đang lưu…" else "Lưu",
                    onClick = { if (s != null && d != null) onSave(s, d, p) },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MintGreen,
                    shadowColor = MintGreenDark,
                    fontSize = 16.sp,
                    enabled = valid && !saving
                )
            }
        }
    }
}
