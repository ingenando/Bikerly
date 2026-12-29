package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
private fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }
}

/**
 * Material 3 Expressive circular wavy progress indicator (`wavyCircleProgress`).
 * Pure Compose Canvas implementation — zero extra dependencies, smooth 60fps wave
 * motion, expressive gap between active wavy arc and flat circular track, and
 * automatic reduced-motion support.
 */
@Composable
fun NxWavyCircularProgressIndicator(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    size: Dp = 64.dp,
    strokeWidth: Dp = 5.dp,
    amplitude: Dp = 3.dp,
    waveCount: Int = 10,
    color: Color = NxBlue,
    trackColor: Color = NxBlueSoft,
    ambientGlow: Boolean = false
) {
    val animationsEnabled = rememberAnimationsEnabled()

    val animatedProgress by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (animationsEnabled) 320 else 0),
        label = "wavyCircleProgress"
    )

    val startDeg: Float
    val sweepDeg: Float
    val wavePhase: Float

    if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "wavyCircleInfinite")
        val phaseAnim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavyCirclePhase"
        )
        wavePhase = phaseAnim
        if (progress == null) {
            val rotAnim by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2100, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "wavyCircleRot"
            )
            val sweepAnim by transition.animateFloat(
                initialValue = 92f,
                targetValue = 258f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "wavyCircleSweep"
            )
            startDeg = -90f + rotAnim
            sweepDeg = sweepAnim
        } else {
            startDeg = -90f
            sweepDeg = 360f * animatedProgress
        }
    } else {
        wavePhase = 0f
        startDeg = -90f
        sweepDeg = if (progress == null) 215f else 360f * animatedProgress
    }

    val semMod = if (progress != null) {
        modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(animatedProgress, 0f..1f)
        }
    } else {
        modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }
    }

    Canvas(modifier = semMod.size(size)) {
        val strokePx = strokeWidth.toPx()
        val ampPx = amplitude.toPx()
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = (this.size.minDimension / 2f - strokePx / 2f - ampPx - 1.dp.toPx()).coerceAtLeast(4f)

        if (ambientGlow) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.04f), Color.Transparent),
                    center = center,
                    radius = this.size.minDimension * 0.62f
                ),
                radius = this.size.minDimension * 0.62f,
                center = center
            )
        }

        // Expressive gap between active wavy arc and flat track arc
        val gapDeg = if (sweepDeg in 4f..340f) {
            ((strokePx * 2.2f / radius) * (180f / PI.toFloat())).coerceIn(10f, 22f)
        } else 0f

        val remainingSweep = (360f - sweepDeg - gapDeg * 2f).coerceAtLeast(0f)
        if (remainingSweep > 2f) {
            drawArc(
                color = trackColor,
                startAngle = startDeg + sweepDeg + gapDeg,
                sweepAngle = remainingSweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        if (sweepDeg > 1f) {
            val steps = (sweepDeg * 1.4f).toInt().coerceIn(36, 240)
            val fullCircle = sweepDeg >= 358f
            val path = Path()
            for (i in 0..steps) {
                val frac = i.toFloat() / steps
                val angleDeg = startDeg + sweepDeg * frac
                val angleRad = Math.toRadians(angleDeg.toDouble())
                // Smoothly taper amplitude at arc endpoints so round caps join cleanly
                val envelope = if (fullCircle) {
                    1f
                } else {
                    val edge = minOf(frac, 1f - frac)
                    (edge / 0.10f).coerceIn(0f, 1f)
                }
                val r = radius + ampPx * envelope * sin(waveCount * angleRad + wavePhase).toFloat()
                val x = center.x + (r * cos(angleRad)).toFloat()
                val y = center.y + (r * sin(angleRad)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            if (fullCircle) path.close()
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

/**
 * Material 3 Expressive linear wavy progress indicator (`wavyProgress`).
 * Supports both determinate progress (`0f..1f`) and indeterminate loading (`progress = null`).
 */
@Composable
fun NxWavyLinearProgressIndicator(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    strokeWidth: Dp = 4.5.dp,
    amplitude: Dp = 3.dp,
    wavelength: Dp = 24.dp,
    color: Color = NxBlue,
    trackColor: Color = NxBlueSoft
) {
    val animationsEnabled = rememberAnimationsEnabled()

    val animatedProgress by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (animationsEnabled) 260 else 0),
        label = "wavyLinearProgress"
    )

    val wavePhase: Float
    val headFrac: Float
    val tailFrac: Float

    if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "wavyLinearInfinite")
        val phaseAnim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavyLinearPhase"
        )
        wavePhase = phaseAnim
        if (progress == null) {
            val cycle by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "wavyLinearSlide"
            )
            // Smoothly traveling indeterminate segment
            val width = 0.42f
            val pos = -width + cycle * (1f + width * 1.15f)
            tailFrac = pos.coerceIn(0f, 1f)
            headFrac = (pos + width).coerceIn(0f, 1f)
        } else {
            tailFrac = 0f
            headFrac = animatedProgress
        }
    } else {
        wavePhase = 0f
        tailFrac = 0f
        headFrac = if (progress == null) 0.55f else animatedProgress
    }

    val semMod = if (progress != null) {
        modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(animatedProgress, 0f..1f)
        }
    } else {
        modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }
    }

    Canvas(
        modifier = semMod
            .fillMaxWidth()
            .height(strokeWidth + amplitude * 2 + 4.dp)
    ) {
        val strokePx = strokeWidth.toPx()
        val ampPx = amplitude.toPx()
        val waveLenPx = wavelength.toPx().coerceAtLeast(10f)
        val pad = strokePx / 2f
        val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
        val centerY = size.height / 2f
        val gapPx = 8.dp.toPx()

        val activeStartX = pad + usableW * tailFrac
        val activeEndX = pad + usableW * headFrac

        // Leading track segment (for indeterminate mode when wave moves right)
        if (activeStartX - gapPx > pad) {
            drawLine(
                color = trackColor,
                start = Offset(pad, centerY),
                end = Offset(activeStartX - gapPx, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        // Trailing flat track segment
        val trackStart = if (activeEndX > activeStartX + 2f) activeEndX + gapPx else pad
        if (trackStart < size.width - pad) {
            drawLine(
                color = trackColor,
                start = Offset(trackStart, centerY),
                end = Offset(size.width - pad, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        // Active wavy segment
        val activeSpan = activeEndX - activeStartX
        if (activeSpan > 2f) {
            val steps = (activeSpan / 2.5f).toInt().coerceIn(20, 220)
            val path = Path()
            for (i in 0..steps) {
                val frac = i.toFloat() / steps
                val x = activeStartX + activeSpan * frac
                val edge = minOf(frac, 1f - frac)
                val envelope = (edge / 0.12f).coerceIn(0f, 1f)
                val y = centerY + ampPx * envelope * sin((2.0 * PI * x / waveLenPx) - wavePhase).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // Material 3 Expressive stop indicator dot at end of determinate track
        if (progress != null && headFrac < 0.96f) {
            drawCircle(
                color = color,
                radius = strokePx * 0.48f,
                center = Offset(size.width - pad, centerY)
            )
        }
    }
}
