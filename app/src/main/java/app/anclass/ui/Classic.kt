package app.anclass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anclass.Entry
import app.anclass.Era
import app.anclass.Phase
import app.anclass.clockText

// Gradient stops sampled from the AOSP 1.6 / 2.3 framework nine-patches.
private val ButtonUp = vertical(0f to Color(0xFFEAEAEA), .5f to Color(0xFFDADADA), 1f to Color(0xFFD0D0D0))
private val ButtonDown = vertical(0f to Color(0xFFFF9F04), .5f to Color(0xFFFEA50D), 1f to Color(0xFFFBA624))
private val PickerUp = vertical(0f to Color(0xFFF7F7F7), .5f to Color(0xFFDADADA), 1f to Color(0xFFB9B9B9))
private val PickerField = vertical(0f to Color(0xFFBCBCBC), .12f to Color(0xFFDEDEDE), .5f to Color(0xFFF5F5F5), 1f to Color(0xFFF3F3F3))
private val TitleBar = vertical(0f to Color(0xFF9B9B9B), .6f to Color(0xFF7F7F7F), 1f to Color(0xFF848484))
private val Panel = vertical(0f to Color(0xFFCFCFCF), 1f to Color(0xFFADADAD))

/** Android 1.x and 2.x. Neither shipped a timer, so this is one built from that era's stock widgets. */
@Composable
fun ClassicTimer(era: Era, ui: TimerUi) {
    val ginger = era == Era.A2
    val background = if (ginger) Brush.verticalGradient(listOf(Color.Black, Color.Black))
    else Brush.verticalGradient(listOf(Color(0xFF2E2E2E), Color(0xFF1A1A1A), Color(0xFF101010)))

    Box(Modifier.fillMaxSize().background(if (ginger) Color.Black else Color(0xFFD6D6D6)).statusBarsPadding()) {
        Column(Modifier.fillMaxSize().background(background)) {
            Box(Modifier.fillMaxWidth().height(27.dp).background(TitleBar).padding(start = 6.dp), Alignment.CenterStart) {
                T("Timer", 14.sp, Color.White, Fonts.Droid, weight = FontWeight.Bold, shadow = Shadow(Color(0xBB000000), Offset(0f, 2f), 3f))
            }
            Box(Modifier.fillMaxWidth(), Alignment.CenterEnd) { SettingsButton(Icons.Filled.Settings, Color(0xFFBEBEBE)) }
            Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
                when {
                    ui.idle -> Pickers(ui)
                    ginger -> DigitalFace(ui)
                    else -> AnalogFace(ui)
                }
            }
            Row(Modifier.fillMaxWidth().background(Panel).navigationBarsPadding().padding(4.dp, 6.dp, 4.dp, 4.dp)) {
                if (ui.idle) {
                    ClassicButton("Start", Modifier.weight(1f), ui.entry.seconds > 0) { ui.toggle() }
                    ClassicButton("Reset", Modifier.weight(1f)) { ui.actions.setEntry(Entry(0)) }
                } else {
                    ClassicButton(if (ui.phase == Phase.Paused) "Resume" else "Pause", Modifier.weight(1f)) { ui.toggle() }
                    ClassicButton("Cancel", Modifier.weight(1f)) { ui.actions.cancel() }
                }
            }
        }
        if (ui.ringing) ClassicDialog(ui, ginger)
    }
}

@Composable
private fun Pickers(ui: TimerUi) {
    val e = ui.entry.normalized()
    T("Set timer", 22.sp, Color.White, Fonts.Droid)
    Spacer(Modifier.height(20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Picker("hours", e.h, 24) { ui.actions.setEntry(Entry.of(it, e.m, e.s)) }
        Picker("minutes", e.m, 60) { ui.actions.setEntry(Entry.of(e.h, it, e.s)) }
        Picker("seconds", e.s, 60) { ui.actions.setEntry(Entry.of(e.h, e.m, it)) }
    }
}

@Composable
private fun Picker(name: String, value: Int, count: Int, set: (Int) -> Unit) =
    Column(Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PickerButton("Increase $name", true, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)) { set((value + 1) % count) }
        Box(Modifier.fillMaxWidth().height(52.dp).background(PickerField).border(1.dp, Color(0xFF8A8A8A)), Alignment.Center) {
            T("%02d".format(value), 30.sp, Color.Black, Fonts.Droid)
        }
        PickerButton("Decrease $name", false, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)) { set((value + count - 1) % count) }
        Spacer(Modifier.height(8.dp))
        T(name, 14.sp, Color(0xFFBEBEBE), Fonts.Droid)
    }

