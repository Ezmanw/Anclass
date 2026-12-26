package app.anclass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anclass.Entry
import app.anclass.Era
import app.anclass.Phase
import app.anclass.clockText
import kotlin.math.abs

private class FlatStyle(val v: Int) {
    val dark = v >= 10
    val tint = if (dark) Color(0xFFFF9F0A) else Color(0xFFFF3B30)
    val background = if (dark) Color.Black else Color(0xFFF7F7F7)
    val text = if (dark) Color.White else Color.Black
    val dim = if (dark) Color(0xFF8E8E93) else Color(0xFF8E8E93)
    val line = if (dark) Color(0xFF38383A) else Color(0xFFC8C7CC)
    val panel = if (dark) Color(0xFF1C1C1E) else Color.White
    /** iOS 7's hairline Helvetica Neue, firmed up a little every couple of years. */
    val thin = when { v <= 8 -> FontWeight.Thin; v == 9 -> FontWeight.ExtraLight; else -> FontWeight.Light }
    val body = if (v <= 8) FontWeight.Light else FontWeight.Normal
    val hasSeconds = v >= 10
    val hasRing = v >= 11
    val roundedPicker = v >= 14
    val list = v >= 17
}

/** iOS 7 to 18: flat, then dark, then a list. */
@Composable
fun FlatTimer(era: Era, ui: TimerUi) {
    val st = FlatStyle(era.version)
    Box(Modifier.fillMaxSize().background(st.background)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            if (st.list) ListHeader(st)
            else if (st.v < 11) Column {
                Box(Modifier.fillMaxWidth().height(44.dp), Alignment.Center) {
                    T("Timer", 17.sp, st.text, Fonts.Sf, weight = FontWeight.SemiBold)
                    SettingsButton(Icons.Outlined.Settings, st.tint, Modifier.align(Alignment.CenterEnd))
                }
                Line(st)
            } else Box(Modifier.fillMaxWidth(), Alignment.CenterEnd) { SettingsButton(Icons.Outlined.Settings, st.tint) }

            if (st.list) ListBody(st, ui) else SingleBody(st, ui)
            FlatTabs(st)
        }
        if (ui.ringing) if (st.dark) Banner(st, ui) else WhiteAlert(ui)
    }
}

@Composable
private fun Line(st: FlatStyle, modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(.7.dp).background(st.line))

@Composable
private fun ColumnScope.SingleBody(st: FlatStyle, ui: TimerUi) = Column(Modifier.weight(1f).fillMaxWidth()) {
    Box(
        Modifier.weight(1f).fillMaxWidth().background(if (st.dark) Color.Transparent else Color.White).padding(horizontal = 16.dp),
        Alignment.Center,
    ) {
        if (ui.idle) FlatPicker(st, ui) else Box(Modifier.padding(12.dp).widthIn(max = 330.dp).then(if (st.hasRing) Modifier.aspectRatio(1f) else Modifier), Alignment.Center) {
            if (st.hasRing) Ring(ui.fraction, st.tint, Color(0xFF2C2C2E), if (st.v >= 14) 8.dp else 5.dp, Modifier.fillMaxSize(), cap = StrokeCap.Round)
            val text = clockText(ui.remainingMs, true)
            T(text, if (text.length > 5) 58.sp else if (st.hasRing) 78.sp else 88.sp, st.text, Fonts.Sf, weight = st.thin, spacing = (-1).sp)
        }
    }
    if (!st.dark) Line(st)
    val sound = @Composable { FlatSoundRow(st) }
    if (!st.dark) sound()
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), Arrangement.SpaceBetween) {
        CircleButton(st, "Cancel", st.text, Color(0xFF333335), !ui.idle) { ui.actions.cancel() }
        when {
            ui.idle -> CircleButton(st, "Start", Color(0xFF30D158), Color(0xFF0A2A12)) {
                val e = ui.entry.normalized()
                ui.actions.start(if (st.hasSeconds) e.seconds else maxOf(60, e.h * 3600 + e.m * 60))
            }
            ui.phase == Phase.Paused -> CircleButton(st, "Resume", Color(0xFF30D158), Color(0xFF0A2A12)) { ui.toggle() }
            else -> CircleButton(st, "Pause", if (st.dark) st.tint else st.text, Color(0xFF332000)) { ui.toggle() }
        }
    }
    if (st.dark) { sound(); Spacer(Modifier.height(if (st.v >= 14) 24.dp else 8.dp)) }
}

