package org.stypox.dicio.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/** Thin line of scrolling hexadecimal characters at the very top, in cyan with gold bytes. */
@Composable
fun HudHexStrip(frameMillis: State<Long>, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val hex: AnnotatedString = remember {
        val digits = "0123456789ABCDEF"
        val random = Random(42)
        buildAnnotatedString {
            repeat(140) {
                val byte = "${digits[random.nextInt(16)]}${digits[random.nextInt(16)]} "
                if (random.nextInt(9) == 0) {
                    withStyle(SpanStyle(color = Hud.Gold.copy(alpha = 0.6f))) { append(byte) }
                } else {
                    append(byte)
                }
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clipToBounds()
            .drawWithCache {
                val layout = textMeasurer.measure(
                    hex,
                    TextStyle(
                        fontFamily = Hud.Mono,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                        color = Hud.Cyan.copy(alpha = 0.45f),
                    ),
                    softWrap = false,
                )
                val w = layout.size.width.toFloat()
                onDrawBehind {
                    // one full turn every 40 seconds, drawn twice to loop seamlessly
                    val x = -(frameMillis.value % 40_000L) / 40_000f * w
                    drawText(layout, topLeft = Offset(x, (size.height - layout.size.height) / 2f))
                    drawText(layout, topLeft = Offset(x + w, (size.height - layout.size.height) / 2f))
                }
            }
    )
}

/**
 * Panel with the corner brackets of the original design; the brackets are gold, and become red
 * when [alert] is true.
 */
@Composable
fun HudPanel(
    title: String,
    number: String,
    alert: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val corner = if (alert) Hud.Red else Hud.Gold
    Column(
        modifier = modifier
            .border(1.dp, Hud.Cyan.copy(alpha = 0.2f))
            .background(
                Brush.linearGradient(
                    listOf(Hud.Cyan.copy(alpha = 0.09f), Hud.Cyan.copy(alpha = 0.02f))
                )
            )
            .drawBehind {
                val len = 10.dp.toPx()
                val sw = 2.dp.toPx()
                val tl = Path().apply {
                    moveTo(0f, len); lineTo(0f, 0f); lineTo(len, 0f)
                }
                val br = Path().apply {
                    moveTo(size.width - len, size.height)
                    lineTo(size.width, size.height)
                    lineTo(size.width, size.height - len)
                }
                drawPath(tl, corner, style = Stroke(sw))
                drawPath(br, corner, style = Stroke(sw))
            }
            .padding(horizontal = 9.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = Hud.title(10.sp, if (alert) Hud.Red else Hud.Cyan), maxLines = 1)
            Text(number, style = Hud.mono(10.sp))
        }
        content()
    }
}

@Composable
fun HudBigValue(value: String, unit: String = "", color: Color = Hud.Cyan2) {
    Text(
        text = buildAnnotatedString {
            append(value)
            if (unit.isNotEmpty()) {
                withStyle(SpanStyle(fontSize = 11.sp, color = Hud.Dim)) { append(" $unit") }
            }
        },
        style = Hud.title(22.sp, color).copy(
            letterSpacing = 0.5.sp,
            shadow = androidx.compose.ui.graphics.Shadow(color, blurRadius = 18f),
        ),
        maxLines = 1,
    )
}

@Composable
fun HudRow(label: String, value: String, valueColor: Color = Hud.Ink) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = Hud.mono(11.sp), maxLines = 1)
        Text(
            value,
            style = Hud.mono(11.sp, valueColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

/** Segmented bar like the original, gold by default and red when [alert] */
@Composable
fun HudBar(fraction: Float, alert: Boolean = false) {
    val color = if (alert) Hud.Red else Hud.Gold
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .height(7.dp)
    ) {
        val seg = 5.dp.toPx()
        val gap = 2.dp.toPx()
        val filled = size.width * fraction.coerceIn(0f, 1f)
        var x = 0f
        while (x < size.width) {
            val w = minOf(seg, size.width - x)
            drawRect(
                color = if (x < filled) color else Hud.Cyan.copy(alpha = 0.14f),
                topLeft = Offset(x, 0f),
                size = androidx.compose.ui.geometry.Size(w, size.height),
            )
            x += seg + gap
        }
    }
}

/** Small line chart of the last values, like the sparklines of the original design */
@Composable
fun HudSparkline(values: List<Float>, max: Float?, color: Color = Hud.Cyan) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .height(32.dp)
    ) {
        for (i in 1..3) {
            val y = size.height * i / 4
            drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, alpha = 0.2f)
        }
        if (values.size < 2) return@Canvas
        val hi = (max ?: values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val pad = 3.dp.toPx()
        val n = HUD_HISTORY - 1
        fun x(i: Int) = size.width - (values.size - 1 - i).toFloat() / n * size.width
        fun y(v: Float) = size.height - pad - (v / hi).coerceIn(0f, 1f) * (size.height - 2 * pad)

        val line = Path()
        values.forEachIndexed { i, v ->
            if (i == 0) line.moveTo(x(i), y(v)) else line.lineTo(x(i), y(v))
        }
        val area = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(x(0), size.height)
            close()
        }
        drawPath(area, color, alpha = 0.14f)
        drawPath(line, color, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

const val HUD_HISTORY = 60

/** Row of readouts under the date: UTC, epoch, day of the year, week */
@Composable
fun HudReadouts(items: List<Pair<String, String>>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val c = Hud.Cyan.copy(alpha = 0.25f)
                drawLine(c, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                drawLine(c, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                // gold tick at both ends
                drawLine(Hud.Gold, Offset(0f, 0f), Offset(14.dp.toPx(), 0f), 2.dp.toPx())
                drawLine(Hud.Gold, Offset(size.width - 14.dp.toPx(), size.height),
                    Offset(size.width, size.height), 2.dp.toPx())
            }
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        for ((label, value) in items) {
            Column {
                Text(label, style = Hud.mono(10.5.sp))
                Text(value, style = Hud.mono(12.sp, Hud.Cyan2))
            }
        }
    }
}

/** Blinking dot followed by a label, e.g. "ONLINE" */
@Composable
fun HudStatusDot(label: String, color: Color, frameMillis: State<Long>) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Canvas(modifier = Modifier.width(7.dp).height(7.dp)) {
            val phase = (frameMillis.value % 2000L) / 2000f
            val alpha = 0.3f + 0.7f * (if (phase < 0.5f) 1f - phase * 2f else (phase - 0.5f) * 2f)
            drawCircle(color, alpha = alpha)
        }
        Text(
            label,
            style = Hud.mono(11.sp, color).copy(letterSpacing = 1.5.sp),
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}
