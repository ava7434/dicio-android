package org.stypox.dicio.ui.home

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.shreyaspatil.permissionflow.compose.rememberPermissionFlowRequestLauncher
import dev.shreyaspatil.permissionflow.compose.rememberPermissionState
import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.SkillInfo
import org.stypox.dicio.R
import org.stypox.dicio.io.input.SttState

/**
 * The command console: what you said ("TU") and what Jarvis answered ("JARVIS"). Answers are the
 * normal skill outputs, so weather cards, timers, yes/no questions etc. keep working.
 */
@Composable
fun HudConsole(
    skillContext: SkillContext,
    skills: List<SkillInfo>?,
    interactionLog: InteractionLog,
    showHelp: Boolean,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val qaCount = interactionLog.interactions.sumOf { it.questionsAnswers.size }
    val pending = interactionLog.pendingQuestion

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Hud.Cyan.copy(alpha = 0.28f))
            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.4f))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            ConsoleLine(jarvis = true) {
                ConsoleText(stringResource(R.string.hud_greeting), jarvis = true)
            }
        }

        if (showHelp && skills != null) {
            item {
                WhatICanDo(skills = skills)
            }
        }

        interactionLog.interactions.forEach { interaction ->
            interaction.questionsAnswers.forEach { qa ->
                qa.question?.let { question ->
                    item {
                        ConsoleLine(jarvis = false) { ConsoleText(question, jarvis = false) }
                    }
                }
                item {
                    ConsoleLine(jarvis = true) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            CompactTypography {
                                qa.answer.GraphicalOutput(ctx = skillContext)
                            }
                        }
                    }
                }
            }
        }

        if (pending != null) {
            item {
                ConsoleLine(jarvis = false) { ConsoleText(pending.userInput, jarvis = false) }
            }
            if (pending.skillBeingEvaluated != null) {
                item {
                    ConsoleLine(jarvis = true) {
                        ConsoleText(stringResource(R.string.hud_status_thinking) + "…", jarvis = true)
                    }
                }
            }
        }
    }

    // always show the last line, like a terminal
    LaunchedEffect(qaCount, pending, showHelp) {
        val last = listState.layoutInfo.totalItemsCount - 1
        if (last >= 0) {
            listState.animateScrollToItem(last)
        }
    }
}

/**
 * Skill outputs use big headlines, made for full-width cards; in the console they are scaled down
 * so that a couple of answers fit at once.
 */
@Composable
private fun CompactTypography(content: @Composable () -> Unit) {
    val t = MaterialTheme.typography
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = t.copy(
            displayLarge = t.headlineMedium,
            displayMedium = t.headlineSmall,
            displaySmall = t.titleLarge,
            headlineLarge = t.titleLarge,
            headlineMedium = t.titleMedium.copy(fontSize = 18.sp, lineHeight = 23.sp),
            headlineSmall = t.titleMedium.copy(fontSize = 17.sp, lineHeight = 22.sp),
            bodyLarge = t.bodyMedium.copy(fontSize = 15.sp),
        ),
        content = content,
    )
}

@Composable
private fun ConsoleLine(jarvis: Boolean, content: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (jarvis) "JARVIS" else stringResource(R.string.hud_you),
            style = Hud.title(9.sp, if (jarvis) Hud.Gold else Hud.Dim).copy(letterSpacing = 1.3.sp),
            modifier = Modifier
                .width(56.dp)
                .padding(top = 4.dp),
            maxLines = 1,
        )
        Column(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

@Composable
private fun ConsoleText(text: String, jarvis: Boolean) {
    Text(
        text = text,
        style = androidx.compose.ui.text.TextStyle(
            fontSize = 15.sp,
            lineHeight = 19.sp,
            color = if (jarvis) Hud.Ink else Hud.Dim,
        ),
    )
}

/** Quick commands; the last one shows or hides the list of what Jarvis can do */
@Composable
fun HudChips(onCommand: (String) -> Unit, onHelp: () -> Unit) {
    val labels = stringArrayResource(R.array.hud_chip_labels)
    val queries = stringArrayResource(R.array.hud_chip_queries)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        labels.zip(queries).forEach { (label, query) ->
            HudChip(label) { onCommand(query) }
        }
        HudChip(stringResource(R.string.hud_help), gold = true, onClick = onHelp)
    }
}

@Composable
private fun HudChip(label: String, gold: Boolean = false, onClick: () -> Unit) {
    val color = if (gold) Hud.Gold else Hud.Cyan
    Text(
        text = label.uppercase(),
        style = Hud.mono(13.sp, if (gold) Hud.Gold2 else Hud.Cyan2),
        maxLines = 1,
        modifier = Modifier
            .border(1.dp, color.copy(alpha = 0.45f))
            .background(color.copy(alpha = 0.07f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

/**
 * Text field for typed commands, plus the microphone, which asks for the permission if needed
 * and otherwise does what the old floating button did (download the model, listen, ...).
 */
@Composable
fun HudInput(
    sttState: SttState?,
    onSttClick: () -> Unit,
    onSend: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    val send = {
        val t = text.trim()
        if (t.isNotEmpty()) {
            onSend(t)
            text = ""
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            textStyle = Hud.mono(16.sp, Hud.Ink),
            cursorBrush = SolidColor(Hud.Gold),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { send() }),
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .border(1.dp, Hud.Cyan.copy(alpha = 0.5f))
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f)),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (text.isEmpty()) {
                        Text(stringResource(R.string.hud_input_hint), style = Hud.mono(16.sp))
                    }
                    inner()
                }
            },
        )

        if (sttState != null) {
            HudMicButton(sttState, onSttClick)
        }

        HudSquareButton(onClick = send) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.hud_send),
                tint = Hud.Cyan,
            )
        }
    }
}

/** Starts listening, or asks for the microphone permission first, like the old floating button */
@Composable
fun rememberMicAction(onSttClick: () -> Unit): () -> Unit {
    val microphonePermission by rememberPermissionState(Manifest.permission.RECORD_AUDIO)
    val launcher = rememberPermissionFlowRequestLauncher()
    return {
        if (microphonePermission.isGranted) {
            onSttClick()
        } else {
            launcher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
        }
    }
}

@Composable
private fun HudMicButton(sttState: SttState, onSttClick: () -> Unit) {
    val listening = sttState == SttState.Listening
    val action = rememberMicAction(onSttClick)
    HudSquareButton(onClick = action, filled = listening) {
        Icon(
            if (listening) Icons.Default.Mic else Icons.Default.MicNone,
            contentDescription = stringResource(R.string.start_listening),
            tint = if (listening) Hud.Bg else Hud.Cyan,
        )
    }
}

@Composable
private fun HudSquareButton(
    onClick: () -> Unit,
    filled: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .border(1.dp, Hud.Cyan.copy(alpha = 0.45f))
            .background(if (filled) Hud.Cyan else Hud.Cyan.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
