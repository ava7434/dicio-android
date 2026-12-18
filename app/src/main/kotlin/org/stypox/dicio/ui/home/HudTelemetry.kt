package org.stypox.dicio.ui.home

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

enum class NetType { OFFLINE, WIFI, CELLULAR, ETHERNET, OTHER }

/**
 * Real data read from the phone, shown in the HUD panels. Every value can be missing (null or -1)
 * if the system doesn't provide it.
 */
data class Telemetry(
    val batteryPercent: Int = -1,
    val charging: Boolean = false,
    val batteryFull: Boolean = false,
    val batteryTempC: Float? = null,
    /** milliseconds until the battery is full, only while charging and only on Android 9+ */
    val chargeTimeRemainingMs: Long = -1,

    val netType: NetType = NetType.OFFLINE,
    val netValidated: Boolean = false,
    val netDownMbps: Float? = null,
    val netMetered: Boolean = false,

    val ramTotalBytes: Long = 0,
    val ramAvailBytes: Long = 0,
    val lowMemory: Boolean = false,

    val cores: Int = Runtime.getRuntime().availableProcessors(),
) {
    val ramUsedFraction: Float
        get() = if (ramTotalBytes <= 0) 0f
                else (1f - ramAvailBytes.toFloat() / ramTotalBytes).coerceIn(0f, 1f)

    val batteryLow: Boolean get() = batteryPercent in 0..19 && !charging

    companion object {
        fun read(context: Context): Telemetry {
            var t = Telemetry()

            // battery: the sticky ACTION_BATTERY_CHANGED broadcast, no receiver needed
            val battery: Intent? = ContextCompat.registerReceiver(
                context,
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            if (battery != null) {
                val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                t = t.copy(
                    batteryPercent = if (level >= 0 && scale > 0) level * 100 / scale else -1,
                    charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL,
                    batteryFull = status == BatteryManager.BATTERY_STATUS_FULL,
                    batteryTempC = if (temp == Int.MIN_VALUE) null else temp / 10f,
                )
            }
            if (t.charging && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val bm = ContextCompat.getSystemService(context, BatteryManager::class.java)
                t = t.copy(chargeTimeRemainingMs = bm?.computeChargeTimeRemaining() ?: -1)
            }

            // network
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val cm = ContextCompat.getSystemService(context, ConnectivityManager::class.java)
                val caps = try {
                    cm?.getNetworkCapabilities(cm.activeNetwork)
                } catch (_: SecurityException) {
                    null
                }
                if (caps != null) {
                    val type = when {
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetType.WIFI
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetType.CELLULAR
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetType.ETHERNET
                        else -> NetType.OTHER
                    }
                    val down = caps.linkDownstreamBandwidthKbps
                    t = t.copy(
                        netType = type,
                        netValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                        netDownMbps = if (down > 0) down / 1000f else null,
                        netMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
                    )
                }
            }

            // memory
            val am = ContextCompat.getSystemService(context, ActivityManager::class.java)
            if (am != null) {
                val info = ActivityManager.MemoryInfo()
                am.getMemoryInfo(info)
                t = t.copy(
                    ramTotalBytes = info.totalMem,
                    ramAvailBytes = info.availMem,
                    lowMemory = info.lowMemory,
                )
            }

            return t
        }
    }
}

/** Reads [Telemetry] once per second while the HUD is shown. */
@Composable
fun rememberTelemetry(): State<Telemetry> {
    val context = LocalContext.current
    return produceState(initialValue = Telemetry(), context) {
        while (true) {
            value = try {
                Telemetry.read(context)
            } catch (_: Throwable) {
                value // keep the previous values if the system refuses something
            }
            delay(1000)
        }
    }
}
