package com.example.healthmate.screens.workout

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.healthmate.R
import com.example.healthmate.ai.HeartExercisePlanner
import com.example.healthmate.ai.HeartProfile
import com.example.healthmate.ai.Intensity
import com.example.healthmate.ai.SafetyAdvice
import com.example.healthmate.ai.SafetyLevel
import com.example.healthmate.ai.Suitability
import com.example.healthmate.ai.WorkoutPlan
import com.example.healthmate.data.ExerciseGuides
import com.example.healthmate.data.ExerciseRepository
import com.example.healthmate.data.model.ExerciseItem
import com.example.healthmate.data.model.WorkoutHistoryEntry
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar

/** Bài tập đang được chọn để xem chi tiết / bắt đầu. */
private data class Selected(
    val id: String,
    val name: String,
    val durationMin: Int,
    val calories: Int,
    val intensity: Intensity
)

/* ── Màu & icon theo cường độ / mức an toàn ───────────────────────── */

private fun Intensity.color(): Color = when (this) {
    Intensity.LIGHT -> MintGreenDark
    Intensity.MODERATE -> OceanBlue
    Intensity.VIGOROUS -> CoralAccent
}

private fun SafetyLevel.color(): Color = when (this) {
    SafetyLevel.OPEN -> MintGreenDark
    SafetyLevel.CAUTION -> OceanBlue
    SafetyLevel.LIGHT_ONLY -> AmberAccent
    SafetyLevel.BLOCKED -> CoralAccent
}

private fun iconFor(id: String): ImageVector = when (id.removePrefix("ga_")) {
    "yoga" -> Icons.Default.SelfImprovement
    "stretch" -> Icons.Default.Accessibility
    "walking_meditation" -> Icons.AutoMirrored.Filled.DirectionsWalk
    "light_cycling" -> Icons.AutoMirrored.Filled.DirectionsBike
    "cardio" -> Icons.AutoMirrored.Filled.DirectionsRun
    "pilates" -> Icons.Default.SelfImprovement
    "dance_fitness" -> Icons.Default.MusicNote
    "swimming" -> Icons.Default.Pool
    "hiit" -> Icons.Default.Bolt
    "strength" -> Icons.Default.FitnessCenter
    "crossfit" -> Icons.Default.FitnessCenter
    "boxing" -> Icons.Default.SportsMma
    else -> Icons.Default.Favorite
}

private fun intensityOf(id: String): Intensity =
    Intensity.fromCode(ExerciseRepository.getExerciseById(id.removePrefix("ga_"))?.difficulty ?: 2)

/** 00:00 thứ Hai của tuần hiện tại. */
private fun weekStartMs(): Long = Calendar.getInstance().apply {
    firstDayOfWeek = Calendar.MONDAY
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    if (timeInMillis > System.currentTimeMillis()) add(Calendar.WEEK_OF_YEAR, -1)
}.timeInMillis

