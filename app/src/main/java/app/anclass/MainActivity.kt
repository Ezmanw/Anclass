package app.anclass

import android.Manifest
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import app.anclass.ui.App
import app.anclass.ui.TimerActions
import app.anclass.ui.TimerUi

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        setContent {
            val era = TimerEngine.era
            var settings by rememberSaveable { mutableStateOf(false) }
            // Whatever the user is doing, a finished timer comes first.
            LaunchedEffect(TimerEngine.state.phase) { if (TimerEngine.state.phase == Phase.Ringing) settings = false }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !settings && era.darkStatusIcons
                    isAppearanceLightNavigationBars = !settings && era.darkNavIcons
                }
            }
            App(era, TimerEngine::selectEra, liveTimer(), settings) { settings = it }
        }
    }
}

@Composable
private fun liveTimer(): TimerUi {
    val state = TimerEngine.state
    var now by remember { mutableLongStateOf(TimerEngine.now()) }
    LaunchedEffect(state) {
        now = TimerEngine.now()
        while (state.phase == Phase.Running) {
            withFrameNanos { }
            now = TimerEngine.now()
            TimerEngine.checkExpired()
        }
    }
    if (state.phase == Phase.Ringing) FallbackSound()

    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val actions = remember {
        TimerActions(
            setEntry = TimerEngine::updateEntry,
            start = {
                TimerEngine.start(it)
                if (Build.VERSION.SDK_INT >= 33 && !TimerEngine.canNotify()) {
                    askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            pause = TimerEngine::pause,
            resume = TimerEngine::resume,
            restart = TimerEngine::restart,
            addMinute = TimerEngine::addMinute,
            cancel = TimerEngine::cancel,
        )
    }
    return TimerUi(state.phase, state.remaining(now), state.totalMs, TimerEngine.entry, actions)
}

/** The notification normally makes the noise. If the user refused notifications, ring from the screen. */
@Composable
private fun FallbackSound() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val tone = if (TimerEngine.canNotify()) null else {
            RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        }
        tone?.audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        if (Build.VERSION.SDK_INT >= 28) tone?.isLooping = true
        tone?.play()
        onDispose { tone?.stop() }
    }
}
