package org.stypox.dicio.ui.home

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.SkillInfo
import org.stypox.dicio.R
import org.stypox.dicio.io.input.SttState
import org.stypox.dicio.io.wake.WakeState
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The Jarvis HUD that replaces the old home screen: reactor with clock and seconds ring in the
 * middle, real telemetry panels, and a console with the conversation at the bottom. It takes the
 * same data as the old home screen, so every skill keeps working as before.
 */
@Composable
fun HudScreen(
    skillContext: SkillContext,
    skills: List<SkillInfo>?,
    interactionLog: InteractionLog,
    sttState: SttState?,
    onSttClick: () -> Unit,
    wakeState: WakeState?,
    onWakeDownload: () -> Unit,
    onWakeDisable: () -> Unit,
    onManualUserInput: (String) -> Unit,
    navigationIcon: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
) {
    // ---- animation clock and frames per second ----
    val frameMillis = remember { mutableLongStateOf(0L) }
    var fps by remember { mutableIntStateOf(0) }
    val fpsHistory = remember { mutableStateListOf<Float>() }
    LaunchedEffect(Unit) {
        var frames = 0
        var windowStart = -1L
        while (true) {
            withFrameMillis { ms ->
                frameMillis.longValue = ms
                if (windowStart < 0) windowStart = ms
                frames += 1
                if (ms - windowStart >= 500) {
                    fps = (frames * 1000f / (ms - windowStart)).roundToInt()
                    fpsHistory.addBounded(fps.toFloat())
                    frames = 0
                    windowStart = ms
                }
            }
        }
    }

    // ---- wall clock, updated a few times per second ----
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    val sessionStart = rememberSaveable { System.currentTimeMillis() }
    var speaking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            speaking = try {
                skillContext.speechOutputDevice.isSpeaking
            } catch (_: Throwable) {
                false
            }
            delay(250)
        }
    }

    // ---- telemetry ----
    val telemetry by rememberTelemetry()
    val netHistory = remember { mutableStateListOf<Float>() }
    LaunchedEffect(telemetry) {
        netHistory.addBounded(telemetry.netDownMbps ?: 0f)
    }
    val refreshRate = LocalView.current.display?.refreshRate?.takeIf { it > 1f } ?: 60f

    // ---- reactor state ----
    val pending = interactionLog.pendingQuestion
    val mode = when {
        sttState == SttState.Listening -> ReactorMode.LISTENING
        pending != null -> ReactorMode.THINKING
        speaking -> ReactorMode.SPEAKING
        else -> ReactorMode.IDLE
    }
    val wakeActive = wakeState == WakeState.NotLoaded || wakeState == WakeState.Loading ||
        wakeState == WakeState.Loaded
    val sttText = sttState?.let { sttFabText(it) } ?: ""
    val status = when (mode) {
        ReactorMode.LISTENING -> stringResource(R.string.hud_status_listening)
        ReactorMode.THINKING -> stringResource(R.string.hud_status_thinking)
        ReactorMode.SPEAKING -> stringResource(R.string.hud_status_speaking)
        ReactorMode.IDLE -> when {
            sttText.isNotEmpty() -> sttText
            wakeActive -> stringResource(R.string.hud_status_wake)
            else -> stringResource(R.string.hud_status_ready)
        }
    }
    val micAction = rememberMicAction(onSttClick)
    var showHelp by rememberSaveable { mutableStateOf(false) }

    val locale: Locale = skillContext.locale
    val utc = now.withZoneSameInstant(ZoneOffset.UTC)
    val two = { n: Int -> n.toString().padStart(2, '0') }

    HudTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Hud.Bg)
                .drawBehind { drawHudBackground() },
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HudHexStrip(frameMillis)

                // header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    navigationIcon()
                    Column(modifier = Modifier.padding(start = 4.dp)) {
                        Text(
                            "J.A.R.V.I.S",
                            style = Hud.title(15.sp).copy(
                                letterSpacing = 4.5.sp,
                                shadow = androidx.compose.ui.graphics.Shadow(Hud.Cyan, blurRadius = 20f),
                            ),
                        )
                        Text(
                            "MK-VII // LOCALE",
                            style = Hud.mono(10.sp, Hud.Gold.copy(alpha = 0.8f)).copy(letterSpacing = 1.6.sp),
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    val online = telemetry.netType != NetType.OFFLINE
                    HudStatusDot(
                        label = if (online) "ONLINE" else "OFFLINE",
                        color = if (online) Hud.Cyan else Hud.Red,
                        frameMillis = frameMillis,
                    )
                }

                // scrollable middle: reactor, date, readouts, setup cards, panels
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val batteryFraction = telemetry.batteryPercent.takeIf { it >= 0 }?.let { it / 100f }
                    HudReactor(
                        frameMillis = frameMillis,
                        mode = mode,
                        batteryFraction = batteryFraction,
                        batteryLow = telemetry.batteryLow,
                        batteryLabel = "PWR " + (telemetry.batteryPercent.takeIf { it >= 0 } ?: "--"),
                        fpsFraction = fps / refreshRate,
                        fpsLabel = "FPS $fps",
                        time = two(now.hour) + ":" + two(now.minute),
                        seconds = ":" + two(now.second),
                        status = status,
                        onClick = micAction,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .fillMaxWidth(0.84f)
                            .widthIn(max = 350.dp),
                    )

                    Text(
                        text = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale)
                            .format(now).uppercase(locale),
                        style = Hud.mono(13.sp).copy(letterSpacing = 2.6.sp, textAlign = TextAlign.Center),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    HudReadouts(
                        listOf(
                            "UTC" to "${two(utc.hour)}:${two(utc.minute)}:${two(utc.second)}",
                            "EPOCH" to now.toEpochSecond().toString(),
                            stringResource(R.string.hud_day) to
                                "${now.dayOfYear}/${now.toLocalDate().lengthOfYear()}",
                            stringResource(R.string.hud_week) to
                                two(now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)),
                        )
                    )

                    if (wakeState != null) {
                        WakeWordWidget(
                            wakeState = wakeState,
                            onWakeDownload = onWakeDownload,
                            onWakeDisable = onWakeDisable,
                        )
                    }

                    HudPanelsGrid(
                        telemetry = telemetry,
                        fps = fps,
                        fpsHistory = fpsHistory,
                        refreshRate = refreshRate,
                        netHistory = netHistory,
                        sessionSeconds = ((now.toInstant().toEpochMilli() - sessionStart) / 1000)
                            .coerceAtLeast(0),
                        wakeActive = wakeActive,
                    )
                }

                HudConsole(
                    skillContext = skillContext,
                    skills = skills,
                    interactionLog = interactionLog,
                    showHelp = showHelp,
                    modifier = Modifier.fillMaxHeight(0.28f),
                )

                HudChips(
                    onCommand = onManualUserInput,
                    onHelp = { showHelp = !showHelp },
                )

                HudInput(
                    sttState = sttState,
                    onSttClick = onSttClick,
                    onSend = onManualUserInput,
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(bottom = 110.dp),
            ) {
                snackbarHost()
            }
        }
    }
}

