package app.anclass.ui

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anclass.Entry
import app.anclass.Era
import app.anclass.Phase
import app.anclass.clockText

val IosTabs: List<Pair<String, ImageVector>> = listOf(
    "World Clock" to Icons.Filled.Language, "Alarm" to Icons.Filled.Alarm,
    "Stopwatch" to Icons.Filled.Timer, "Timer" to Icons.Filled.AvTimer,
)

private class GlossStyle(
    val status: Brush,
    val backdrop: Color,
    val stripe: Color,
    val stripeStep: Float,
    /** How hard the mid-line on glossy buttons is: 0 is iOS 6's plain gradient, 1 is the full 2007 candy shell. */
    val gloss: Float,
    val tabGlow: Brush,
    val tabBar: Brush,
    val radius: Float,
)

private fun style(era: Era): GlossStyle {
    val silver = vertical(0f to Color(0xFFF4F6F8), .5f to Color(0xFFD3D9E0), 1f to Color(0xFFB4BEC9))
    val blueGlow = vertical(0f to Color(0xFFD6F0FF), .5f to Color(0xFF6FC0FA), .52f to Color(0xFF2F95EE), 1f to Color(0xFF59C8FF))
    val blackBar = vertical(0f to Color(0xFF434343), .5f to Color(0xFF242424), .51f to Color(0xFF060606), 1f to Color(0xFF000000))
    return when (era) {
        Era.I1 -> GlossStyle(silver, Color(0xFFC5CCD4), Color(0xFFCBD2D8), 7f, 1f, blueGlow, blackBar, 9f)
        Era.I2 -> GlossStyle(silver, Color(0xFFC5CCD4), Color(0xFFCBD2D8), 7f, .9f, blueGlow, blackBar, 10f)
        Era.I3 -> GlossStyle(silver, Color(0xFFC5CCD4), Color(0xFFCCD3DA), 7f, .8f, blueGlow, blackBar, 10f)
        Era.I4 -> GlossStyle(silver, Color(0xFFC5CCD4), Color(0xFFCDD4DB), 3.5f, .65f, blueGlow, blackBar, 10f)
        Era.I5 -> GlossStyle(silver, Color(0xFFD0D5DC), Color(0xFFD6DBE1), 3.5f, .5f, blueGlow, blackBar, 10f)
        else -> GlossStyle(
            vertical(0f to Color.Black, 1f to Color.Black), Color(0xFFDFE2E6), Color(0xFFE3E6EA), 3f, 0f,
            vertical(0f to Color(0xFFBFE4FF), 1f to Color(0xFF3E9FF0)),
            vertical(0f to Color(0xFF3A3A3A), .04f to Color(0xFF2B2B2B), 1f to Color(0xFF0C0C0C)), 8f,
        )
    }
}

/** iPhone OS 1 to iOS 6: glass, pinstripes and a picker you could swear was a real drum. */
@Composable
fun GlossTimer(era: Era, ui: TimerUi) {
    val st = style(era)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(if (era == Era.I6) Color.Black else Color(0xFFB4BEC9))) {
            Box(Modifier.fillMaxWidth().background(st.status).statusBarsPadding())
            Column(
                Modifier.weight(1f).fillMaxWidth().background(st.backdrop).drawBehind {
                    val step = st.stripeStep.dp.toPx()
                    var x = 0f
                    while (x < size.width) { drawRect(st.stripe, Offset(x, 0f), Size(step / 2, size.height)); x += step }
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (ui.idle) Drum(st, ui) else Countdown(st, ui)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp), Arrangement.SpaceEvenly) {
                    SoundRow(st)
                    if (ui.idle) GlossButton(st, "Start", Green) {
                        val e = ui.entry.normalized()
                        // This picker has no seconds and never allowed less than a minute.
                        ui.actions.start(maxOf(60, e.h * 3600 + e.m * 60))
                    } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlossButton(st, "Cancel", Red, Modifier.weight(1f), ui.actions.cancel)
                        // Pausing arrived with iOS 4; before that a timer could only be cancelled.
                        if (era.version >= 4) GlossButton(st, if (ui.phase == Phase.Paused) "Resume" else "Pause", Silver, Modifier.weight(1f)) { ui.toggle() }
                        else if (ui.phase == Phase.Paused) GlossButton(st, "Resume", Green, Modifier.weight(1f)) { ui.toggle() }
                    }
                }
                // The flip-to-settings button every utility app had in its corner.
                Box(Modifier.fillMaxWidth(), Alignment.CenterEnd) { SettingsButton(Icons.Outlined.Info, Color(0xFF5B6675), iconSize = 21.dp) }
            }
            GlossTabs(st)
        }
        if (ui.ringing) BlueAlert(st, ui)
    }
}

