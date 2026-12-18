package org.stypox.dicio.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** What the reactor is doing, it changes how much the central wave moves. */
enum class ReactorMode { IDLE, LISTENING, THINKING, SPEAKING }

/**
 * The central "arc reactor": rotating rings, a compass scale, the seconds ring, a radar sweep, a
 * pulsing core and a wave that reacts to listening and speaking. All coordinates are in a
 * 400x400 virtual square (like the SVG of the original design), scaled with [u].
 *
 * @param frameMillis the current frame time, read only while drawing so that animating the
 * reactor doesn't recompose anything
 */
@Composable
fun HudReactor(
    frameMillis: State<Long>,
    mode: ReactorMode,
    batteryFraction: Float?,
    batteryLow: Boolean,
    batteryLabel: String,
    fpsFraction: Float,
    fpsLabel: String,
    time: String,
    seconds: String,
    status: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()

    // boot: the reactor grows and turns into place, like in the original design
    val boot = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        boot.animateTo(1f, tween(900, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
    }

    // the wave amplitude follows the mode smoothly; kept outside of compose state on purpose,
    // since it is only needed while drawing
    val amp = remember { FloatArray(1) { 0.22f } }
    val targetAmp = when (mode) {
        ReactorMode.LISTENING -> 1f
        ReactorMode.SPEAKING -> 0.85f
        ReactorMode.THINKING -> 0.55f
        ReactorMode.IDLE -> 0.22f
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                val p = boot.value
                alpha = p
                scaleX = 0.55f + 0.45f * p
                scaleY = 0.55f + 0.45f * p
                rotationZ = -25f * (1f - p)
            },
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val u = min(size.width, size.height) / 400f
                    val labelStyle = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = (8f * u).toSp(),
                        letterSpacing = (0.6f * u).toSp(),
                    )
                    val compass = (0 until 360 step 30).map { a ->
                        val text = when (a) {
                            0 -> "N"; 90 -> "E"; 180 -> "S"; 270 -> "O"
                            else -> a.toString().padStart(3, '0')
                        }
                        a to textMeasurer.measure(text, labelStyle)
                    }
                    val sideStyle = labelStyle.copy(fontFamily = FontFamily.Monospace)

                    onDrawBehind {
                        val t = frameMillis.value
                        amp[0] += (targetAmp - amp[0]) * 0.08f

                        drawReactor(
                            u = u,
                            t = t,
                            mode = mode,
                            amp = amp[0],
                            compass = compass,
                            batteryFraction = batteryFraction,
                            batteryLow = batteryLow,
                            batteryLabel = textMeasurer.measure(batteryLabel, sideStyle),
                            fpsFraction = fpsFraction,
                            fpsLabel = textMeasurer.measure(fpsLabel, sideStyle),
                        )
                    }
                }
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = time,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 38.sp,
                    letterSpacing = 1.5.sp,
                    color = Hud.Cyan2,
                    shadow = Shadow(Hud.Cyan, blurRadius = 24f),
                ),
            )
            Text(
                text = seconds,
                style = Hud.mono(15.sp, Hud.Gold).copy(letterSpacing = 3.sp),
            )
            Text(
                text = status.uppercase(),
                style = Hud.mono(10.sp, if (mode == ReactorMode.LISTENING) Hud.Cyan else Hud.Dim)
                    .copy(letterSpacing = 2.8.sp, textAlign = TextAlign.Center),
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .padding(top = 3.dp),
            )
        }

        // the touchable center, like the original: tap to talk to Jarvis
        Box(
            modifier = Modifier
                .fillMaxSize(0.6f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
        )
    }
}

private fun DrawScope.ring(
    color: Color,
    radius: Float,
    width: Float,
    alpha: Float = 1f,
    dash: FloatArray? = null,
    cap: StrokeCap = StrokeCap.Butt,
) {
    drawCircle(
        color = color,
        radius = radius,
        alpha = alpha,
        style = Stroke(width = width, cap = cap, pathEffect = dash?.let { PathEffect.dashPathEffect(it) }),
    )
}

private fun DrawScope.radialTick(angleDeg: Float, r1: Float, r2: Float, color: Color, width: Float, alpha: Float) {
    val a = (angleDeg - 90f) * PI.toFloat() / 180f
    val c = center
    drawLine(
        color = color,
        start = Offset(c.x + cos(a) * r1, c.y + sin(a) * r1),
        end = Offset(c.x + cos(a) * r2, c.y + sin(a) * r2),
        strokeWidth = width,
        alpha = alpha,
    )
}