/* ══════════════════════════════════════════════════════════════════════
 *  MÀN HÌNH TẬP LUYỆN
 * ══════════════════════════════════════════════════════════════════════ */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    onStartWorkout: (name: String, duration: Int, calories: Int, exerciseId: String) -> Unit,
    completedIdsFlow: StateFlow<Set<String>> = MutableStateFlow(emptySet()),
    heartProfileFlow: StateFlow<HeartProfile> = MutableStateFlow(HeartProfile()),
    historyFlow: StateFlow<List<WorkoutHistoryEntry>> = MutableStateFlow(emptyList()),
    onOpenHeartRate: () -> Unit = {},
    onOpenBloodPressure: () -> Unit = {},
    onOpenHeartCheck: () -> Unit = {},
    viewModel: WorkoutViewModel = viewModel()
) {
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val completedIds by completedIdsFlow.collectAsStateWithLifecycle()
    val profile by heartProfileFlow.collectAsStateWithLifecycle()
    val history by historyFlow.collectAsStateWithLifecycle()
    val plan by viewModel.plan.collectAsStateWithLifecycle()

    val advice = remember(profile) { HeartExercisePlanner.safety(profile) }
    val weekDays = remember(history) {
        HeartExercisePlanner.weeklyMinutesByDay(
            history.map { Triple(it.timestamp, intensityOf(it.exerciseId), it.durationMin) },
            weekStartMs()
        )
    }

    val exercises = remember(selectedCategory, advice.level) {
        val all = ExerciseRepository.getAllExercises()
        when (selectedCategory) {
            WorkoutViewModel.CATEGORY_SUITABLE -> all.filter {
                HeartExercisePlanner.suitability(Intensity.fromCode(it.difficulty), advice.level) != Suitability.AVOID
            }
            0 -> all
            else -> all.filter { it.difficulty == selectedCategory }
        }.sortedBy {
            // Bài phù hợp lên trước, bài nên tránh xuống cuối
            HeartExercisePlanner.suitability(Intensity.fromCode(it.difficulty), advice.level).ordinal
        }
    }

    var detail by remember { mutableStateOf<Selected?>(null) }
    var confirmRisky by remember { mutableStateOf<Selected?>(null) }

    fun requestStart(s: Selected) {
        val suit = HeartExercisePlanner.suitability(s.intensity, advice.level)
        if (suit == Suitability.AVOID) confirmRisky = s
        else onStartWorkout(s.name, s.durationMin, s.calories, s.id)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        /* ── Header ──────────────────────────────────────────────── */
        item {
            Column {
                Text(
                    text = stringResource(R.string.nav_workout),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Gợi ý bài tập theo chỉ số tim mạch của bạn",
                    color = TextSecondary, fontSize = 15.sp
                )
            }
        }

        /* ── 1. Mục tiêu 150 phút/tuần ───────────────────────────── */
        item { WeeklyGoalCard(weekDays) }

        /* ── 2. Mức an toàn theo tình trạng tim ──────────────────── */
        item {
            SafetyCard(
                advice = advice,
                profile = profile,
                onOpenHeartRate = onOpenHeartRate,
                onOpenBloodPressure = onOpenBloodPressure,
                onOpenHeartCheck = onOpenHeartCheck
            )
        }

        /* ── Kế hoạch AI (thuật toán di truyền) ──────────────────── */
        item {
            Column {
                val target = HeartExercisePlanner.sessionCalorieTarget(advice.level)
                BubblyButton(
                    text = if (advice.level == SafetyLevel.BLOCKED) "Hôm nay nên nghỉ ngơi"
                    else "Tạo lịch tập AI phù hợp 🧬",
                    onClick = { viewModel.generatePlan(advice.level) },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MintGreen,
                    shadowColor = MintGreenDark,
                    shadowHeight = 5.dp,
                    cornerRadius = 20.dp,
                    fontSize = 16.sp,
                    enabled = advice.level != SafetyLevel.BLOCKED
                )
                if (advice.level != SafetyLevel.BLOCKED) {
                    Text(
                        "Mục tiêu ≈ $target kcal, chỉ chọn bài cường độ " +
                                HeartExercisePlanner.allowedIntensities(advice.level)
                                    .sortedBy { it.code }.joinToString(" / ") { it.label.lowercase() },
                        fontSize = 12.sp, color = TextSecondary,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        plan?.let { p ->
            item { PlanHeader(p) }
            items(p.exercises.size) { i ->
                val e = p.exercises[i]
                val id = "ga_${e.id}"
                val s = Selected(id, e.name, e.durationMin, e.calories, intensityOf(id))
                ExerciseCard(
                    id = id,
                    title = "${i + 1}. ${e.name}",
                    durationMin = e.durationMin,
                    calories = e.calories,
                    intensity = s.intensity,
                    suitability = HeartExercisePlanner.suitability(s.intensity, advice.level),
                    profile = profile,
                    isCompleted = id in completedIds,
                    onOpen = { detail = s },
                    onStart = { requestStart(s) }
                )
            }
        }

        /* ── Bộ lọc ──────────────────────────────────────────────── */
        item {
            Column {
                Text("Thư viện bài tập", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                val chips = listOf(
                    WorkoutViewModel.CATEGORY_SUITABLE to "Phù hợp với tôi",
                    0 to "Tất cả",
                    1 to "Nhẹ",
                    2 to "Vừa",
                    3 to "Mạnh"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(chips) { (index, label) ->
                        FilterChip(
                            selected = selectedCategory == index,
                            onClick = { viewModel.selectCategory(index) },
                            label = {
                                Text(
                                    label,
                                    fontWeight = if (selectedCategory == index) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OceanBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        /* ── 3 + 4. Danh sách bài tập (vùng nhịp tim, chi tiết) ──── */
        if (exercises.isEmpty()) {
            item {
                Text(
                    "Hôm nay chưa có bài tập phù hợp. Hãy nghỉ ngơi và theo dõi lại chỉ số tim mạch.",
                    color = TextSecondary, fontSize = 14.sp
                )
            }
        }
        items(exercises, key = { it.id }) { ex ->
            val title = stringResource(ex.nameRes)
            val intensity = Intensity.fromCode(ex.difficulty)
            val s = Selected(ex.id, title, ex.durationMin, ex.calories, intensity)
            ExerciseCard(
                id = ex.id,
                title = title,
                durationMin = ex.durationMin,
                calories = ex.calories,
                intensity = intensity,
                suitability = HeartExercisePlanner.suitability(intensity, advice.level),
                profile = profile,
                isCompleted = ex.id in completedIds,
                onOpen = { detail = s },
                onStart = { requestStart(s) }
            )
        }
    }

    /* ── Chi tiết bài tập ────────────────────────────────────────── */
    detail?.let { s ->
        ModalBottomSheet(
            onDismissRequest = { detail = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            ExerciseDetail(
                selected = s,
                profile = profile,
                suitability = HeartExercisePlanner.suitability(s.intensity, advice.level),
                onStart = {
                    detail = null
                    requestStart(s)
                }
            )
        }
    }

    /* ── Cảnh báo khi chọn bài không phù hợp ─────────────────────── */
    confirmRisky?.let { s ->
        val blocked = advice.level == SafetyLevel.BLOCKED
        AlertDialog(
            onDismissRequest = { confirmRisky = null },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = CoralAccent) },
            title = { Text(if (blocked) "Hôm nay nên nghỉ ngơi" else "Bài tập này chưa phù hợp") },
            text = {
                Text(
                    if (blocked) advice.message
                    else "${s.name} có cường độ ${s.intensity.label.lowercase()}, vượt mức khuyến nghị với chỉ số " +
                            "tim mạch hiện tại của bạn (${advice.title.lowercase()}). Nên chọn bài nhẹ hơn."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmRisky = null }) { Text("Chọn bài khác") }
            },
            dismissButton = {
                if (!blocked) TextButton(onClick = {
                    confirmRisky = null
                    onStartWorkout(s.name, s.durationMin, s.calories, s.id)
                }) { Text("Vẫn tập", color = CoralDark) }
            }
        )
    }
}

/* ══════════════════════════════════════════════════════════════════════
 *  THÀNH PHẦN GIAO DIỆN
 * ══════════════════════════════════════════════════════════════════════ */

@Composable
private fun WeeklyGoalCard(days: List<Int>) {
    val total = days.sum()
    val goal = HeartExercisePlanner.WEEKLY_GOAL_MIN
    val progress by animateFloatAsState((total.toFloat() / goal).coerceIn(0f, 1f), tween(800), label = "week")
    val todayIdx = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7  // T2 = 0
    val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    val maxDay = maxOf(days.maxOrNull() ?: 0, 30)

    BubblyCard(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            /* Vòng tiến độ */
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(CardShadow, -90f, 360f, false, style = stroke)
                    drawArc(
                        Brush.sweepGradient(listOf(MintGreen, OceanBlue, MintGreen)),
                        -90f, 360f * progress, false, style = stroke
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$total", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text("/ $goal phút", fontSize = 11.sp, color = TextSecondary)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Mục tiêu tuần cho tim", fontWeight = FontWeight.Bold)
                Text(
                    if (total >= goal) "Đã đạt khuyến cáo WHO/AHA tuần này! 🎉"
                    else "Còn ${goal - total} phút cường độ vừa",
                    fontSize = 12.sp, color = if (total >= goal) MintGreenDark else TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                /* Cột theo ngày */
                Row(
                    Modifier.fillMaxWidth().height(56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEachIndexed { i, m ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .width(14.dp)
                                    .height((4 + 36 * m / maxDay).dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            m > 0 -> MintGreen
                                            i == todayIdx -> OceanBlue.copy(alpha = 0.3f)
                                            else -> CardShadow
                                        }
                                    )
                            )
                            Text(
                                labels[i], fontSize = 10.sp,
                                fontWeight = if (i == todayIdx) FontWeight.Bold else FontWeight.Normal,
                                color = if (i == todayIdx) OceanBlue else TextSecondary
                            )
                        }
                    }
                }
            }
        }
        Text(
            "Bài mạnh tính gấp đôi, bài nhẹ tính một nửa thời gian.",
            fontSize = 11.sp, color = TextSecondary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
        )
    }
}

@Composable
private fun SafetyCard(
    advice: SafetyAdvice,
    profile: HeartProfile,
    onOpenHeartRate: () -> Unit,
    onOpenBloodPressure: () -> Unit,
    onOpenHeartCheck: () -> Unit
) {
    val color = advice.level.color()
    BubblyCard(
        modifier = Modifier.fillMaxWidth(),
        surfaceColor = color,
        shadowColor = color.copy(alpha = 0.6f)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (advice.level == SafetyLevel.BLOCKED) Icons.Default.Warning else Icons.Default.Favorite,
                    contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(advice.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(advice.message, color = Color.White, fontSize = 13.sp, lineHeight = 19.sp)
            if (advice.reasons.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                advice.reasons.forEach {
                    Text("• $it", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                }
            }

            /* Gợi ý bổ sung dữ liệu còn thiếu */
            val missing = buildList {
                if (profile.restingHeartRate == null) add("Đo nhịp tim" to onOpenHeartRate)
                if (profile.systolic == null) add("Ghi huyết áp" to onOpenBloodPressure)
                if (profile.riskProbability == null) add("Dự đoán nguy cơ" to onOpenHeartCheck)
            }
            if (missing.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    missing.forEach { (label, action) ->
                        Text(
                            label,
                            color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White)
                                .clickable(onClick = action)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanHeader(plan: WorkoutPlan) {
    BubblyCard(
        modifier = Modifier.fillMaxWidth(),
        surfaceColor = OceanBlue,
        shadowColor = OceanBlueDark
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(stringResource(R.string.workout_ga_title), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                "${plan.exercises.size} bài · ${plan.exercises.sumOf { it.durationMin }} phút · ${plan.totalCalories} kcal",
                color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ExerciseCard(
    id: String,
    title: String,
    durationMin: Int,
    calories: Int,
    intensity: Intensity,
    suitability: Suitability,
    profile: HeartProfile,
    isCompleted: Boolean,
    onOpen: () -> Unit,
    onStart: () -> Unit
) {
    val zone = HeartExercisePlanner.targetZone(intensity, profile.age, profile.restingHeartRate)
    val dim = suitability == Suitability.AVOID
    Box(Modifier.fillMaxWidth()) {
        BubblyCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                /* Icon cường độ */
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(intensity.color(), intensity.color().copy(alpha = 0.6f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(iconFor(id), contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        title, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = if (dim) TextSecondary else MaterialTheme.colorScheme.onSurface
                    )
                    Text("$durationMin phút · $calories kcal", fontSize = 13.sp, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Pill(intensity.label, intensity.color())
                        when (suitability) {
                            Suitability.RECOMMENDED -> Pill("Phù hợp", MintGreenDark)
                            Suitability.AVOID -> Pill("Nên tránh", CoralAccent)
                            Suitability.OK -> {}
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "♥ ${zone.minBpm}–${zone.maxBpm} bpm",
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CoralAccent
                    )
                }
                Spacer(Modifier.width(8.dp))
                BubblyButton(
                    text = stringResource(R.string.workout_start),
                    onClick = onStart,
                    containerColor = if (dim) TextSecondary else OceanBlue,
                    shadowColor = if (dim) Color.Gray else OceanBlueDark,
                    shadowHeight = 4.dp,
                    cornerRadius = 14.dp,
                    fontSize = 13.sp
                )
            }
        }
        if (isCompleted) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.workout_completed),
                tint = MintGreen,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp)
            )
        }
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Text(
        text,
        color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
private fun ExerciseDetail(
    selected: Selected,
    profile: HeartProfile,
    suitability: Suitability,
    onStart: () -> Unit
) {
    val guide = ExerciseGuides.forId(selected.id)
    val zone = HeartExercisePlanner.targetZone(selected.intensity, profile.age, profile.restingHeartRate)
    val maxHr = HeartExercisePlanner.maxHeartRate(profile.age ?: HeartExercisePlanner.DEFAULT_AGE)

    Column(
        Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.9f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(selected.intensity.color()),
                contentAlignment = Alignment.Center
            ) {
                Icon(iconFor(selected.id), contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(selected.name, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                Text(
                    "${selected.durationMin} phút · ${selected.calories} kcal · cường độ ${selected.intensity.label.lowercase()}",
                    color = TextSecondary, fontSize = 13.sp
                )
            }
        }

        guide?.let { Text(it.summary, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 12.dp)) }

        /* Vùng nhịp tim */
        Spacer(Modifier.height(14.dp))
        BubblyCard(modifier = Modifier.fillMaxWidth(), surfaceColor = CoralAccent.copy(alpha = 0.1f), shadowColor = Color.Transparent, shadowHeight = 0.dp) {
            Column(Modifier.padding(14.dp)) {
                Text("Vùng nhịp tim mục tiêu", fontWeight = FontWeight.Bold, color = CoralDark)
                Text(
                    "${zone.minBpm}–${zone.maxBpm} bpm",
                    fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = CoralAccent
                )
                Text(
                    "Theo công thức Karvonen: nhịp tối đa $maxHr bpm (220 − tuổi), nhịp nghỉ " +
                            (profile.restingHeartRate?.let { "$it bpm (đo gần nhất)" }
                                ?: "${HeartExercisePlanner.DEFAULT_RESTING_HR} bpm (mặc định — hãy đo để chính xác hơn)") +
                            (if (profile.age == null) ", tuổi mặc định ${HeartExercisePlanner.DEFAULT_AGE}." else "."),
                    fontSize = 12.sp, color = TextSecondary, lineHeight = 17.sp
                )
                Text(
                    "Mẹo: nếu vẫn nói chuyện được thành câu là đang ở cường độ vừa.",
                    fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        if (guide != null) {
            Section("Khởi động") { Text(guide.warmUp, fontSize = 14.sp, lineHeight = 20.sp) }
            Section("Cách tập") {
                guide.steps.forEachIndexed { i, step ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape).background(OceanBlue),
                            contentAlignment = Alignment.Center
                        ) { Text("${i + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(10.dp))
                        Text(step, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
            }
            Section("Lợi ích cho tim") { Text(guide.heartBenefit, fontSize = 14.sp, lineHeight = 20.sp) }
            Section("Lưu ý an toàn") {
                guide.safety.forEach { Text("• $it", fontSize = 14.sp, lineHeight = 20.sp, color = CoralDark) }
                Text(
                    "• Dừng ngay nếu đau tức ngực, khó thở bất thường, chóng mặt hoặc tim đập loạn nhịp.",
                    fontSize = 14.sp, lineHeight = 20.sp, color = CoralDark
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        BubblyButton(
            text = if (suitability == Suitability.AVOID) "Bắt đầu (chưa khuyến nghị)" else "Bắt đầu tập",
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            containerColor = if (suitability == Suitability.AVOID) TextSecondary else CoralAccent,
            shadowColor = if (suitability == Suitability.AVOID) Color.Gray else CoralDark,
            leadingIcon = Icons.Default.Favorite
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Spacer(Modifier.height(16.dp))
    Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    Spacer(Modifier.height(6.dp))
    content()
}
