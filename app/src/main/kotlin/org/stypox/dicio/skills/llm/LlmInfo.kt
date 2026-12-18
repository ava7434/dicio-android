package org.stypox.dicio.skills.llm

import android.content.Context
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.AlwaysWorstScore
import org.dicio.skill.skill.Score
import org.dicio.skill.skill.Skill
import org.dicio.skill.skill.SkillInfo
import org.dicio.skill.skill.SkillOutput
import org.dicio.skill.skill.Specificity
import org.stypox.dicio.R
import org.stypox.dicio.ui.util.loadingProgressString

/**
 * A small language model that runs on the phone and answers what the other skills do not
 * understand. It is used by the fallback skill (see TextFallbackSkill), so this skill never
 * matches a sentence on its own: here there are only the on/off switch and the model settings.
 */
object LlmInfo : SkillInfo("llm") {
    override fun name(context: Context) =
        context.getString(R.string.skill_name_llm)

    override fun sentenceExample(context: Context) =
        context.getString(R.string.skill_sentence_example_llm)

    @Composable
    override fun icon() =
        rememberVectorPainter(Icons.Default.Psychology)

    /** MediaPipe LLM Inference needs Android 7.0 (API 24) or later. */
    val isSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N

    override fun build(ctx: SkillContext): Skill<*>? =
        if (isSupported) NeverMatchingSkill else null

    private object NeverMatchingSkill : Skill<Unit>(LlmInfo, Specificity.LOW) {
        override fun score(ctx: SkillContext, input: String): Pair<Score, Unit> =
            Pair(AlwaysWorstScore, Unit)

        override suspend fun generateOutput(ctx: SkillContext, inputData: Unit): SkillOutput =
            throw IllegalStateException("The llm skill is used only through the fallback skill")
    }

    override val renderSettings: @Composable () -> Unit get() = @Composable {
        LlmSettings()
    }
}

@Composable
private fun LlmSettings() {
    val context = LocalContext.current
    val state by LlmModelManager.state.collectAsState()
    LaunchedEffect(Unit) { LlmModelManager.refresh(context) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { LlmModelManager.import(context, it) } }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.skill_llm_description),
            style = MaterialTheme.typography.bodyMedium,
        )

        when (val s = state) {
            null, LlmModelManager.State.NotInstalled, is LlmModelManager.State.Failed -> {
                if (s is LlmModelManager.State.Failed) {
                    Text(
                        text = stringResource(R.string.skill_llm_failed, s.message),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Button(
                    onClick = { LlmModelManager.download(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.skill_llm_download,
                        Formatter.formatShortFileSize(context, LlmModelManager.DOWNLOAD_SIZE_BYTES)))
                }
                Text(
                    text = stringResource(R.string.skill_llm_download_note),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.skill_llm_import))
                }
            }

            is LlmModelManager.State.Downloading -> {
                val p = s.progress
                if (p.totalBytes > 0) {
                    LinearProgressIndicator(
                        progress = { p.currentBytes.toFloat() / p.totalBytes },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Text(
                    text = stringResource(R.string.skill_llm_downloading,
                        loadingProgressString(context, p.currentBytes, p.totalBytes)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = { LlmModelManager.cancel(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.skill_llm_cancel))
                }
            }

            LlmModelManager.State.Importing -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.skill_llm_importing),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            is LlmModelManager.State.Installed -> {
                Text(
                    text = stringResource(R.string.skill_llm_installed, s.name,
                        Formatter.formatShortFileSize(context, s.sizeBytes)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = { LlmModelManager.delete(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.skill_llm_delete))
                }
            }
        }
    }
}
