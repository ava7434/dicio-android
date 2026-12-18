package org.stypox.dicio.skills.jarvis

import android.os.BatteryManager
import androidx.core.content.ContextCompat
import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.SkillInfo
import org.dicio.skill.skill.SkillOutput
import org.dicio.skill.standard.StandardRecognizerData
import org.dicio.skill.standard.StandardRecognizerSkill
import org.stypox.dicio.R
import org.stypox.dicio.sentences.Sentences.Jarvis
import org.stypox.dicio.util.getString
import java.time.LocalTime

class JarvisSkill(correspondingSkillInfo: SkillInfo, data: StandardRecognizerData<Jarvis>) :
    StandardRecognizerSkill<Jarvis>(correspondingSkillInfo, data) {

    override suspend fun generateOutput(ctx: SkillContext, inputData: Jarvis): SkillOutput {
        val res = ctx.android.resources
        fun pick(arrayId: Int) = res.getStringArray(arrayId).random()

        return when (inputData) {
            is Jarvis.Status -> {
                val battery = ContextCompat.getSystemService(ctx.android, BatteryManager::class.java)
                    ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    ?.takeIf { it in 0..100 }
                val text = pick(R.array.skill_jarvis_status) +
                    (battery?.let { " " + ctx.getString(R.string.skill_jarvis_battery, it) } ?: "")
                JarvisOutput(text, reopenMicrophone = false)
            }

            is Jarvis.Identity ->
                JarvisOutput(ctx.getString(R.string.skill_jarvis_identity), reopenMicrophone = false)

            is Jarvis.Thanks ->
                JarvisOutput(pick(R.array.skill_jarvis_thanks), reopenMicrophone = false)

            // only the name was said: greet and listen again for the actual command
            is Jarvis.Greeting -> {
                val hour = LocalTime.now().hour
                val greeting = ctx.getString(
                    when (hour) {
                        in 5..12 -> R.string.skill_jarvis_morning
                        in 13..17 -> R.string.skill_jarvis_afternoon
                        in 18..22 -> R.string.skill_jarvis_evening
                        else -> R.string.skill_jarvis_night
                    }
                )
                JarvisOutput(ctx.getString(R.string.skill_jarvis_greeting, greeting), reopenMicrophone = true)
            }
        }
    }
}
