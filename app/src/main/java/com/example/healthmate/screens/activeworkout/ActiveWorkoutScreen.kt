package com.example.healthmate.screens.activeworkout

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healthmate.R
import com.example.healthmate.screens.activeworkout.ActiveWorkoutViewModel.Companion.formatTime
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
import com.example.healthmate.ui.theme.OceanBlueLight
import com.example.healthmate.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

/** Thời gian tập tối thiểu để được lưu kết quả. */
private const val MIN_SAVE_SECONDS = 60

private val viLocale = Locale.forLanguageTag("vi-VN")
private fun Double.fmt1(): String = String.format(viLocale, "%.1f", this)

/** Tách emoji cuối tên bài tập: "Yoga thư giãn 🧘" → ("Yoga thư giãn", "🧘"). */
private fun splitEmoji(name: String): Pair<String, String> {
    val trimmed = name.trim()
    val last = trimmed.substringAfterLast(' ', "")
    return if (last.isNotEmpty() && last.none { it.isLetterOrDigit() })
        trimmed.substringBeforeLast(' ').trim() to last
    else trimmed to "🏃"
}

@Composable
fun ActiveWorkoutScreen(
    viewModel: ActiveWorkoutViewModel,
    onBack: () -> Unit,
    onWorkoutComplete: (exerciseName: String, calories: Int) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val (title, emoji) = remember { splitEmoji(viewModel.getExerciseName()) }

    var showSummary by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    /* Giữ màn hình sáng khi đang tập */
    val view = LocalView.current
    val running = state.status == WorkoutStatus.RUNNING
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    /* Hết giờ → tự mở bảng tổng kết */
    LaunchedEffect(state.status) {
        if (state.status == WorkoutStatus.DONE) showSummary = true
    }

    /* Nút Back: hỏi lại nếu đang có buổi tập dở */
    val requestExit = {
        if (state.isStarted && state.elapsedSec > 0) {
            viewModel.pause()
            showExitConfirm = true
        } else onBack()
    }
    BackHandler(onBack = requestExit)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(44.dp))

        /* ── Thanh tiêu đề ─────────────────────────────────────────── */
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = requestExit) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.active_workout_back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$title $emoji",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Mục tiêu ${state.totalSec / 60} phút · ${state.targetCalories} kcal",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        StatusPill(state.status)
        Spacer(Modifier.height(20.dp))

        /* ── Vòng tiến độ: thời gian còn lại ───────────────────────── */
        ProgressRing(state = state, emoji = emoji)

        Spacer(Modifier.height(24.dp))

        /* ── Thời gian tập & calo song song ────────────────────────── */
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                icon = "⏱️",
                label = "Thời gian tập",
                value = formatTime(state.elapsedSec),
                target = "/ ${formatTime(state.totalSec)}",
                progress = state.progress,
                color = OceanBlue
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                icon = "🔥",
                label = "Calo đã đốt",
                value = "${state.caloriesBurned.roundToInt()}",
                target = "/ ${state.targetCalories} kcal",
                progress = state.progress,
                color = CoralAccent
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Tốc độ đốt ≈ ${state.kcalPerMin.fmt1()} kcal/phút · " +
                    "Hoàn thành ${(state.progress * 100).toInt()}%",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.weight(1f, fill = false))
        Spacer(Modifier.height(28.dp))

        /* ── Nút điều khiển ────────────────────────────────────────── */
        when (state.status) {
            WorkoutStatus.READY -> BubblyButton(
                text = "Bắt đầu tập ▶️",
                onClick = { viewModel.start() },
                modifier = Modifier.fillMaxWidth(),
                containerColor = MintGreen,
                shadowColor = MintGreenDark,
                fontSize = 20.sp
            )

            WorkoutStatus.DONE -> BubblyButton(
                text = "Xem tổng kết & lưu 🏆",
                onClick = { showSummary = true },
                modifier = Modifier.fillMaxWidth(),
                containerColor = MintGreen,
                shadowColor = MintGreenDark
            )

            else -> Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BubblyButton(
                    text = if (running) stringResource(R.string.active_workout_pause)
                    else stringResource(R.string.active_workout_resume),
                    onClick = { viewModel.togglePause() },
                    modifier = Modifier.weight(1f),
                    containerColor = if (running) OceanBlue else MintGreen,
                    shadowColor = if (running) OceanBlueDark else MintGreenDark,
                    fontSize = 16.sp
                )
                BubblyButton(
                    text = "Kết thúc ⏹️",
                    onClick = {
                        viewModel.finishWorkout()
                        showSummary = true
                    },
                    modifier = Modifier.weight(1f),
                    containerColor = CoralAccent,
                    shadowColor = CoralDark,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(Modifier.height(32.dp))
    }

    /* ── Bảng tổng kết buổi tập ────────────────────────────────────── */
    if (showSummary) {
        val canSave = state.elapsedSec >= MIN_SAVE_SECONDS
        WorkoutDialog(onDismiss = { showSummary = false }) {
            Text(if (state.status == WorkoutStatus.DONE) "🏆" else emoji, fontSize = 48.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                if (state.status == WorkoutStatus.DONE) "Hoàn thành mục tiêu!" else "Tổng kết buổi tập",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryValue(Modifier.weight(1f), formatTime(state.elapsedSec), "thời gian", OceanBlue)
                SummaryValue(Modifier.weight(1f), "${state.caloriesBurned.roundToInt()}", "kcal", CoralAccent)
                SummaryValue(Modifier.weight(1f), "${(state.progress * 100).toInt()}%", "mục tiêu", MintGreenDark)
            }
            if (!canSave) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Cần tập tối thiểu 1 phút để lưu kết quả.",
                    color = CoralDark,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(20.dp))
            BubblyButton(
                text = "Lưu kết quả ✅",
                onClick = {
                    showSummary = false
                    onWorkoutComplete(viewModel.getExerciseName(), viewModel.getActualCalories())
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = MintGreen,
                shadowColor = MintGreenDark,
                fontSize = 16.sp,
                enabled = canSave
            )
            if (state.status != WorkoutStatus.DONE) {
                Spacer(Modifier.height(10.dp))
                BubblyButton(
                    text = "Tập tiếp",
                    onClick = {
                        showSummary = false
                        viewModel.start()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = OceanBlue,
                    shadowColor = OceanBlueDark,
                    fontSize = 16.sp
                )
            }
        }
    }

    /* ── Xác nhận thoát khi đang tập dở ────────────────────────────── */
    if (showExitConfirm) {
        WorkoutDialog(onDismiss = { showExitConfirm = false }) {
            Text("⚠️", fontSize = 44.sp)
            Spacer(Modifier.height(8.dp))
            Text("Thoát buổi tập?", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "Bạn đã tập ${formatTime(state.elapsedSec)} và đốt " +
                        "${state.caloriesBurned.roundToInt()} kcal. Thoát ngay sẽ không lưu kết quả này.",
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                color = TextSecondary
            )
            Spacer(Modifier.height(20.dp))
            BubblyButton(
                text = "Ở lại tập tiếp",
                onClick = {
                    showExitConfirm = false
                    viewModel.start()
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = MintGreen,
                shadowColor = MintGreenDark,
                fontSize = 16.sp
            )
            Spacer(Modifier.height(10.dp))
            BubblyButton(
                text = "Thoát không lưu",
                onClick = {
                    showExitConfirm = false
                    viewModel.finishWorkout()
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = CoralAccent,
                shadowColor = CoralDark,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun StatusPill(status: WorkoutStatus) {
    val (text, color) = when (status) {
        WorkoutStatus.READY -> "Sẵn sàng" to TextSecondary
        WorkoutStatus.RUNNING -> "Đang tập" to MintGreenDark
        WorkoutStatus.PAUSED -> "Tạm dừng" to AmberAccent
        WorkoutStatus.DONE -> "Đã hoàn thành" to OceanBlue
    }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "dot"
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .alpha(if (status == WorkoutStatus.RUNNING) dotAlpha else 1f)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun ProgressRing(state: WorkoutUiState, emoji: String) {
    val animated by animateFloatAsState(state.progress, tween(400), label = "ring")
    Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
            val inset = 9.dp.toPx()
            val arcSize = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(CardShadow, -90f, 360f, false, topLeft, arcSize, style = stroke)
            drawArc(
                brush = Brush.sweepGradient(listOf(MintGreen, OceanBlueLight, OceanBlue, MintGreen)),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 30.sp)
            Text(
                text = formatTime(state.remainingSec),
                fontSize = 48.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text("còn lại", fontSize = 14.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier,
    icon: String,
    label: String,
    value: String,
    target: String,
    progress: Float,
    color: Color
) {
    BubblyCard(modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 16.sp)
                Spacer(Modifier.width(6.dp))
                Text(label, fontSize = 13.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(6.dp))
            Text(value, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = color)
            Text(target, fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = color,
                trackColor = color.copy(alpha = 0.15f),
                drawStopIndicator = {}
            )
        }
    }
}

@Composable
private fun SummaryValue(modifier: Modifier, value: String, label: String, color: Color) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
private fun WorkoutDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        BubblyCard(cornerRadius = 28.dp, shadowHeight = 6.dp) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) { content() }
        }
    }
}
