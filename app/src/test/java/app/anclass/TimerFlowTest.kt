package app.anclass

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

/** The real activity and engine, driven through the UI. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
class TimerFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<Context>()
    private val alarms get() = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val notes get() = shadowOf(app.getSystemService(NotificationManager::class.java))

    @Before fun reset() {
        compose.runOnUiThread { TimerEngine.cancel(); TimerEngine.updateEntry(Entry(0)); TimerEngine.selectEra(Era.A4) }
        compose.waitForIdle()
    }

    private fun fire() = compose.runOnUiThread {
        TimerReceiver().onReceive(app, Intent(TimerReceiver.FIRE))
    }

    @Test fun typeStartSwitchEraRingAndStop() {
        compose.onNodeWithText("9").performClick()
        compose.onNodeWithText("0").performClick()
        compose.mainClock.autoAdvance = false // a running timer never goes idle
        compose.onNodeWithText("Start").performClick()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(Phase.Running, TimerEngine.state.phase)
        assertEquals(90_000, TimerEngine.state.totalMs)
        assertEquals(TimerEngine.state.endsAt, alarms.scheduledAlarms.single().triggerAtMs)

        // Changing era must not touch the timer.
        val before = TimerEngine.state
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("iOS").performClick()
        assertEquals(Platform.Ios, TimerEngine.era.platform)
        assertEquals(before, TimerEngine.state)

        fire()
        assertEquals("an early alarm is ignored", Phase.Running, TimerEngine.state.phase)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(91))
        fire()
        assertEquals(Phase.Ringing, TimerEngine.state.phase)
        val n = notes.allNotifications.single()
        assertTrue(n.flags and Notification.FLAG_INSISTENT != 0)

        compose.runOnUiThread { TimerReceiver().onReceive(app, Intent(TimerReceiver.STOP)) }
        assertEquals(Phase.Idle, TimerEngine.state.phase)
        assertEquals(0, notes.size())
    }

    @Test fun runningTimerSurvivesProcessDeath() {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { TimerEngine.start(120) }
        val before = TimerEngine.state
        compose.runOnUiThread { TimerEngine.init(app) }
        assertEquals(before, TimerEngine.state)
        assertTrue(TimerEngine.state.remaining(SystemClock.elapsedRealtime()) in 1..120_000)
        assertEquals(1, alarms.scheduledAlarms.size)
        compose.runOnUiThread { TimerEngine.pause() }
        assertEquals("pausing cancels the alarm", 0, alarms.scheduledAlarms.size)
    }

    @Test fun wheelsSetTheTime() = listOf(Era.I1, Era.I7, Era.I14, Era.I18).forEach { era ->
        compose.runOnUiThread { TimerEngine.updateEntry(Entry.of(0, 5, 0)); TimerEngine.selectEra(era) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Minutes").performTouchInput { swipeUp(centerY, centerY - height / 4f, 600) }
        compose.waitForIdle()
        assertNotEquals("$era", 5, TimerEngine.entry.m)
        assertEquals("$era", 0, TimerEngine.entry.h)
    }

    @Test fun pickingAnEraFromTheList() {
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Gingerbread").performClick()
        assertEquals(Era.A2, TimerEngine.era)
        compose.onNodeWithContentDescription("Increase seconds").performClick()
        assertEquals(1, TimerEngine.entry.seconds)
        assertNotNull(compose.onNodeWithText("Start").fetchSemanticsNode())
    }
}