@Composable
private fun FlatPicker(st: FlatStyle, ui: TimerUi) {
    val e = ui.entry.normalized()
    val minutes = if (!st.hasSeconds && e.h == 0 && e.m == 0) 1 else e.m
    val seconds = if (st.hasSeconds) e.s else 0
    val row = if (st.roundedPicker) 32.dp else 36.dp
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        if (st.roundedPicker) Box(Modifier.fillMaxWidth().height(row).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2C2C2E)))
        else Column(Modifier.fillMaxWidth().height(row), Arrangement.SpaceBetween) { Line(st); Line(st) }
        Row(Modifier.fillMaxWidth()) {
            FlatWheel(st, "Hours", if (e.h == 1) "hour" else "hours", 24, e.h, false) { ui.actions.setEntry(Entry.of(it, minutes, seconds)) }
            FlatWheel(st, "Minutes", "min", 60, minutes) { ui.actions.setEntry(Entry.of(e.h, it, seconds)) }
            if (st.hasSeconds) FlatWheel(st, "Seconds", "sec", 60, e.s) { ui.actions.setEntry(Entry.of(e.h, e.m, it)) }
        }
    }
}

@Composable
private fun RowScope.FlatWheel(st: FlatStyle, name: String, unit: String, count: Int, value: Int, loop: Boolean = true, set: (Int) -> Unit) = Box(Modifier.weight(1f), Alignment.Center) {
    val row = if (st.roundedPicker) 32.dp else 36.dp
    Wheel(name, count, value, set, row, 7, Modifier.fillMaxWidth(), loop) { v, d ->
        // Fake the drum: rows shrink, fade and close up as they roll away.
        val away = (abs(d) / 3.5f).coerceAtMost(1f)
        T(
            "$v", 23.sp, st.text, Fonts.Sf,
            Modifier.padding(end = 46.dp).width(36.dp).graphicsLayer {
                alpha = if (abs(d) < .5f) 1f else .55f * (1 - away) + .08f
                scaleY = 1 - away * away * .55f
                translationY = -d * away * away * 9.dp.toPx()
            },
            st.body, align = TextAlign.End,
        )
    }
    T(unit, if (st.dark) 16.sp else 18.sp, st.text, Fonts.Sf, Modifier.padding(start = 50.dp), if (st.roundedPicker) FontWeight.SemiBold else st.body)
}

@Composable
private fun CircleButton(st: FlatStyle, text: String, color: Color, fill: Color, enabled: Boolean = true, onClick: () -> Unit) =
    Pressable(onClick, Modifier.size(82.dp), enabled = enabled) { pressed ->
        val alpha = if (pressed) .5f else if (enabled) 1f else .45f
        val light = !st.dark
        // iOS 7-9: thin outline on grey. iOS 10+: tinted disc with an inner outline.
        val shade = if (light) (if (color == st.text) color else Color(0xFF1FB839)) else color
        Box(Modifier.fillMaxSize().alpha(alpha).clip(CircleShape).background(if (light) Color.White else fill), Alignment.Center) {
            Box(Modifier.fillMaxSize().border(if (light) 1.dp else 0.dp, if (light) shade.copy(alpha = .5f) else Color.Transparent, CircleShape))
            if (!light) Box(Modifier.padding(2.dp).fillMaxSize().border(2.dp, Color.Black, CircleShape))
            T(text, 16.sp, shade, Fonts.Sf, weight = st.body)
        }
    }

@Composable
private fun FlatSoundRow(st: FlatStyle) {
    val card = st.v >= 13
    val shape = RoundedCornerShape(if (card) 10.dp else 0.dp)
    Column(Modifier.padding(horizontal = if (card) 16.dp else 0.dp)) {
        if (!card && st.dark) Line(st)
        Row(
            Modifier.fillMaxWidth().height(48.dp).clip(shape).background(if (card || !st.dark) st.panel else Color.Transparent).padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            T("When Timer Ends", 17.sp, st.text, Fonts.Sf, Modifier.weight(1f), st.body)
            T("Radar", 17.sp, st.dim, Fonts.Sf, weight = st.body)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(22.dp), Color(0xFF6C6C70))
        }
        if (!card) Line(st)
    }
}

// iOS 17+ -----------------------------------------------------------------------------------------

@Composable
private fun ListHeader(st: FlatStyle) = Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    T("Timers", if (st.v >= 18) 34.sp else 32.sp, st.text, Fonts.Sf, Modifier.weight(1f), FontWeight.Bold, (-.5).sp)
    SettingsButton(Icons.Outlined.Settings, st.tint)
}

private val Presets = listOf(60, 180, 300, 600, 900, 1800)

