package app.anclass

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class Phase { Idle, Running, Paused, Ringing }

/**
 * The typed-in duration, kept as the raw digits "hhmmss" the Android keypads work with,
 * so that 90 typed on a keypad stays "00h 00m 90s" and only wheels see it as 1:30.
 */
@JvmInline
value class Entry(val digits: Int) {
    val h get() = digits / 10000
    val m get() = digits / 100 % 100
    val s get() = digits % 100
    val seconds get() = h * 3600 + m * 60 + s

    fun push(d: Int) = if (digits < 100_000) Entry(digits * 10 + d) else this
    fun pop() = Entry(digits / 10)

    /** Same duration with minutes and seconds below 60, and within what a 0-23 hour wheel can show. */
    fun normalized() = ofSeconds(seconds.coerceAtMost(MAX_WHEEL))

    companion object {
        private const val MAX_WHEEL = 23 * 3600 + 59 * 60 + 59
        fun of(h: Int, m: Int, s: Int) = Entry(h * 10000 + m * 100 + s)
        fun ofSeconds(t: Int) = of(t / 3600, t / 60 % 60, t % 60)
    }
}

data class TimerState(
    val phase: Phase = Phase.Idle,
    val totalMs: Long = 0,
    /** elapsedRealtime at which a running timer ends. */
    val endsAt: Long = 0,
    /** What is left on a paused timer. */
    val pausedMs: Long = 0,
) {
    fun remaining(now: Long) = when (phase) {
        Phase.Running -> (endsAt - now).coerceAtLeast(0)
        Phase.Paused -> pausedMs
        else -> 0
    }

    fun started(ms: Long, now: Long) = TimerState(Phase.Running, ms, now + ms)
    fun paused(now: Long) =
        if (phase == Phase.Running) copy(phase = Phase.Paused, pausedMs = remaining(now)) else this
    fun resumed(now: Long) =
        if (phase == Phase.Paused) copy(phase = Phase.Running, endsAt = now + pausedMs) else this

    fun plus(ms: Long, now: Long): TimerState = when (phase) {
        Phase.Idle -> this
        Phase.Ringing -> started(ms, now)
        else -> {
            val left = remaining(now) + ms
            copy(totalMs = maxOf(totalMs, left), endsAt = now + left, pausedMs = left)
        }
    }

    fun expired(now: Long) =
        if (phase == Phase.Running && now >= endsAt) copy(phase = Phase.Ringing) else this
}

/** The one timer in the app. Survives era changes, process death and doze. */
@SuppressLint("StaticFieldLeak") // application context only
object TimerEngine {
    private const val CHANNEL = "timer_done"
    private const val NOTIFICATION_ID = 1

    private lateinit var ctx: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var alarms: AlarmManager
    private lateinit var notifications: NotificationManager

    var state by mutableStateOf(TimerState())
        private set
    var entry by mutableStateOf(Entry.of(0, 5, 0))
        private set
    var era by mutableStateOf(Era.A4)
        private set

    fun now() = SystemClock.elapsedRealtime()

    private fun bootCount() = Settings.Global.getInt(ctx.contentResolver, Settings.Global.BOOT_COUNT, 0)

    fun init(app: Context) {
        ctx = app
        prefs = app.getSharedPreferences("timer", Context.MODE_PRIVATE)
        alarms = app.getSystemService(AlarmManager::class.java)
        notifications = app.getSystemService(NotificationManager::class.java)
        entry = Entry(prefs.getInt("entry", entry.digits))
        era = Era.entries.firstOrNull { it.name == prefs.getString("era", null) } ?: era
        val sound = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, "Timer finished", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), sound)
                enableVibration(true)
            },
        )
        // elapsedRealtime restarts at boot, so a timer from a previous boot can't be trusted.
        if (prefs.getInt("boot", -1) == bootCount()) {
            state = TimerState(
                Phase.entries[prefs.getInt("phase", 0)],
                prefs.getLong("total", 0), prefs.getLong("ends", 0), prefs.getLong("paused", 0),
            )
        }
    }

    private fun apply(next: TimerState) {
        if (next == state) return
        val wasRinging = state.phase == Phase.Ringing
        state = next
        prefs.edit().putInt("boot", bootCount()).putInt("phase", next.phase.ordinal)
            .putLong("total", next.totalMs).putLong("ends", next.endsAt).putLong("paused", next.pausedMs).apply()
        if (next.phase == Phase.Running) schedule(next.endsAt) else alarms.cancel(broadcast(TimerReceiver.FIRE))
        if (next.phase == Phase.Ringing) notifyDone() else if (wasRinging) notifications.cancel(NOTIFICATION_ID)
    }

    fun updateEntry(e: Entry) { entry = e; prefs.edit().putInt("entry", e.digits).apply() }
    fun selectEra(e: Era) { era = e; prefs.edit().putString("era", e.name).apply() }

    fun start(seconds: Int) { if (seconds > 0) apply(state.started(seconds * 1000L, now())) }
    fun pause() = apply(state.paused(now()))
    fun resume() = apply(state.resumed(now()))
    fun restart() { if (state.totalMs > 0) apply(TimerState(Phase.Paused, state.totalMs, 0, state.totalMs)) }
    fun addMinute() = apply(state.plus(60_000, now()))
    fun cancel() = apply(TimerState())
    fun checkExpired() = apply(state.expired(now()))

    private fun broadcast(action: String) = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, TimerReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun schedule(at: Long) {
        val fire = broadcast(TimerReceiver.FIRE)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        if (exact) alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, fire)
        else alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, fire)
    }

    fun canNotify() = notifications.areNotificationsEnabled()

    private fun notifyDone() {
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = broadcast(TimerReceiver.STOP)
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("Time's up")
            .setContentText("${clockText(state.totalMs)} timer finished")
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(open)
            .setDeleteIntent(stop)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT // keep ringing until dealt with
        notifications.notify(NOTIFICATION_ID, n)
    }
}

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            FIRE -> TimerEngine.checkExpired()
            STOP -> if (TimerEngine.state.phase == Phase.Ringing) TimerEngine.cancel()
        }
    }

    companion object {
        const val FIRE = "app.anclass.FIRE"
        const val STOP = "app.anclass.STOP"
    }
}

class AnclassApp : Application() {
    override fun onCreate() {
        super.onCreate()
        TimerEngine.init(this)
    }
}

/** 4:59, 1:04:59. Rounds up, so a fresh 5 minute timer reads 5:00 and hits 0:00 exactly when it ends. */
fun clockText(ms: Long, padMinutes: Boolean = false): String {
    val t = (ms + 999) / 1000
    val h = t / 3600
    val m = t / 60 % 60
    val s = t % 60
    return when {
        h > 0 -> "%d:%02d:%02d".format(h, m, s)
        padMinutes -> "%02d:%02d".format(m, s)
        else -> "%d:%02d".format(m, s)
    }
}