/** rotation in degrees of something that turns once every [periodMs], optionally backwards */
private fun spin(t: Long, periodMs: Long, reverse: Boolean = false): Float {
    val deg = (t % periodMs).toFloat() / periodMs * 360f
    return if (reverse) -deg else deg
}

private fun DrawScope.drawReactor(
    u: Float,
    t: Long,
    mode: ReactorMode,
    amp: Float,
    compass: List<Pair<Int, TextLayoutResult>>,
    batteryFraction: Float?,
    batteryLow: Boolean,
    batteryLabel: TextLayoutResult,
    fpsFraction: Float,
    fpsLabel: TextLayoutResult,
) {
    val c = center
    val listening = mode == ReactorMode.LISTENING

    // background glow, stronger while listening
    drawCircle(
        brush = Brush.radialGradient(
            0f to Hud.Cyan.copy(alpha = if (listening) 0.42f else 0.30f),
            0.7f to Hud.Cyan.copy(alpha = 0.07f),
            1f to Color.Transparent,
            center = c,
            radius = 198f * u,
        ),
        radius = 198f * u,
    )

    // compass scale: 120 small ticks, 12 gold major ticks, labels; it turns very slowly
    rotate(spin(t, 240_000L, reverse = true), c) {
        for (i in 0 until 120) {
            radialTick(i * 3f, 182.5f * u, 189.5f * u, Hud.Cyan, 1.6f * u, 0.55f)
        }
        for (i in 0 until 12) {
            radialTick(i * 30f, 180f * u, 192f * u, Hud.Gold, 2.4f * u, 0.95f)
        }
        for ((angle, layout) in compass) {
            withTransform({ rotate(angle.toFloat(), c) }) {
                drawText(
                    layout,
                    color = if (angle % 90 == 0) Hud.Gold2 else Hud.Cyan,
                    topLeft = Offset(c.x - layout.size.width / 2f, c.y - 171f * u - layout.size.height / 2f),
                    alpha = 0.85f,
                )
            }
        }
    }

    // gold pointer at the top, pointing inwards
    val pointer = Path().apply {
        moveTo(c.x, c.y - 192f * u)
        lineTo(c.x + 5f * u, c.y - 201f * u)
        lineTo(c.x - 5f * u, c.y - 201f * u)
        close()
    }
    drawPath(pointer, Hud.Gold)

    // cardinal marks
    for (a in listOf(0f, 90f, 180f, 270f)) {
        radialTick(a, 186f * u, 200f * u, Hud.Cyan, 1f * u, 0.55f)
    }

    ring(Hud.Cyan, 160f * u, 1f * u, alpha = 0.25f)

    // red targeting brackets turning around the gauges
    rotate(spin(t, 16_000L), c) {
        for (start in listOf(-20f, 160f)) {
            drawArc(
                color = Hud.Red,
                startAngle = start,
                sweepAngle = 40f,
                useCenter = false,
                topLeft = Offset(c.x - 150f * u, c.y - 150f * u),
                size = Size(300f * u, 300f * u),
                style = Stroke(width = 2f * u, cap = StrokeCap.Round),
                alpha = 0.75f,
            )
        }
    }

    // gauges: left = battery (gold, red when low), right = frames per second (cyan)
    val gaugeTopLeft = Offset(c.x - 158f * u, c.y - 158f * u)
    val gaugeSize = Size(316f * u, 316f * u)
    val gaugeStroke = Stroke(width = 6f * u)
    val batteryColor = if (batteryLow) Hud.Red else Hud.Gold
    drawArc(batteryColor, 130f, 100f, false, gaugeTopLeft, gaugeSize, alpha = 0.22f, style = gaugeStroke)
    drawArc(Hud.Cyan, -50f, 100f, false, gaugeTopLeft, gaugeSize, alpha = 0.22f, style = gaugeStroke)
    if (batteryFraction != null) {
        // battery fills from the bottom up
        val sweep = 100f * batteryFraction.coerceIn(0f, 1f)
        drawArc(batteryColor, 230f - sweep, sweep, false, gaugeTopLeft, gaugeSize, style = gaugeStroke)
    }
    drawArc(Hud.Cyan, -50f, 100f * fpsFraction.coerceIn(0f, 1f), false, gaugeTopLeft, gaugeSize, style = gaugeStroke)

    withTransform({ rotate(-90f, Offset(c.x - 170f * u, c.y)) }) {
        drawText(
            batteryLabel, color = batteryColor,
            topLeft = Offset(c.x - 170f * u - batteryLabel.size.width / 2f, c.y - batteryLabel.size.height / 2f),
        )
    }
    withTransform({ rotate(90f, Offset(c.x + 170f * u, c.y)) }) {
        drawText(
            fpsLabel, color = Hud.Cyan,
            topLeft = Offset(c.x + 170f * u - fpsLabel.size.width / 2f, c.y - fpsLabel.size.height / 2f),
        )
    }

    // seconds ring
    val now = System.currentTimeMillis()
    val secFraction = (now % 60_000L) / 60_000f
    ring(Hud.Cyan, 140f * u, 1f * u, alpha = 0.35f)
    drawArc(
        color = Hud.Cyan2,
        startAngle = -90f,
        sweepAngle = 360f * secFraction,
        useCenter = false,
        topLeft = Offset(c.x - 140f * u, c.y - 140f * u),
        size = Size(280f * u, 280f * u),
        style = Stroke(width = 3f * u, cap = StrokeCap.Round),
    )

    // radar sweep in gold, one turn every 6 seconds (faster while listening)
    rotate(spin(t, if (listening) 2_500L else 6_000L), c) {
        drawArc(
            brush = Brush.sweepGradient(
                0f to Hud.Gold.copy(alpha = 0.35f),
                0.04f to Color.Transparent,
                0.88f to Color.Transparent,
                1f to Hud.Gold.copy(alpha = 0.35f),
                center = c,
            ),
            startAngle = -40f,
            sweepAngle = 40f,
            useCenter = true,
            topLeft = Offset(c.x - 138f * u, c.y - 138f * u),
            size = Size(276f * u, 276f * u),
        )
    }

    // rotating rings, each with its own speed and direction
    rotate(spin(t, 30_000L, reverse = true), c) {
        ring(Hud.Cyan, 124f * u, 3f * u, 0.9f, floatArrayOf(90f * u, 30f * u, 14f * u, 30f * u))
        // a short red segment that travels with this ring
        drawArc(
            color = Hud.Red, startAngle = 0f, sweepAngle = 12f, useCenter = false,
            topLeft = Offset(c.x - 124f * u, c.y - 124f * u), size = Size(248f * u, 248f * u),
            style = Stroke(width = 5f * u),
        )
    }
    rotate(spin(t, 90_000L), c) {
        ring(Hud.Cyan, 112f * u, 8f * u, 0.4f, floatArrayOf(1.2f * u, 5.8f * u))
    }
    rotate(spin(t, 22_000L, reverse = true), c) {
        ring(Hud.Gold, 104f * u, 1.5f * u, 0.8f, floatArrayOf(52f * u, 18f * u))
    }

    // core: pulses gently, red and gold like the armor
    val pulse = 1f + 0.03f * sin(t / 600.0).toFloat() + (if (listening) 0.03f else 0f)
    ring(Hud.Cyan, 74f * u * pulse, 1.5f * u, alpha = 0.7f)
    drawCircle(Hud.Bg, radius = 72f * u, alpha = 0.6f)
    drawCircle(
        brush = Brush.radialGradient(
            0f to Hud.Gold.copy(alpha = 0.10f),
            0.75f to Hud.Red.copy(alpha = 0.10f),
            1f to Color.Transparent,
            center = c,
            radius = 72f * u * pulse,
        ),
        radius = 72f * u * pulse,
    )

    // the wave: two closed curves around the core
    for (k in 0..1) {
        val path = Path()
        val dir = if (k == 0) 1f else -1f
        for (i in 0..200) {
            val a = i / 200f * 2f * PI.toFloat()
            val w = sin(a * 7f + t / 240f * dir + k * 2f) * sin(a * 3f - t / 430f) * 13.6f * u * amp
            val r = 80f * u + w + (if (k == 1) 4.8f * u else 0f)
            val x = c.x + cos(a) * r
            val y = c.y + sin(a) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path,
            color = if (k == 0) Hud.Cyan else Hud.Gold,
            alpha = if (k == 0) 0.95f else 0.35f,
            style = Stroke(width = 1.6f * u),
        )
    }
}
