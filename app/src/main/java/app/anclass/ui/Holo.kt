package app.anclass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anclass.clockText

// From AOSP DeskClock 4.2 colors.xml
private val HoloBlue = Color(0xFF33B5E5)
private val HoloRed = Color(0xFFFF4444)
private val Blackish = Color(0xFF1C1E20)
private val Grey = Color(0x80FFFFFF)

/** Android 4: Jelly Bean's DeskClock, the first stock Android timer. */
@Composable
fun HoloTimer(ui: TimerUi) = Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().background(Blackish).navigationBarsPadding()) {
    Row(Modifier.fillMaxWidth().height(48.dp)) {
        listOf(Icons.Filled.HourglassEmpty, Icons.Filled.AccessTime, Icons.Outlined.Timer).forEachIndexed { i, icon ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f), Alignment.Center) { Icon(icon, null, Modifier.size(26.dp), if (i == 0) Color.White else Grey) }
                Box(Modifier.fillMaxWidth().height(if (i == 0) 5.dp else 1.dp).background(HoloBlue))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SettingsButton(Icons.Filled.MoreVert, Color.White, Modifier.weight(1f))
            Box(Modifier.width(48.dp).height(1.dp).background(HoloBlue))
        }
    }
    if (ui.idle) HoloSetup(ui) else HoloRunning(ui)
}

@Composable
private fun Hairline() = Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Color(0x28FFFFFF)))

@Composable
private fun HoloSetup(ui: TimerUi) = Column(Modifier.fillMaxSize()) {
    val set = ui.actions.setEntry
    val e = ui.entry
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f)) {
            listOf("h" to e.h, "m" to e.m, "s" to e.s).forEach { (unit, n) ->
                T("%02d".format(n), 54.sp, Color.White, Fonts.Roboto, weight = if (unit == "s") FontWeight.Light else FontWeight.Bold, spacing = (-1).sp)
                T(unit, 14.sp, Color.White, Fonts.Roboto, Modifier.padding(start = 3.dp, end = 8.dp, top = 12.dp), FontWeight.Bold)
            }
        }
        Pressable({ set(e.pop()) }, Modifier.size(56.dp), "Delete digit") { p ->
            Icon(Icons.AutoMirrored.Filled.Backspace, null, Modifier.size(24.dp), if (p) HoloBlue else Color(0xCCFFFFFF))
        }
    }
    Hairline()
    Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9), listOf(null, 0, null)).forEach { row ->
            Row(Modifier.weight(1f)) {
                row.forEach { d ->
                    if (d == null) Box(Modifier.weight(1f))
                    else Pressable({ set(e.push(d)) }, Modifier.weight(1f).fillMaxHeight()) { p ->
                        Box(Modifier.fillMaxSize().background(if (p) Color(0x8033B5E5) else Color.Transparent), Alignment.Center) {
                            T("$d", 36.sp, Color.White, Fonts.Roboto, weight = FontWeight.Light)
                        }
                    }
                }
            }
        }
    }
    Hairline()
    HoloFooter("Start", e.seconds > 0) { ui.toggle() }
}

@Composable
private fun HoloFooter(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    Pressable(onClick, Modifier.fillMaxWidth().height(60.dp), enabled = enabled) { p ->
        Box(Modifier.fillMaxSize().background(if (p) Color(0x8033B5E5) else Color.Transparent), Alignment.Center) {
            T(text, 24.sp, if (enabled) Color.White else Color(0x44FFFFFF), Fonts.Roboto, weight = FontWeight.Light)
        }
    }

@Composable
private fun HoloRunning(ui: TimerUi) = Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.weight(1f).padding(24.dp), Alignment.Center) {
        Box(Modifier.widthIn(max = 300.dp).aspectRatio(1f), Alignment.Center) {
            Ring(ui.fraction, Color.White, HoloRed, 4.dp, Modifier.fillMaxSize(), diamond = HoloRed)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                val color = if (ui.ringing) HoloRed else Color.White
                val text = clockText(ui.remainingMs, true)
                val cut = text.lastIndexOf(':')
                Row {
                    val size = if (text.length > 5) 52.sp else 72.sp
                    T(text.take(cut), size, color, Fonts.Roboto, weight = FontWeight.Bold, spacing = (-2).sp)
                    T(" " + text.drop(cut + 1), size, color, Fonts.Roboto, weight = FontWeight.Thin, spacing = (-2).sp)
                }
                T(if (ui.ringing) "TIME'S UP" else "TIMER", 14.sp, Grey, Fonts.Roboto, weight = FontWeight.Bold)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Pressable(ui.actions.addMinute, Modifier.weight(1f).height(60.dp), "Add one minute") { p ->
            T("+1'", 24.sp, if (p) HoloBlue else Color.White, Fonts.Roboto, weight = FontWeight.Bold)
        }
        Box(Modifier.weight(1.6f)) {
            HoloFooter(if (ui.running || ui.ringing) "Stop" else "Start") { ui.toggle() }
        }
        Pressable(ui.actions.cancel, Modifier.weight(1f).height(60.dp), "Delete timer") { p ->
            Icon(Icons.Filled.Delete, null, Modifier.size(28.dp), if (p) HoloBlue else Color.White)
        }
    }
}
