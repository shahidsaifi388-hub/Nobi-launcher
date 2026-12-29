package com.nobi.launcher.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.nobi.launcher.clock.render.ClockRenderer
import com.nobi.launcher.clock.render.ClockRenderer.drawClock
import com.nobi.launcher.data.ClockSettings
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.coroutines.delay

/** The live clock. It only ticks while the screen is visible. */
@Composable
fun TimeCodeClock(s: ClockSettings, modifier: Modifier = Modifier) {
    if (!s.visible) return
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(owner, s.showSeconds, refresh) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, i: Intent?) { refresh++ }
            }
            val filter = IntentFilter(Intent.ACTION_TIME_CHANGED).apply {
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_LOCALE_CHANGED)
            }
            context.registerReceiver(receiver, filter)
            try {
                while (true) {
                    now = ZonedDateTime.now()
                    delay(TimeCode.millisToNextTick(System.currentTimeMillis(), s.showSeconds || s.style.name == "ORBITAL"))
                }
            } finally {
                context.unregisterReceiver(receiver)
            }
        }
    }

    val text = TimeCode.format(now, s, Locale.getDefault())
    val systemScale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    val moving = s.animate && !s.reducedMotion && systemScale > 0f && s.intensity > 0f
    val reveal = remember { Animatable(1f) }
    // One short fade and rise when the minute changes: nothing runs in between.
    LaunchedEffect(text.time.take(5), s.style, moving, s.intensity, s.speed) {
        if (moving) {
            reveal.snapTo(1f - s.intensity)
            reveal.animateTo(1f, tween((700 / s.speed).toInt()))
        } else {
            reveal.snapTo(1f)
        }
    }

    Canvas(
        modifier.testTag("clock").semantics { contentDescription = "Time ${text.time} ${text.suffix} ${text.date}" },
    ) {
        val layout = ClockRenderer.layout(text, s, size.width, size.height)
        drawClock(text, s, layout, now.second, reveal.value)
    }
}