private fun MutableList<Float>.addBounded(value: Float) {
    add(value)
    while (size > HUD_HISTORY) {
        removeAt(0)
    }
}

/** Grid, top glow and vignette of the original design; drawn once, not every frame */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHudBackground() {
    drawRect(
        Brush.radialGradient(
            0f to Hud.Cyan.copy(alpha = 0.15f),
            1f to Color.Transparent,
            center = Offset(size.width / 2, size.height * 0.22f),
            radius = size.width * 1.1f,
        )
    )
    val step = 24.dp.toPx()
    val line = Hud.Cyan.copy(alpha = 0.05f)
    var y = 0f
    while (y < size.height) {
        drawLine(line, Offset(0f, y), Offset(size.width, y), 1f)
        y += step
    }
    var x = 0f
    while (x < size.width) {
        drawLine(line, Offset(x, 0f), Offset(x, size.height), 1f)
        x += step
    }
    drawRect(
        Brush.radialGradient(
            0.6f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.55f),
            center = Offset(size.width / 2, size.height * 0.45f),
            radius = maxOf(size.width, size.height) * 0.75f,
        )
    )
}

@Composable
private fun HudPanelsGrid(
    telemetry: Telemetry,
    fps: Int,
    fpsHistory: List<Float>,
    refreshRate: Float,
    netHistory: List<Float>,
    sessionSeconds: Long,
    wakeActive: Boolean,
) {
    val t = telemetry
    val gb = { bytes: Long -> String.format(Locale.US, "%.1f GB", bytes / 1_073_741_824.0) }
    val config = LocalConfiguration.current
    val yes = stringResource(R.string.hud_yes)
    val no = stringResource(R.string.hud_no)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // POWER
            HudPanel("POWER", "01", alert = t.batteryLow, modifier = Modifier.weight(1f).fillMaxHeight()) {
                HudBigValue(
                    if (t.batteryPercent >= 0) t.batteryPercent.toString() else "--", "%",
                    if (t.batteryLow) Hud.Red else Hud.Cyan2,
                )
                HudBar((t.batteryPercent.coerceAtLeast(0)) / 100f, alert = t.batteryLow)
                HudRow(
                    stringResource(R.string.hud_state),
                    stringResource(
                        when {
                            t.batteryFull -> R.string.hud_full
                            t.charging -> R.string.hud_charging
                            else -> R.string.hud_in_use
                        }
                    ),
                    if (t.charging) Hud.Gold2 else Hud.Ink,
                )
                HudRow(
                    stringResource(R.string.hud_temp),
                    t.batteryTempC?.let { String.format(Locale.US, "%.1f °C", it) } ?: "—",
                    if ((t.batteryTempC ?: 0f) >= 40f) Hud.Red else Hud.Ink,
                )
                if (t.charging && t.chargeTimeRemainingMs > 0) {
                    val min = t.chargeTimeRemainingMs / 60_000
                    HudRow(
                        stringResource(R.string.hud_recharge),
                        if (min >= 60) "${min / 60} h ${(min % 60).toString().padStart(2, '0')} m" else "$min min",
                    )
                }
            }

            // NETWORK
            val offline = t.netType == NetType.OFFLINE
            HudPanel("NETWORK", "02", alert = offline, modifier = Modifier.weight(1f).fillMaxHeight()) {
                HudBigValue(
                    when (t.netType) {
                        NetType.OFFLINE -> "OFFLINE"
                        NetType.WIFI -> "WI-FI"
                        NetType.CELLULAR -> stringResource(R.string.hud_cellular)
                        NetType.ETHERNET -> "ETH"
                        NetType.OTHER -> "ONLINE"
                    },
                    color = if (offline) Hud.Red else Hud.Cyan2,
                )
                HudSparkline(netHistory, max = null)
                HudRow("DOWN", t.netDownMbps?.let { "${it.roundToInt()} Mbps" } ?: "—")
                HudRow(
                    stringResource(R.string.hud_state),
                    if (offline) "—" else stringResource(
                        if (t.netValidated) R.string.hud_net_validated else R.string.hud_net_limited
                    ),
                    if (!offline && !t.netValidated) Hud.Gold2 else Hud.Ink,
                )
                HudRow(stringResource(R.string.hud_metered), if (offline) "—" else if (t.netMetered) yes else no)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // PERFORMANCE
            val ramAlert = t.lowMemory || t.ramUsedFraction > 0.9f
            HudPanel("PERFORMANCE", "03", alert = ramAlert, modifier = Modifier.weight(1f).fillMaxHeight()) {
                HudBigValue(fps.toString(), "FPS")
                HudSparkline(fpsHistory, max = refreshRate)
                HudRow("FRAME", if (fps > 0) String.format(Locale.US, "%.1f ms", 1000f / fps) else "—")
                HudRow(
                    "RAM",
                    "${(t.ramUsedFraction * 100).roundToInt()} %",
                    if (ramAlert) Hud.Red else Hud.Ink,
                )
                HudRow(stringResource(R.string.hud_free), if (t.ramTotalBytes > 0) gb(t.ramAvailBytes) else "—")
            }

            // SYSTEM
            HudPanel(stringResource(R.string.hud_system), "04", alert = false,
                modifier = Modifier.weight(1f).fillMaxHeight()) {
                HudBigValue(t.cores.toString(), "CORE")
                HudRow("RAM", if (t.ramTotalBytes > 0) gb(t.ramTotalBytes) else "—")
                HudRow(stringResource(R.string.hud_screen), "${config.screenWidthDp}×${config.screenHeightDp} dp")
                HudRow("ANDROID", Build.VERSION.RELEASE)
                HudRow(
                    stringResource(R.string.hud_session),
                    "${(sessionSeconds / 60).toString().padStart(2, '0')}:" +
                        (sessionSeconds % 60).toString().padStart(2, '0'),
                )
                HudRow(
                    stringResource(R.string.hud_wake_word),
                    stringResource(if (wakeActive) R.string.hud_on else R.string.hud_off),
                    if (wakeActive) Hud.Gold2 else Hud.Dim,
                )
            }
        }
    }
}