@Composable
private fun Drum(st: GlossStyle, ui: TimerUi) {
    val e = ui.entry.normalized()
    val minutes = if (e.h == 0 && e.m == 0) 1 else e.m
    val row = 44.dp
    Box(Modifier.fillMaxWidth().height(row * 5 + 20.dp).background(vertical(0f to Color(0xFF9A9CA8), .06f to Color(0xFF50535F), .5f to Color(0xFF282B37), 1f to Color(0xFF14161F)))) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 8.dp).fillMaxSize().clip(RoundedCornerShape(5.dp)).background(Color(0xFF15161B))) {
            Row(Modifier.padding(2.dp).fillMaxSize(), Arrangement.spacedBy(2.dp)) {
                DrumWheel("Hours", if (e.h == 1) "hour" else "hours", 24, e.h, false) { ui.actions.setEntry(Entry.of(it, minutes, 0)) }
                DrumWheel("Minutes", if (minutes == 1) "min" else "mins", 60, minutes, true) { ui.actions.setEntry(Entry.of(e.h, it, 0)) }
            }
            // The glass bar over the selected row
            Box(
                Modifier.align(Alignment.Center).fillMaxWidth().height(row).drawBehind {
                    val h = size.height
                    val top = .15f + .3f * st.gloss.coerceAtLeast(.4f)
                    drawRect(vertical(0f to Color(0x558090C8), 1f to Color(0x556070B8)))
                    drawRect(Color.White.copy(alpha = top * .6f), size = Size(size.width, h / 2))
                    drawLine(Color(0xAA5A6496), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                    drawLine(Color(0xAA3A4476), Offset(0f, h), Offset(size.width, h), 1.dp.toPx())
                },
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.DrumWheel(name: String, unit: String, count: Int, value: Int, loop: Boolean, set: (Int) -> Unit) = Box(
    Modifier.weight(1f).fillMaxHeight().background(
        vertical(
            0f to Color(0xFF4B4C58), .1f to Color(0xFF9B9DA9), .3f to Color(0xFFEDEEF2), .5f to Color.White,
            .7f to Color(0xFFEDEEF2), .9f to Color(0xFF9B9DA9), 1f to Color(0xFF4B4C58),
        ),
    ),
    Alignment.Center,
) {
    val etched = emboss(Color.White, 2f)
    Wheel(name, count, value, set, 44.dp, 5, Modifier.fillMaxWidth(), loop) { v, _ ->
        T("$v", 25.sp, Color(0xFF15161B), Fonts.Helvetica, Modifier.padding(end = 58.dp).width(44.dp), FontWeight.Bold, shadow = etched, align = androidx.compose.ui.text.style.TextAlign.End)
    }
    T(unit, 20.sp, Color(0xFF15161B), Fonts.Helvetica, Modifier.align(Alignment.Center).padding(start = 76.dp), FontWeight.Bold, shadow = etched)
}

@Composable
private fun Countdown(st: GlossStyle, ui: TimerUi) = Box(Modifier.fillMaxWidth().height(240.dp), Alignment.Center) {
    val text = clockText(ui.remainingMs, true)
    T(
        text, if (text.length > 5) 72.sp else 96.sp, Color(0xFF35404E), Fonts.Helvetica, weight = if (st.gloss > .6f) FontWeight.Bold else FontWeight.Normal,
        spacing = (-2).sp, shadow = emboss(Color.White, 3f),
    )
}

@Composable
private fun SoundRow(st: GlossStyle) {
    val shape = RoundedCornerShape(st.radius.dp)
    Row(
        Modifier.fillMaxWidth().height(46.dp).clip(shape).background(Color(0xFFF9F9FA)).border(1.dp, Color(0xFFA5ABB2), shape).padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T("When Timer Ends", 17.sp, Color.Black, Fonts.Helvetica, Modifier.weight(1f), FontWeight.Bold)
        T("Marimba", 17.sp, Color(0xFF385487), Fonts.Helvetica)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(24.dp), Color(0xFF7F7F84))
    }
}

/** Light top, dark bottom. */
private val Green = Color(0xFF8FDC7B) to Color(0xFF1F9414)
private val Red = Color(0xFFF08A84) to Color(0xFFB9150F)
private val Silver = Color(0xFFFDFDFD) to Color(0xFFA9B0B9)

@Composable
private fun GlossButton(st: GlossStyle, text: String, colors: Pair<Color, Color>, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) =
    Pressable(onClick, modifier.height(50.dp)) { pressed ->
        val shape = RoundedCornerShape((st.radius + 1).dp)
        val (top, bottom) = colors
        val mid = androidx.compose.ui.graphics.lerp(top, bottom, .5f)
        val g = st.gloss
        val brush = vertical(
            0f to top,
            .5f to androidx.compose.ui.graphics.lerp(mid, androidx.compose.ui.graphics.lerp(top, bottom, .35f), g),
            .51f to androidx.compose.ui.graphics.lerp(mid, androidx.compose.ui.graphics.lerp(bottom, Color.Black, .06f), g),
            1f to androidx.compose.ui.graphics.lerp(bottom, androidx.compose.ui.graphics.lerp(top, bottom, .7f), g),
        )
        Box(Modifier.fillMaxSize().clip(shape).background(brush).background(if (pressed) Color(0x55000000) else Color.Transparent).border(1.5.dp, Color(0xAA2A2E33), shape), Alignment.Center) {
            val light = colors == Silver
            T(text, 21.sp, if (light) Color(0xFF2B2F36) else Color.White, Fonts.Helvetica, weight = FontWeight.Bold, shadow = if (light) emboss(Color.White, 2f) else emboss(Color(0x88000000), -2f))
        }
    }

@Composable
private fun GlossTabs(st: GlossStyle) = Row(Modifier.fillMaxWidth().background(st.tabBar).navigationBarsPadding().height(50.dp), verticalAlignment = Alignment.CenterVertically) {
    val grey = vertical(0f to Color(0xFFB5B5B5), 1f to Color(0xFF6E6E6E))
    IosTabs.forEachIndexed { i, (name, icon) ->
        val on = i == 3
        Column(
            Modifier.weight(1f).padding(horizontal = 2.dp, vertical = 2.dp).fillMaxHeight().clip(RoundedCornerShape(4.dp))
                .background(if (on) Color(0x2EFFFFFF) else Color.Transparent),
            Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            Icon(
                icon, null,
                Modifier.size(28.dp).graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent { drawContent(); drawRect(if (on) st.tabGlow else grey, blendMode = BlendMode.SrcIn) },
                Color.White,
            )
            T(name, 10.sp, if (on) Color.White else Color(0xFF9A9A9A), Fonts.Helvetica, weight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BlueAlert(st: GlossStyle, ui: TimerUi) = Box(
    Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x33000000), Color(0xBB000000)))), Alignment.Center,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.width(284.dp).clip(shape).background(Color(0xF41B2B52)).drawBehind {
            // The curved shine across the top of every alert until iOS 7
            drawOval(vertical(0f to Color(0x99FFFFFF), 1f to Color(0x22FFFFFF)), Offset(-size.width * .2f, -46.dp.toPx()), Size(size.width * 1.4f, 78.dp.toPx()))
        }.border(2.dp, Color(0xCCFFFFFF), shape).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        T("Timer Done", 19.sp, Color.White, Fonts.Helvetica, weight = FontWeight.Bold, shadow = emboss(Color(0x99000000), -2f))
        Spacer(Modifier.height(26.dp))
        Pressable(ui.actions.cancel, Modifier.fillMaxWidth().height(44.dp)) { p ->
            val b = RoundedCornerShape(6.dp)
            Box(
                Modifier.fillMaxSize().alpha(if (p) .6f else 1f).clip(b)
                    .background(vertical(0f to Color(0xFF9DA7C2), .5f to Color(0xFF5C6A92), .51f to Color(0xFF3F4E7C), 1f to Color(0xFF55648F)))
                    .border(1.dp, Color(0x99101830), b),
                Alignment.Center,
            ) { T("OK", 18.sp, Color.White, Fonts.Helvetica, weight = FontWeight.Bold, shadow = emboss(Color(0x99000000), -2f)) }
        }
    }
}
