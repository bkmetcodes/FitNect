package com.bekacodes.fitnect.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bekacodes.fitnect.ui.theme.Amber
import com.bekacodes.fitnect.ui.theme.Border
import com.bekacodes.fitnect.ui.theme.CardBg
import com.bekacodes.fitnect.ui.theme.Coral
import com.bekacodes.fitnect.ui.theme.Cyan
import com.bekacodes.fitnect.ui.theme.Emerald
import com.bekacodes.fitnect.ui.theme.FitNectTheme
import com.bekacodes.fitnect.ui.theme.Indigo
import com.bekacodes.fitnect.ui.theme.Obsidian
import com.bekacodes.fitnect.ui.theme.TextPri
import com.bekacodes.fitnect.ui.theme.TextSec
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun FitNectScreen(
    uiState: FitNectUiState,
    onIntent: (FitNectIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Obsidian)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 118.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BleHeader(
                uiState = uiState,
                onToggleSensor = { onIntent(FitNectIntent.ToggleBleSensorConnection) },
                onSyncHealthConnect = { onIntent(FitNectIntent.SyncHealthConnectNow) }
            )

            AnimatedVisibility(visible = uiState.statusBanner != null) {
                uiState.statusBanner?.let { banner ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Indigo.copy(alpha = 0.16f))
                            .border(1.dp, Indigo, RoundedCornerShape(14.dp))
                            .clickable { onIntent(FitNectIntent.DismissStatusBanner) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "✦ $banner",
                            color = TextPri,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text("✕", color = TextSec, fontSize = 12.sp)
                    }
                }
            }

            LiveHeartCard(uiState = uiState)

            RecoveryRow(uiState = uiState)

            AiCoachCard(
                uiState = uiState,
                onAdvanceSet = { onIntent(FitNectIntent.CompleteCurrentSet) },
                onTogglePause = { onIntent(FitNectIntent.TogglePauseSession) },
                onEndAndSync = { onIntent(FitNectIntent.EndAndSyncWorkout) }
            )
        }

        CommandBar(
            value = uiState.commandInput,
            onChange = { onIntent(FitNectIntent.UpdateCommandInput(it)) },
            onSend = { onIntent(FitNectIntent.SubmitAiCoachPrompt) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
        )
    }
}

