package app.anclass

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import app.anclass.ui.App
import app.anclass.ui.LocalHour
import app.anclass.ui.TimerUi
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders every era in every phase to app/build/screenshots. Also catches any era that crashes. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi", application = android.app.Application::class)
abstract class ScreenshotTest(private val era: Era) {
    @get:Rule val compose = createComposeRule()

    private fun shoot(phase: Phase, left: Long) {
        val ui = TimerUi(phase, left, 300_000, Entry.of(0, 5, 0))
        compose.setContent { CompositionLocalProvider(LocalHour provides 10) { App(era, {}, ui, false) {} } }
        compose.onRoot().captureRoboImage("build/screenshots/${era.name}_${phase.name}.png")
    }

    @Test fun idle() = shoot(Phase.Idle, 0)
    @Test fun running() = shoot(Phase.Running, 194_000)
    @Test fun ringing() = shoot(Phase.Ringing, 0)

    @Test fun settingsOpenFromEveryEra() {
        var open by mutableStateOf(false)
        compose.setContent { App(era, {}, TimerUi(Phase.Idle, 0, 0, Entry(0)), open) { open = it } }
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Timer style").assertIsDisplayed()
        compose.onNodeWithText(era.title).assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/screenshots/${era.name}_settings.png")
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallPhone() {
        val ui = TimerUi(Phase.Paused, 4_394_000, 5_000_000, Entry.of(1, 23, 20))
        compose.setContent { CompositionLocalProvider(LocalHour provides 10) { App(era, {}, ui, false) {} } }
        compose.onRoot().captureRoboImage("build/screenshots/${era.name}_small.png")
    }
}

// One class per platform so Gradle can run them side by side.
class AndroidScreenshotTest(era: Era) : ScreenshotTest(era) {
    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun eras() = Era.of(Platform.Android).map { arrayOf(it) }
    }
}

class IosScreenshotTest(era: Era) : ScreenshotTest(era) {
    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun eras() = Era.of(Platform.Ios).map { arrayOf(it) }
    }
}
