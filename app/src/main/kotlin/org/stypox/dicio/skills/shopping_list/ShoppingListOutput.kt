package org.stypox.dicio.skills.shopping_list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.SkillOutput
import org.stypox.dicio.io.graphical.Headline

/**
 * What Jarvis says about the list, followed by the whole list as it is now, so that it can be
 * checked at a glance.
 */
class ShoppingListOutput(
    private val speech: String,
    private val items: List<String>,
) : SkillOutput {
    override fun getSpeechOutput(ctx: SkillContext): String = speech

    @Composable
    override fun GraphicalOutput(ctx: SkillContext) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Headline(text = speech)
            for (item in items) {
                Text(
                    text = "• $item",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}
