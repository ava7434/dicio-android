package org.stypox.dicio.ui.home

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.stypox.dicio.R

/**
 * What is still missing for the wake word to work reliably with the screen off.
 */
data class BackgroundListeningIssues(
    /** the system may stop or slow down the wake word service to save battery */
    val batteryOptimized: Boolean,
    /** Android 14+: without this, the app can't open itself when the wake word is heard */
    val fullScreenIntentDenied: Boolean,
) {
    val any get() = batteryOptimized || fullScreenIntentDenied

    companion object {
        fun check(context: Context): BackgroundListeningIssues {
            val powerManager = ContextCompat.getSystemService(context, PowerManager::class.java)
            val batteryOptimized = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                powerManager?.isIgnoringBatteryOptimizations(context.packageName) == false

            val fullScreenIntentDenied = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                ContextCompat.getSystemService(context, NotificationManager::class.java)
                    ?.canUseFullScreenIntent() == false

            return BackgroundListeningIssues(batteryOptimized, fullScreenIntentDenied)
        }
    }
}

@Composable
fun rememberBackgroundListeningIssues(): BackgroundListeningIssues {
    val context = LocalContext.current
    var issues by remember { mutableStateOf(BackgroundListeningIssues.check(context)) }
    // the user changes these in the system settings, so check again when coming back
    LifecycleResumeEffect(null) {
        issues = BackgroundListeningIssues.check(context)
        onPauseOrDispose {}
    }
    return issues
}

@SuppressLint("BatteryLife") // a wake word service is exactly the case this is meant for
fun requestIgnoreBatteryOptimizations(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
    val direct = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${context.packageName}"),
    )
    try {
        context.startActivity(direct)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}

fun openFullScreenIntentSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
    val direct = Intent(
        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
        Uri.parse("package:${context.packageName}"),
    )
    try {
        context.startActivity(direct)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:${context.packageName}"))
        )
    }
}

/**
 * Shown on the home screen once the wake word is set up, but only if something still prevents it
 * from working with the screen off. Disappears as soon as everything is granted.
 */
@Composable
fun BackgroundListeningWidget() {
    val issues = rememberBackgroundListeningIssues()
    if (!issues.any) {
        return
    }
    val context = LocalContext.current

    MessageCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.background_listening_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        if (issues.batteryOptimized) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.background_listening_battery_description),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        }

        if (issues.fullScreenIntentDenied) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.background_listening_full_screen_description),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End),
        ) {
            if (issues.fullScreenIntentDenied) {
                ElevatedButton(onClick = { openFullScreenIntentSettings(context) }) {
                    Text(text = stringResource(R.string.background_listening_full_screen_button))
                }
            }
            if (issues.batteryOptimized) {
                ElevatedButton(onClick = { requestIgnoreBatteryOptimizations(context) }) {
                    Text(text = stringResource(R.string.background_listening_battery_button))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