@Composable
private fun BleHeader(
    uiState: FitNectUiState,
    onToggleSensor: () -> Unit,
    onSyncHealthConnect: () -> Unit
) {
    val bleColor = when (uiState.bleStatus) {
        BleSensorStatus.CONNECTED -> Emerald
        BleSensorStatus.RECONNECTING -> Amber
        BleSensorStatus.DISCONNECTED -> Coral
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = buildAnnotatedString {
                    append("FitNect ")
                    withStyle(SpanStyle(color = Indigo)) { append("✦") }
                },
                color = TextPri,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Pill(
                text = "● ${uiState.bleStatus.label} · ${uiState.sensorName} · ${uiState.sensorBatteryPercent}%",
                color = bleColor,
                onClick = onToggleSensor
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .padding(top = 2.dp)
                .clip(CircleShape)
                .background(Cyan.copy(alpha = .15f))
                .border(1.dp, Cyan.copy(alpha = .4f), CircleShape)
                .clickable(onClick = onSyncHealthConnect)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Favorite, null, tint = Cyan, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (uiState.completedSessionsCount > 0) {
                    "Synced (${uiState.completedSessionsCount})"
                } else {
                    "Health Connect"
                },
                color = Cyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Pill(
    text: String,
    color: Color,
    onClick: (() -> Unit)? = null
) {
    Text(
        text = text,
        color = color,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = .1f))
            .border(1.dp, color.copy(alpha = .3f), CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun CardBox(
    modifier: Modifier = Modifier,
    borderColor: Color = Border,
    background: Brush = SolidColor(CardBg),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun LiveHeartCard(uiState: FitNectUiState) {
    val activeZone = uiState.activeZone
    val zoneColor by animateColorAsState(activeZone.accentColor, label = "ZoneColor")
    val isLive = uiState.bleStatus == BleSensorStatus.CONNECTED && !uiState.isSessionPaused

    // Sync pulse cadence loosely to live BPM
    val beatDurationMs = remember(uiState.currentBpm) {
        (30_000 / uiState.currentBpm.coerceIn(55, 195)).coerceIn(180, 550)
    }

    val inf = rememberInfiniteTransition(label = "hr")
    val beat by inf.animateFloat(
        initialValue = 1f,
        targetValue = if (isLive) 1.22f else 1.0f,
        animationSpec = infiniteRepeatable(
            tween(beatDurationMs, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "beat"
    )
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "ecg"
    )

    CardBox {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Heart rate pulse",
                        tint = Coral,
                        modifier = Modifier
                            .size(28.dp)
                            .scale(beat)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (uiState.bleStatus == BleSensorStatus.DISCONNECTED) "--" else uiState.currentBpm.toString(),
                        color = TextPri,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "BPM",
                        color = TextSec,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 18.dp)
                    )
                }
                Text(
                    text = if (isLive) "LIVE · 1 HZ NOTIFY · RR ${uiState.liveRrIntervalMs}ms" else "TELEMETRY PAUSED",
                    color = TextSec,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp
                )
            }
            Text(
                text = "${activeZone.shortCode} · ${activeZone.title}\n(${uiState.maxHrPercent}% MAX)",
                color = zoneColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                lineHeight = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(zoneColor.copy(alpha = .12f))
                    .border(1.dp, zoneColor.copy(alpha = .4f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        EcgGraph(
            phase = if (isLive) phase else 0f,
            amplitudeScale = if (isLive) 1f else 0.15f
        )
        Spacer(Modifier.height(12.dp))
        ZoneBar(activeZone = activeZone)
        Spacer(Modifier.height(8.dp))
        Text(
            text = buildAnnotatedString {
                append("Session ")
                withStyle(SpanStyle(color = TextPri, fontWeight = FontWeight.Bold)) {
                    append(uiState.formattedElapsed)
                }
                append(" · ")
                withStyle(SpanStyle(color = TextPri, fontWeight = FontWeight.Bold)) {
                    append("${uiState.activeCaloriesKcal}")
                }
                append(" kcal · ")
                withStyle(
                    SpanStyle(
                        color = if (uiState.isSessionPaused) Amber else Emerald,
                        fontWeight = FontWeight.SemiBold
                    )
                ) {
                    append(if (uiState.isSessionPaused) "Service Paused" else "Foreground Active")
                }
            },
            color = TextSec,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Zero-allocation 60fps ECG Canvas: reuses Path instances across animation frames.
 */
@Composable
private fun EcgGraph(
    phase: Float,
    amplitudeScale: Float = 1f
) {
    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val fillBrush = remember {
        Brush.verticalGradient(listOf(Coral.copy(alpha = .35f), Color.Transparent))
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0B1220))
            .border(1.dp, Border, RoundedCornerShape(16.dp))
    ) {
        val w = size.width
        val h = size.height
        val step = 17.dp.toPx()

        var x = 0f
        while (x <= w) {
            drawLine(Border, Offset(x, 0f), Offset(x, h), 0.8f)
            x += step
        }
        var y = 0f
        while (y <= h) {
            drawLine(Border, Offset(0f, y), Offset(w, y), 0.8f)
            y += step
        }

        val base = h * 0.54f
        val period = w / 4f
        val amp = h * 0.38f * amplitudeScale

        linePath.reset()
        fillPath.reset()

        var px = 0f
        while (px <= w) {
            val p = (((px / period) + phase) % 1f + 1f) % 1f
            val yy = base - amp * ecg(p)
            if (px == 0f) linePath.moveTo(px, yy) else linePath.lineTo(px, yy)
            px += 3f
        }

        fillPath.addPath(linePath)
        fillPath.lineTo(w, h)
        fillPath.lineTo(0f, h)
        fillPath.close()

        drawPath(fillPath, fillBrush)
        drawPath(
            linePath,
            Coral.copy(alpha = .25f),
            style = Stroke(10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            linePath,
            Coral,
            style = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/** Synthetic PQRST complex, p in 0..1, returns -0.3..1 */
private fun ecg(p: Float): Float = when {
    p in 0.10f..0.20f -> 0.15f * sin(((p - 0.10f) / 0.10f) * PI.toFloat())
    p in 0.28f..0.31f -> -0.15f * ((p - 0.28f) / 0.03f)
    p in 0.31f..0.36f -> -0.15f + 1.15f * ((p - 0.31f) / 0.05f)
    p in 0.36f..0.42f -> 1f - 1.3f * ((p - 0.36f) / 0.06f)
    p in 0.42f..0.46f -> -0.3f + 0.3f * ((p - 0.42f) / 0.04f)
    p in 0.60f..0.78f -> 0.25f * sin(((p - 0.60f) / 0.18f) * PI.toFloat())
    else -> 0f
}

@Composable
private fun ZoneBar(activeZone: HeartRateZone) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HeartRateZone.entries.forEach { zone ->
            val active = zone == activeZone
            val c = zone.accentColor
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .then(
                            if (active) {
                                Modifier.shadow(10.dp, CircleShape, ambientColor = c, spotColor = c)
                            } else {
                                Modifier
                            }
                        )
                        .background(c.copy(alpha = if (active) 1f else .30f), CircleShape)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = zone.shortCode,
                    color = if (active) c else TextSec,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun RecoveryRow(uiState: FitNectUiState) {
    val readinessSweep by animateFloatAsState(
        targetValue = 360f * (uiState.readinessScore / 100f).coerceIn(0.05f, 1f),
        animationSpec = tween(600),
        label = "ReadinessArc"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CardBox(Modifier.weight(1f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val sw = 9.dp.toPx()
                        val inset = sw / 2
                        val arcSize = Size(size.width - sw, size.height - sw)
                        drawArc(Border, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw))
                        drawArc(
                            Emerald.copy(alpha = .3f),
                            -90f,
                            readinessSweep,
                            false,
                            Offset(inset, inset),
                            arcSize,
                            style = Stroke(sw + 6f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            Emerald,
                            -90f,
                            readinessSweep,
                            false,
                            Offset(inset, inset),
                            arcSize,
                            style = Stroke(sw, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${uiState.readinessScore}%",
                            color = TextPri,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("Readiness", color = TextSec, fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = uiState.readinessHeadline,
                    color = Emerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
        CardBox(Modifier.weight(1f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Vital("HRV", "${uiState.hrvMs} ms", uiState.hrvTrendLabel, Cyan)
                Spacer(Modifier.height(8.dp))
                Vital("RESTING HR", "${uiState.restingHrBpm} bpm", null, Coral)
                Spacer(Modifier.height(8.dp))
                Vital("SLEEP", uiState.sleepDurationLabel, null, Indigo)
            }
        }
    }
}

@Composable
private fun Vital(label: String, value: String, trend: String?, accent: Color) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        Box(Modifier.width(2.dp).fillMaxHeight().background(accent))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, color = TextSec, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(
                text = buildAnnotatedString {
                    append(value)
                    if (trend != null) {
                        withStyle(SpanStyle(color = Emerald, fontSize = 11.sp)) { append(" $trend") }
                    }
                },
                color = TextPri,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AiCoachCard(
    uiState: FitNectUiState,
    onAdvanceSet: () -> Unit,
    onTogglePause: () -> Unit,
    onEndAndSync: () -> Unit
) {
    val activeExercise = uiState.activeExercise
    val setCounter = "${uiState.currentExerciseIndex + 1}/${uiState.exercises.size}"

    CardBox(
        borderColor = Indigo.copy(alpha = .5f),
        background = Brush.linearGradient(
            listOf(Color(0xFF1A1D4A), CardBg),
            Offset.Zero,
            Offset(400f, 900f)
        )
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Indigo)) { append("✦ ") }
                append(uiState.workoutPlanTitle)
            },
            color = Color(0xFFA5B4FC),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Obsidian.copy(alpha = .6f))
                .border(1.dp, Indigo.copy(alpha = .35f), RoundedCornerShape(16.dp))
                .clickable(onClick = onAdvanceSet)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NEXT SET · EXERCISE $setCounter",
                    color = TextSec,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Tap to Complete ✓",
                    color = Cyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = activeExercise.name,
                color = TextPri,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = buildAnnotatedString {
                    append("${activeExercise.prescription} · ")
                    withStyle(SpanStyle(color = Amber)) { append("Rest ${activeExercise.restSeconds}s") }
                },
                color = TextSec,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onTogglePause,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                border = BorderStroke(1.dp, TextSec.copy(alpha = .5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPri)
            ) {
                Text(
                    text = if (uiState.isSessionPaused) "▶ Resume Service" else "⏸ Pause Service",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            Button(
                onClick = onEndAndSync,
                modifier = Modifier
                    .weight(1.45f)
                    .height(44.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Emerald,
                    contentColor = Color(0xFF04130D)
                )
            ) {
                Text(
                    text = "■ End & Sync Health Connect",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CommandBar(
    value: String,
    onChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Obsidian, Obsidian)))
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(16.dp, CircleShape, ambientColor = Indigo, spotColor = Indigo)
                .background(CardBg, CircleShape)
                .border(1.dp, Indigo, CircleShape)
                .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("✦", color = Indigo, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = TextPri, fontSize = 13.sp),
                cursorBrush = SolidColor(Indigo),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onSend,
                modifier = Modifier
                    .size(40.dp)
                    .background(Indigo, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send to AI Coach",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Preview(widthDp = 412, heightDp = 917, showBackground = true)
@Composable
private fun FitNectPreview() = FitNectTheme {
    FitNectScreen(
        uiState = FitNectUiState(),
        onIntent = {}
    )
}