@Composable
private fun PickerButton(label: String, plus: Boolean, shape: RoundedCornerShape, onClick: () -> Unit) =
    Pressable(onClick, Modifier.fillMaxWidth().height(50.dp), label) { pressed ->
        Canvas(Modifier.fillMaxSize().clip(shape).background(if (pressed) ButtonDown else PickerUp)) {
            val r = 9.dp.toPx()
            val c = Color(0xFF4A4A4A)
            drawLine(c, center - Offset(r, 0f), center + Offset(r, 0f), 4.dp.toPx())
            if (plus) drawLine(c, center - Offset(0f, r), center + Offset(0f, r), 4.dp.toPx())
        }
    }

@Composable
fun ClassicButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Pressable(onClick, modifier.height(50.dp).padding(2.dp), enabled = enabled) { pressed ->
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(if (pressed) ButtonDown else ButtonUp)
                .border(1.dp, Color(0x66000000), RoundedCornerShape(4.dp)),
            Alignment.Center,
        ) { T(text, 18.sp, if (enabled) Color.Black else Color(0x80323232), Fonts.Droid) }
    }

/** 1.x's alarm clock was all about its analog clock face, so the countdown is one too. */
@Composable
private fun AnalogFace(ui: TimerUi) {
    Canvas(Modifier.size(230.dp)) {
        val r = size.minDimension / 2
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFF4F4F4), Color(0xFF8C8C8C))), r)
        drawCircle(Brush.verticalGradient(listOf(Color(0xFF9A9A9A), Color(0xFFE8E8E8))), r * .93f)
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFDFE3E6))), r * .89f)
        repeat(60) {
            rotate(it * 6f) {
                val big = it % 5 == 0
                drawLine(
                    Color(0xFF333333), Offset(center.x, center.y - r * .84f),
                    Offset(center.x, center.y - r * if (big) .72f else .8f), (if (big) 4 else 1.5f).toFloat().dp.toPx() * .8f,
                )
            }
        }
        val sec = (ui.remainingMs + 999) / 1000
        rotate(sec / 60f * 6f % 360f) {
            drawLine(Color(0xFF222222), Offset(center.x, center.y + r * .14f), Offset(center.x, center.y - r * .6f), 7.dp.toPx(), StrokeCap.Round)
        }
        rotate(sec % 60 * 6f) {
            drawLine(Color(0xFFE07A00), Offset(center.x, center.y + r * .2f), Offset(center.x, center.y - r * .74f), 2.5.dp.toPx())
        }
        drawCircle(Color(0xFF222222), 7.dp.toPx())
    }
    Spacer(Modifier.height(18.dp))
    T(clockText(ui.remainingMs, true), 44.sp, Color.White, Fonts.Droid)
    Spacer(Modifier.height(16.dp))
    ClassicProgress(ui.fraction)
}

@Composable
private fun DigitalFace(ui: TimerUi) {
    val text = clockText(ui.remainingMs, true)
    T(
        text, if (text.length > 5) 68.sp else 100.sp, Color(0xFFD8ECFF), Fonts.Droid, spacing = (-2).sp,
        shadow = Shadow(Color(0xFF3B8EDB), Offset.Zero, 28f),
    )
    T(if (ui.running) "Counting down" else "Paused", 16.sp, Color(0xFFBEBEBE), Fonts.Droid)
    Spacer(Modifier.height(28.dp))
    ClassicProgress(ui.fraction)
}

@Composable
private fun ClassicProgress(fraction: Float) = Box(
    Modifier.padding(horizontal = 28.dp).fillMaxWidth().height(20.dp).clip(RoundedCornerShape(5.dp))
        .background(vertical(0f to Color(0xFF9D9E9D), .75f to Color(0xFF5A5D5A), 1f to Color(0xFF747674))),
) {
    Box(
        Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(RoundedCornerShape(5.dp))
            .background(vertical(0f to Color(0xFFFFD300), .75f to Color(0xFFFFB600), 1f to Color(0xFFFFCB00))),
    )
}

@Composable
private fun ClassicDialog(ui: TimerUi, ginger: Boolean) = Box(Modifier.fillMaxSize().background(Color(0x99000000)), Alignment.Center) {
    val shape = RoundedCornerShape(if (ginger) 4.dp else 8.dp)
    Column(
        Modifier.padding(20.dp).fillMaxWidth().clip(shape)
            .background(vertical(0f to Color(0xFF4A4A4A), .12f to Color(0xFF232323), 1f to Color(0xFF181818)))
            .border(2.dp, Color(0xFFD8D8D8), shape),
    ) {
        T("Timer", 20.sp, Color.White, Fonts.Droid, Modifier.padding(14.dp, 12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF6E6E6E)))
        T("Time's up!", 17.sp, Color.White, Fonts.Droid, Modifier.padding(14.dp, 22.dp))
        Row(Modifier.fillMaxWidth().background(Panel).padding(4.dp)) {
            ClassicButton("Dismiss", Modifier.weight(1f)) { ui.actions.cancel() }
            ClassicButton("+1 minute", Modifier.weight(1f)) { ui.actions.addMinute() }
        }
    }
}
