package com.example.feature.touch

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.InputDeviceSummary
import com.example.core.model.ShizukuStatus
import com.example.core.model.TouchComparisonSnapshot
import com.example.core.model.UserSettingsState
import com.example.core.ui.components.XtsCard
import com.example.core.ui.components.XtsOutlinedButton
import com.example.core.ui.components.XtsPrimaryButton
import com.example.core.ui.components.XtsSectionHeader
import com.example.core.ui.components.XtsStatusPill
import com.example.core.ui.components.XtsTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.XtsAmber
import com.example.ui.theme.XtsCrimsonBright
import com.example.ui.theme.XtsCyan
import com.example.ui.theme.XtsGreen
import com.example.ui.theme.XtsMagenta
import com.example.ui.theme.XtsMutedText
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

private data class ActiveTouchPoint(val id: Int, val x: Float, val y: Float, val pressure: Float)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TouchControlScreen(
    settings: UserSettingsState,
    inputDevices: List<InputDeviceSummary>,
    shizukuStatus: ShizukuStatus,
    beforeSnapshot: TouchComparisonSnapshot?,
    afterSnapshot: TouchComparisonSnapshot?,
    onBack: () -> Unit,
    onSaveConfig: (pointerSpeed: Int, xSens: Float, ySens: Float, applySystem: Boolean) -> Unit,
    onRecordSnapshot: (isBefore: Boolean, avgLatencyMs: Long?, maxSwipePxPerSec: Float?) -> Unit
) {
    val activeTouches = remember { mutableStateMapOf<Int, ActiveTouchPoint>() }
    val trailPoints = remember { mutableStateListOf<Offset>() }
    var maxSimultaneous by remember { mutableIntStateOf(0) }
    var swipeDistancePx by remember { mutableFloatStateOf(0f) }
    var swipeVelocityPxPerSec by remember { mutableFloatStateOf(0f) }
    var maxSwipeVelocity by remember { mutableFloatStateOf(0f) }
    var swipeAngleDeg by remember { mutableFloatStateOf(0f) }
    var swipeStart by remember { mutableStateOf<Offset?>(null) }
    var swipeStartMs by remember { mutableLongStateOf(0L) }

    // Reaction/touch response test
    var reactionState by remember { mutableStateOf("IDLE") } // IDLE, WAITING, GO
    var goTimestampMs by remember { mutableLongStateOf(0L) }
    var lastReactionMs by remember { mutableStateOf<Long?>(null) }
    val reactionSamples = remember { mutableStateListOf<Long>() }

    // Config sliders
    var pointerSpeed by remember(settings.pointerSpeedLocal) { mutableIntStateOf(settings.pointerSpeedLocal) }
    var xSens by remember(settings.xSensitivity) { mutableFloatStateOf(settings.xSensitivity) }
    var ySens by remember(settings.ySensitivity) { mutableFloatStateOf(settings.ySensitivity) }

    LaunchedEffect(reactionState) {
        if (reactionState == "WAITING") {
            delay(Random.nextLong(900L, 2600L))
            goTimestampMs = System.currentTimeMillis()
            reactionState = "GO"
        }
    }

    val touchColors = remember { listOf(XtsCrimsonBright, XtsCyan, XtsGreen, XtsAmber, XtsMagenta) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.touch_title),
            subtitle = "MULTI-TOUCH & SWIPE DIAGNOSTICS",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Multi-touch visualization pad
            item {
                XtsSectionHeader(title = "Multi-Touch Visualization Pad", trailing = "MAX $maxSimultaneous PTS")
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0A0B0F))
                        .border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .testTag("touch_visualization_pad")
                        .pointerInteropFilter { event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                                    val idx = event.actionIndex
                                    val id = event.getPointerId(idx)
                                    val x = event.getX(idx)
                                    val y = event.getY(idx)
                                    activeTouches[id] = ActiveTouchPoint(id, x, y, event.getPressure(idx))
                                    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                                        swipeStart = Offset(x, y)
                                        swipeStartMs = System.currentTimeMillis()
                                    }
                                    if (activeTouches.size > maxSimultaneous) maxSimultaneous = activeTouches.size
                                }
                                MotionEvent.ACTION_MOVE -> {
                                    for (i in 0 until event.pointerCount) {
                                        val id = event.getPointerId(i)
                                        val x = event.getX(i)
                                        val y = event.getY(i)
                                        activeTouches[id] = ActiveTouchPoint(id, x, y, event.getPressure(i))
                                        trailPoints.add(Offset(x, y))
                                        if (trailPoints.size > 160) trailPoints.removeAt(0)
                                    }
                                    swipeStart?.let { start ->
                                        val dx = event.x - start.x
                                        val dy = event.y - start.y
                                        val dist = hypot(dx, dy)
                                        val dt = ((System.currentTimeMillis() - swipeStartMs).coerceAtLeast(16L)) / 1000f
                                        swipeDistancePx = dist
                                        swipeVelocityPxPerSec = dist / dt
                                        if (swipeVelocityPxPerSec > maxSwipeVelocity) maxSwipeVelocity = swipeVelocityPxPerSec
                                        swipeAngleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                    }
                                }
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                                    val id = event.getPointerId(event.actionIndex)
                                    activeTouches.remove(id)
                                    if (event.actionMasked == MotionEvent.ACTION_UP) activeTouches.clear()
                                }
                                MotionEvent.ACTION_CANCEL -> activeTouches.clear()
                            }
                            true
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle tactical grid
                        val step = 48.dp.toPx()
                        var gx = step
                        while (gx < size.width) {
                            drawLine(Color(0x18FFFFFF), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                            gx += step
                        }
                        var gy = step
                        while (gy < size.height) {
                            drawLine(Color(0x18FFFFFF), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                            gy += step
                        }
                        // Swipe trail
                        for (i in 1 until trailPoints.size) {
                            val alpha = i.toFloat() / trailPoints.size
                            drawLine(
                                color = XtsCrimsonBright.copy(alpha = alpha * 0.75f),
                                start = trailPoints[i - 1],
                                end = trailPoints[i],
                                strokeWidth = 4f
                            )
                        }
                        // Active pointers
                        activeTouches.values.forEach { pt ->
                            val c = touchColors[pt.id % touchColors.size]
                            val radius = (26f + pt.pressure * 22f).coerceIn(22f, 56f)
                            drawLine(c.copy(alpha = 0.45f), Offset(pt.x, 0f), Offset(pt.x, size.height), 1.5f)
                            drawLine(c.copy(alpha = 0.45f), Offset(0f, pt.y), Offset(size.width, pt.y), 1.5f)
                            drawCircle(c.copy(alpha = 0.25f), radius, Offset(pt.x, pt.y))
                            drawCircle(c, radius, Offset(pt.x, pt.y), style = Stroke(width = 3f))
                            drawCircle(Color.White, 6f, Offset(pt.x, pt.y))
                        }
                    }
                    if (activeTouches.isEmpty() && trailPoints.isEmpty()) {
                        Text(
                            text = stringResource(R.string.touch_canvas_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = XtsMutedText,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SWIPE: ${"%.0f".format(swipeDistancePx)}px • ${"%.0f".format(swipeVelocityPxPerSec)}px/s • ${"%.0f".format(swipeAngleDeg)}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = XtsCyan,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                    XtsOutlinedButton(
                        text = stringResource(R.string.touch_reset),
                        icon = Icons.Outlined.RestartAlt,
                        onClick = {
                            trailPoints.clear()
                            activeTouches.clear()
                            maxSimultaneous = 0
                            swipeDistancePx = 0f
                            swipeVelocityPxPerSec = 0f
                            maxSwipeVelocity = 0f
                            swipeAngleDeg = 0f
                        }
                    )
                }
            }

            // Touch Response Latency Test
            item {
                XtsCard(glowAccent = reactionState == "GO") {
                    XtsSectionHeader(title = stringResource(R.string.touch_latency_title))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.touch_latency_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = XtsMutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val targetColor = when (reactionState) {
                        "WAITING" -> XtsAmber.copy(alpha = 0.25f)
                        "GO" -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(targetColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .testTag("touch_reaction_target")
                            .clickable {
                                when (reactionState) {
                                    "IDLE" -> reactionState = "WAITING"
                                    "WAITING" -> reactionState = "IDLE"
                                    "GO" -> {
                                        val delta = (System.currentTimeMillis() - goTimestampMs).coerceAtLeast(1L)
                                        lastReactionMs = delta
                                        reactionSamples.add(delta)
                                        reactionState = "IDLE"
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val label = when (reactionState) {
                            "WAITING" -> "HOLD STEADY…"
                            "GO" -> "TAP NOW!"
                            else -> if (lastReactionMs != null) "LAST: ${lastReactionMs} ms (TAP TO RETRY)" else "TAP TO START TEST"
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (reactionSamples.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val avg = reactionSamples.average().toLong()
                        Text(
                            text = "SAMPLES: ${reactionSamples.size}  |  AVG: $avg ms  |  BEST: ${reactionSamples.minOrNull()} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = XtsGreen
                        )
                    }
                }
            }

            // Pointer Speed & App X/Y Profiles
            item {
                XtsCard {
                    XtsSectionHeader(title = "Input & Sensitivity Profiles")
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "${stringResource(R.string.touch_pointer_speed)}: $pointerSpeed (Android -7..+7)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Slider(
                        value = pointerSpeed.toFloat(),
                        onValueChange = { pointerSpeed = it.toInt() },
                        valueRange = -7f..7f,
                        steps = 13,
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                    )

                    Text(
                        text = "${stringResource(R.string.touch_x_axis)}: ${"%.2f".format(xSens)}x (App Profile)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = xSens,
                        onValueChange = { xSens = it },
                        valueRange = 0.5f..2.5f,
                        colors = SliderDefaults.colors(thumbColor = XtsCyan, activeTrackColor = XtsCyan)
                    )

                    Text(
                        text = "${stringResource(R.string.touch_y_axis)}: ${"%.2f".format(ySens)}x (App Profile)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = ySens,
                        onValueChange = { ySens = it },
                        valueRange = 0.5f..2.5f,
                        colors = SliderDefaults.colors(thumbColor = XtsMagenta, activeTrackColor = XtsMagenta)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsPrimaryButton(
                            text = if (shizukuStatus == ShizukuStatus.ACTIVE) "Apply via Shizuku" else "Save Profile",
                            icon = Icons.Outlined.Save,
                            onClick = { onSaveConfig(pointerSpeed, xSens, ySens, shizukuStatus == ShizukuStatus.ACTIVE) },
                            modifier = Modifier.weight(1f).testTag("touch_save_button")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val avgLat = if (reactionSamples.isNotEmpty()) reactionSamples.average().toLong() else null
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsOutlinedButton(
                            text = "Save Before",
                            onClick = { onRecordSnapshot(true, avgLat, maxSwipeVelocity.takeIf { it > 0f }) },
                            modifier = Modifier.weight(1f)
                        )
                        XtsOutlinedButton(
                            text = "Save After",
                            onClick = { onRecordSnapshot(false, avgLat, maxSwipeVelocity.takeIf { it > 0f }) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Before / After Comparison
            if (beforeSnapshot != null || afterSnapshot != null) {
                item {
                    XtsCard {
                        XtsSectionHeader(title = "Before / After Comparison")
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SnapshotColumn(beforeSnapshot, Modifier.weight(1f))
                            SnapshotColumn(afterSnapshot, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Scope Transparency
            item {
                XtsCard {
                    XtsSectionHeader(title = stringResource(R.string.touch_capability_title))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("• ${stringResource(R.string.touch_scope_android)}", style = MaterialTheme.typography.bodySmall, color = XtsGreen)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("• ${stringResource(R.string.touch_scope_app)}", style = MaterialTheme.typography.bodySmall, color = XtsCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("• ${stringResource(R.string.touch_scope_oem)}", style = MaterialTheme.typography.bodySmall, color = XtsAmber)
                }
            }

            // Detected Input Devices
            item {
                XtsSectionHeader(title = stringResource(R.string.touch_devices), trailing = "${inputDevices.size} FOUND")
            }
            items(inputDevices, key = { it.id }) { dev ->
                XtsCard(padding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(dev.sources, style = MaterialTheme.typography.labelSmall, color = XtsMutedText)
                        }
                        XtsStatusPill(
                            label = if (dev.isExternal) "EXT" else "INT",
                            color = if (dev.isExternal) XtsCyan else XtsMutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotColumn(snapshot: TouchComparisonSnapshot?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(10.dp)
    ) {
        Text(snapshot?.label ?: "EMPTY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))
        if (snapshot == null) {
            Text("Not recorded", style = MaterialTheme.typography.bodySmall, color = XtsMutedText)
        } else {
            Text("Ptr: ${snapshot.pointerSpeed}", style = MaterialTheme.typography.labelSmall)
            Text("X/Y: ${"%.2f".format(snapshot.xSensitivity)} / ${"%.2f".format(snapshot.ySensitivity)}", style = MaterialTheme.typography.labelSmall)
            Text("Avg: ${snapshot.avgLatencyMs?.let { "${it}ms" } ?: "—"}", style = MaterialTheme.typography.labelSmall)
            Text("Swipe: ${snapshot.maxSwipeSpeedPxPerSec?.let { "${"%.0f".format(it)}px/s" } ?: "—"}", style = MaterialTheme.typography.labelSmall)
        }
    }
}
