package com.example.healthmate.screens.heartrate

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.healthmate.ai.HeartMetrics
import com.example.healthmate.ai.MetricLevel
import com.example.healthmate.ui.components.BubblyButton
import com.example.healthmate.ui.components.BubblyCard
import com.example.healthmate.ui.theme.AmberAccent
import com.example.healthmate.ui.theme.CardShadow
import com.example.healthmate.ui.theme.CoralAccent
import com.example.healthmate.ui.theme.CoralDark
import com.example.healthmate.ui.theme.MintGreen
import com.example.healthmate.ui.theme.MintGreenDark
import com.example.healthmate.ui.theme.OceanBlue
import com.example.healthmate.ui.theme.OceanBlueDark
import com.example.healthmate.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun MetricLevel.color(): Color = when (this) {
    MetricLevel.GOOD -> MintGreenDark
    MetricLevel.WARNING -> AmberAccent
    MetricLevel.DANGER -> CoralAccent
}

@Composable
fun HeartRateScreen(
    onBack: () -> Unit,
    viewModel: HeartRateViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val saveError by viewModel.error.collectAsStateWithLifecycle()

    var hasCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCamera = granted
        permissionDenied = !granted
        if (granted) viewModel.startMeasuring()
    }

    val measuring = state.phase == MeasurePhase.WAITING_FINGER || state.phase == MeasurePhase.MEASURING

    /* Camera + đèn flash chỉ bật khi đang đo */
    PpgCamera(
        active = measuring && hasCamera,
        onFrame = viewModel::onFrame,
        onNoFlash = viewModel::onNoFlash
    )

    /* Giữ màn hình sáng khi đang đo */
    val view = LocalView.current
    DisposableEffect(measuring) {
        view.keepScreenOn = measuring
        onDispose { view.keepScreenOn = false }
    }

    /* Lưu xong → quay về trang chủ */
    LaunchedEffect(saved) {
        if (saved) {
            delay(400)
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(40.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                viewModel.cancel()
                onBack()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
            }
            Text("Đo nhịp tim", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        }

        Spacer(Modifier.height(24.dp))
        PulseHeart(state)
        Spacer(Modifier.height(16.dp))

        Text(
            text = instructionFor(state, permissionDenied),
            textAlign = TextAlign.Center,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            color = if (state.phase == MeasurePhase.FAILED || permissionDenied) CoralDark else TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(Modifier.height(16.dp))
        WaveformCard(state.waveform, active = measuring || state.phase == MeasurePhase.DONE)

        /* ── Kết quả ──────────────────────────────────────────────── */
        if (state.phase == MeasurePhase.DONE && state.resultBpm != null) {
            Spacer(Modifier.height(16.dp))
            ResultCard(state.resultBpm!!)
        }

        saveError?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = CoralDark, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(24.dp))

        /* ── Nút điều khiển ───────────────────────────────────────── */
        when (state.phase) {
            MeasurePhase.IDLE, MeasurePhase.FAILED -> {
                BubblyButton(
                    text = if (state.phase == MeasurePhase.FAILED) "Đo lại" else "Bắt đầu đo",
                    onClick = {
                        if (hasCamera) viewModel.startMeasuring()
                        else permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CoralAccent,
                    shadowColor = CoralDark,
                    leadingIcon = Icons.Default.Favorite
                )
                Spacer(Modifier.height(12.dp))
                BubblyButton(
                    text = "Nhập thủ công",
                    onClick = { showManual = true },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = OceanBlue,
                    shadowColor = OceanBlueDark,
                    fontSize = 16.sp
                )
            }

            MeasurePhase.WAITING_FINGER, MeasurePhase.MEASURING -> BubblyButton(
                text = "Hủy",
                onClick = { viewModel.cancel() },
                modifier = Modifier.fillMaxWidth(),
                containerColor = TextSecondary,
                shadowColor = Color.DarkGray,
                fontSize = 16.sp
            )

            MeasurePhase.DONE -> {
                BubblyButton(
                    text = "Lưu kết quả",
                    onClick = { state.resultBpm?.let { viewModel.saveResult(it, "camera") } },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MintGreen,
                    shadowColor = MintGreenDark
                )
                Spacer(Modifier.height(12.dp))
                BubblyButton(
                    text = "Đo lại",
                    onClick = { viewModel.startMeasuring() },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = OceanBlue,
                    shadowColor = OceanBlueDark,
                    fontSize = 16.sp
                )
            }
        }

        /* ── Lịch sử ──────────────────────────────────────────────── */
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(28.dp))
            Text(
                "Các lần đo gần đây",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
            history.forEach { r ->
                val label = HeartMetrics.restingHeartRate(r.bpm)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(label.level.color()))
                    Spacer(Modifier.width(10.dp))
                    Text(fmt.format(Date(r.timestamp)), Modifier.weight(1f), fontSize = 14.sp)
                    Text(
                        if (r.source == "camera") "camera" else "tự nhập",
                        color = TextSecondary, fontSize = 12.sp
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("${r.bpm} bpm", fontWeight = FontWeight.Bold, color = label.level.color())
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Đo bằng camera chỉ mang tính tham khảo, độ chính xác phụ thuộc cách đặt ngón tay và ánh sáng. " +
                "Không dùng để chẩn đoán bệnh.",
            color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp
        )
        Spacer(Modifier.height(32.dp))
    }

    if (showManual) {
        ManualEntryDialog(
            onDismiss = { showManual = false },
            onSave = { bpm ->
                showManual = false
                viewModel.saveResult(bpm, "manual")
            }
        )
    }
}

private fun instructionFor(state: MeasureState, permissionDenied: Boolean): String = when {
    permissionDenied -> "Cần quyền camera để đo nhịp tim. Bạn có thể cấp quyền trong Cài đặt, hoặc nhập thủ công."
    state.noFlash && state.phase != MeasurePhase.IDLE ->
        "Máy không có đèn flash — hãy đo ở nơi thật sáng, đặt ngón tay che kín camera sau."
    else -> when (state.phase) {
        MeasurePhase.IDLE -> "Ngồi yên, đặt nhẹ đầu ngón trỏ che kín camera sau và đèn flash, giữ yên khoảng 20 giây."
        MeasurePhase.WAITING_FINGER -> "Đặt đầu ngón tay che kín camera sau và đèn flash…"
        MeasurePhase.MEASURING -> "Đang đo — giữ yên ngón tay, không ấn quá mạnh."
        MeasurePhase.DONE -> "Đo xong! Bạn có thể lưu kết quả."
        MeasurePhase.FAILED -> "Không đo được do tín hiệu nhiễu. Giữ yên ngón tay, ấn nhẹ hơn và thử lại."
    }
}

@Composable
private fun PulseHeart(state: MeasureState) {
    val progress by animateFloatAsState(state.progress, tween(300), label = "progress")

    // Nhịp đập của trái tim theo nhịp đo được (mặc định 60 nhịp/phút)
    var beat by remember { mutableStateOf(false) }
    val active = state.phase == MeasurePhase.MEASURING || state.phase == MeasurePhase.DONE
    LaunchedEffect(active, state.liveBpm) {
        val period = 60_000L / (state.liveBpm ?: 60)
        while (active) {
            beat = true; delay(120)
            beat = false; delay((period - 120).coerceAtLeast(150))
        }
    }
    val scale by animateFloatAsState(if (beat) 1.12f else 1f, tween(120), label = "beat")

    Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            drawArc(CardShadow, -90f, 360f, false, style = stroke)
            drawArc(CoralAccent, -90f, 360f * progress, false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Favorite,
                contentDescription = null,
                tint = CoralAccent,
                modifier = Modifier.size(56.dp).scale(scale)
            )
            Text(
                text = state.liveBpm?.toString() ?: "--",
                fontSize = 48.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text("nhịp/phút", fontSize = 13.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun WaveformCard(points: List<Float>, active: Boolean) {
    BubblyCard(modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(90.dp).padding(12.dp), contentAlignment = Alignment.Center) {
            if (points.size < 2 || !active) {
                Text("Sóng nhịp tim sẽ hiện ở đây khi đo", color = TextSecondary, fontSize = 13.sp)
            } else {
                Canvas(Modifier.fillMaxSize()) {
                    val stepX = size.width / (points.size - 1)
                    val midY = size.height / 2
                    val path = Path()
                    points.forEachIndexed { i, v ->
                        val p = Offset(i * stepX, midY - v * midY * 0.9f)
                        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                    }
                    drawPath(path, CoralAccent, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
    }
}

@Composable
private fun ResultCard(bpm: Int) {
    val label = HeartMetrics.restingHeartRate(bpm)
    BubblyCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$bpm bpm", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = label.level.color())
                Spacer(Modifier.width(12.dp))
                Text(label.text, fontWeight = FontWeight.Bold, color = label.level.color())
            }
            Spacer(Modifier.height(6.dp))
            Text(HeartMetrics.heartRateAdvice(bpm), fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun ManualEntryDialog(onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    val bpm = text.toIntOrNull()
    val valid = bpm != null && bpm in 30..220
    Dialog(onDismissRequest = onDismiss) {
        BubblyCard(cornerRadius = 24.dp) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nhập nhịp tim", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Từ máy đo huyết áp, đồng hồ thông minh, hoặc tự bắt mạch cổ tay 30 giây rồi nhân 2.",
                    fontSize = 13.sp, color = TextSecondary, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { v -> if (v.length <= 3 && v.all { it.isDigit() }) text = v },
                    label = { Text("Nhịp/phút") },
                    singleLine = true,
                    isError = text.isNotEmpty() && !valid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (text.isNotEmpty() && !valid) {
                    Text("Nhịp tim phải từ 30 đến 220.", color = CoralDark, fontSize = 12.sp)
                }
                Spacer(Modifier.height(16.dp))
                BubblyButton(
                    text = "Lưu",
                    onClick = { bpm?.let(onSave) },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MintGreen,
                    shadowColor = MintGreenDark,
                    fontSize = 16.sp,
                    enabled = valid
                )
            }
        }
    }
}