@Composable
private fun ColumnScope.ListBody(st: FlatStyle, ui: TimerUi) = Column(
    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
) {
    if (ui.idle) {
        FlatPicker(st, ui)
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp), Arrangement.SpaceBetween) {
            CircleButton(st, "Cancel", st.text, Color(0xFF333335), false) {}
            CircleButton(st, "Start", Color(0xFF30D158), Color(0xFF0A2A12), ui.entry.seconds > 0) { ui.toggle() }
        }
        Spacer(Modifier.height(8.dp))
    } else {
        Line(st)
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T(clockText(ui.remainingMs, true), 58.sp, if (ui.running) st.text else st.dim, Fonts.Sf, weight = FontWeight.Light, spacing = (-2).sp)
                T(spell(ui.totalMs), 16.sp, if (ui.running) st.text else st.dim, Fonts.Sf)
            }
            Pressable({ ui.toggle() }, Modifier.size(64.dp), if (ui.running) "Pause" else "Resume") { p ->
                Ring(ui.fraction, st.tint, Color(0xFF332000), 4.dp, Modifier.fillMaxSize(), cap = StrokeCap.Round)
                Icon(if (ui.running) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, Modifier.size(30.dp).alpha(if (p) .5f else 1f), st.tint)
            }
        }
        Line(st)
        Pressable(ui.actions.cancel, Modifier.fillMaxWidth().height(48.dp)) { p ->
            T("Cancel Timer", 17.sp, Color(0xFFFF453A).copy(alpha = if (p) .5f else 1f), Fonts.Sf)
        }
    }
    // There is only one timer underneath, so don't offer a second while it runs.
    if (!ui.idle) return@Column
    Spacer(Modifier.height(12.dp))
    T("Presets", 20.sp, st.text, Fonts.Sf, Modifier.padding(bottom = 8.dp), FontWeight.Bold)
    Presets.forEach { sec ->
        Line(st)
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T(clockText(sec * 1000L), 42.sp, st.dim, Fonts.Sf, weight = FontWeight.Light, spacing = (-1).sp)
                T(spell(sec * 1000L), 15.sp, st.dim, Fonts.Sf)
            }
            Pressable({ ui.actions.start(sec) }, Modifier.size(54.dp), "Start ${spell(sec * 1000L)}") { p ->
                Box(Modifier.fillMaxSize().alpha(if (p) .5f else 1f).clip(CircleShape).background(Color(0xFF0A2A12)), Alignment.Center) {
                    Icon(Icons.Filled.PlayArrow, null, Modifier.size(30.dp), Color(0xFF30D158))
                }
            }
        }
    }
}

private fun spell(ms: Long): String {
    val t = ms / 1000
    return listOf(t / 3600 to "hr", t / 60 % 60 to "min", t % 60 to "sec").filter { it.first > 0 }.joinToString(", ") { "${it.first} ${it.second}" }
}

@Composable
private fun FlatTabs(st: FlatStyle) = Column(Modifier.background(if (st.dark) Color(0xFF161617) else Color(0xFFF8F8F8)).navigationBarsPadding()) {
    Line(st)
    Row(Modifier.fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically) {
        IosTabs.forEachIndexed { i, (name, icon) ->
            val c = if (i == 3) st.tint else Color(0xFF8E8E93)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, Modifier.size(27.dp), c)
                T(if (st.list && (i == 1 || i == 3)) name + "s" else name, 10.sp, c, Fonts.Sf, weight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun WhiteAlert(ui: TimerUi) = Scrim {
    Column(Modifier.width(270.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFF8F8F8)), horizontalAlignment = Alignment.CenterHorizontally) {
        T("Timer Done", 17.sp, Color.Black, Fonts.Sf, Modifier.padding(vertical = 26.dp), FontWeight.SemiBold)
        Box(Modifier.fillMaxWidth().height(.7.dp).background(Color(0xFFC8C7CC)))
        Pressable(ui.actions.cancel, Modifier.fillMaxWidth().height(44.dp)) { p ->
            Box(Modifier.fillMaxSize().background(if (p) Color(0xFFE0E0E0) else Color.Transparent), Alignment.Center) { T("OK", 17.sp, Color(0xFF007AFF), Fonts.Sf, weight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun Scrim(content: @Composable BoxScope.() -> Unit) = Box(Modifier.fillMaxSize().background(Color(0x66000000)), Alignment.Center, content = content)

@Composable
private fun BoxScope.Banner(st: FlatStyle, ui: TimerUi) = Row(
    Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(8.dp).fillMaxWidth()
        .clip(RoundedCornerShape(if (st.v >= 16) 32.dp else 14.dp)).background(Color(0xFF2C2C2E)).padding(14.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(40.dp).clip(CircleShape).background(st.tint), Alignment.Center) {
        Icon(if (st.v >= 16) Icons.Filled.Notifications else Icons.Filled.AvTimer, null, Modifier.size(24.dp), Color.Black)
    }
    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
        T("Timer", 16.sp, Color.White, Fonts.Sf, weight = FontWeight.SemiBold)
        T("Time's up", 14.sp, st.dim, Fonts.Sf)
    }
    Pressable(ui.actions.cancel, Modifier.height(44.dp).width(76.dp)) { p ->
        Box(Modifier.fillMaxSize().alpha(if (p) .5f else 1f).clip(CircleShape).background(st.tint), Alignment.Center) { T("Stop", 16.sp, Color.Black, Fonts.Sf, weight = FontWeight.SemiBold) }
    }
}
