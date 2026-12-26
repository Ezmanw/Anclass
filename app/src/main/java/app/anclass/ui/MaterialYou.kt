package app.anclass.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anclass.Era
import app.anclass.Phase
import app.anclass.clockText

private class YouStyle(
    val background: Color,
    val card: Color,
    val key: Color,
    val key2: Color,
    val text: Color,
    val dim: Color,
    val primary: Color,
    val onPrimary: Color,
    val nav: Color,
    val pill: Color,
    val onPill: Color,
    /** Android 16+: heavier type, squashier shapes, gapped progress. */
    val expressive: Boolean = false,
)

private fun style(era: Era) = when (era) {
    Era.A12 -> YouStyle(
        Color(0xFFFBFDF7), Color(0xFFE8F0E4), Color(0xFFE3ECDD), Color(0xFFCBE6C6), Color(0xFF191D17), Color(0xFF72796F),
        Color(0xFF3B6939), Color.White, Color(0xFFE9F1E3), Color(0xFFBDEFB5), Color(0xFF07210B),
    )
    Era.A14 -> YouStyle(
        Color(0xFF081416), Color(0xFF0B2022), Color(0xFF0A1D1F), Color(0xFF22495A), Color(0xFFD8E6E8), Color(0xFF7E9094),
        Color(0xFF00DCEB), Color(0xFF00363B), Color(0xFF082124), Color(0xFF224B5A), Color(0xFFCBEAF5),
    )
    Era.A15 -> YouStyle(
        Color(0xFF111318), Color(0xFF1D2024), Color(0xFF1F2228), Color(0xFF3C475C), Color(0xFFE2E2E9), Color(0xFF8E9099),
        Color(0xFFADC6FF), Color(0xFF102F60), Color(0xFF1B1D22), Color(0xFF3F4759), Color(0xFFDBE2F9),
    )
    Era.A16 -> YouStyle(
        Color(0xFF00100F), Color(0xFF05272B), Color(0xFF05272B), Color(0xFF0A4A52), Color(0xFFA8F3FF), Color(0xFF6FA7AE),
        Color(0xFF93F6FF), Color(0xFF00363B), Color(0xFF021B1E), Color(0xFF006A75), Color.White, expressive = true,
    )
    else -> YouStyle( // 17's new blur lives in the system panels; the clock itself stays solid
        Color(0xFF141218), Color(0xFF231F2B), Color(0xFF2E2938), Color(0xFF4A4458), Color(0xFFE9DFF8), Color(0xFF9A92A8),
        Color(0xFFD3BCFD), Color(0xFF38265C), Color(0xFF1D1A22), Color(0xFF4F3D75), Color(0xFFEBDDFF), expressive = true,
    )
}

/** Android 12 to 17: Material You, then Material 3 Expressive. */
@Composable
fun MaterialYouTimer(era: Era, ui: TimerUi) {
    val st = style(era)
    Box(Modifier.fillMaxSize().background(st.background)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(60.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                T(if (st.expressive) "Timers" else "Timer", 22.sp, st.text, Fonts.Google, Modifier.weight(1f), if (st.expressive) FontWeight.Medium else FontWeight.Normal)
                SettingsButton(Icons.Filled.MoreVert, st.dim)
            }
            if (ui.idle) YouSetup(st, ui) else YouRunning(st, ui)
            YouNav(st)
        }
    }
}

/** Expressive buttons squash towards a square while held. */
@Composable
private fun YouButton(st: YouStyle, label: String?, color: Color, onClick: () -> Unit, modifier: Modifier, rest: Dp, content: @Composable BoxScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(if (pressed && st.expressive) 14.dp else rest, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "corner")
    val shape = RoundedCornerShape(corner.coerceAtLeast(0.dp))
    RippleBox(onClick, label, shape, color, modifier, interaction = source, content = content)
}

@Composable
private fun ColumnScope.YouSetup(st: YouStyle, ui: TimerUi) {
    val e = ui.entry
    val set = ui.actions.setEntry
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), Arrangement.Center) {
        val first = listOf(e.h, e.m, e.s).indexOfFirst { it > 0 }
        listOf("h" to e.h, "m" to e.m, "s" to e.s).forEachIndexed { i, (unit, n) ->
            val color = if (first in 0..i) st.primary else st.dim
            T("%02d".format(n), if (st.expressive) 60.sp else 54.sp, color, Fonts.Google, Modifier.alignByBaseline(), if (st.expressive) FontWeight.Bold else FontWeight.Normal)
            T(unit, 20.sp, color, Fonts.Google, Modifier.alignByBaseline().padding(start = 2.dp, end = 10.dp))
        }
    }
    Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (st.expressive) 16.dp else 44.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("00", "0", "<")).forEach { row ->
            Row(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
                row.forEach { k ->
                    // Circles until 15; 16 lets the keys stretch to fill the grid.
                    Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) { YouButton(
                        st, if (k == "<") "Delete digit" else null, if (k == "<") st.key2 else st.key,
                        { set(if (k == "<") e.pop() else k.fold(e) { acc, c -> acc.push(c - '0') }) },
                        if (st.expressive) Modifier.fillMaxSize() else Modifier.aspectRatio(1f), 60.dp,
                    ) {
                        if (k == "<") Icon(Icons.AutoMirrored.Outlined.Backspace, null, Modifier.size(24.dp), st.text)
                        else T(k, 28.sp, st.text, Fonts.Google, weight = if (st.expressive) FontWeight.Medium else FontWeight.Normal)
                    } }
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(100.dp), Alignment.Center) {
        if (e.seconds > 0) YouButton(st, "Start", st.primary, ui::toggle, if (st.expressive) Modifier.height(76.dp).fillMaxWidth(.5f) else Modifier.size(76.dp), 38.dp) {
            Icon(Icons.Filled.PlayArrow, null, Modifier.size(32.dp), st.onPrimary)
        }
    }
}

@Composable
private fun ColumnScope.YouRunning(st: YouStyle, ui: TimerUi) = Box(Modifier.weight(1f).fillMaxWidth().padding(12.dp), Alignment.TopCenter) {
    val shape = RoundedCornerShape(28.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(st.card).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            T(durationName(ui.totalMs), 16.sp, st.text, Fonts.Google, Modifier.weight(1f).padding(start = 4.dp), if (st.expressive) FontWeight.Medium else FontWeight.Normal)
            YouButton(st, "Delete timer", st.key, ui.actions.cancel, Modifier.size(44.dp), 22.dp) { Icon(Icons.Filled.Close, null, Modifier.size(20.dp), st.text) }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f, false).widthIn(max = 280.dp).aspectRatio(1f), Alignment.Center) {
            Ring(
                ui.fraction, st.primary, st.primary.copy(alpha = .28f), if (st.expressive) 11.dp else 8.dp, Modifier.fillMaxSize(),
                cap = StrokeCap.Round, gap = if (st.expressive) 5f else 0f,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val text = clockText(ui.remainingMs)
                T(text, if (text.length > 5) 50.sp else 66.sp, if (ui.ringing) st.primary else st.text, Fonts.Google, weight = if (st.expressive) FontWeight.Bold else FontWeight.Normal)
                if (ui.ringing) T("Time's up", 16.sp, st.dim, Fonts.Google)
                else RippleBox(ui.actions.restart, "Reset", CircleShape, Color.Transparent, Modifier.size(48.dp)) { Icon(Icons.Filled.Refresh, null, Modifier.size(24.dp), st.text) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.height(if (st.expressive) 76.dp else 64.dp).widthIn(max = 280.dp), Arrangement.spacedBy(8.dp)) {
            YouButton(st, "Add one minute", st.key, ui.actions.addMinute, Modifier.weight(1f).fillMaxHeight(), 38.dp) {
                T("+1:00", 18.sp, st.text, Fonts.Google, weight = FontWeight.Medium)
            }
            YouButton(
                st, if (ui.running) "Pause" else if (ui.ringing) "Stop" else "Resume", st.primary, ui::toggle,
                Modifier.weight(1f).fillMaxHeight(), if (st.expressive && ui.phase == Phase.Paused) 20.dp else 38.dp,
            ) {
                Icon(if (ui.running) Icons.Filled.Pause else if (ui.ringing) Icons.Filled.Stop else Icons.Filled.PlayArrow, null, Modifier.size(28.dp), st.onPrimary)
            }
        }
    }
}

private fun durationName(ms: Long): String {
    val t = ms / 1000
    return listOf(t / 3600 to "h", t / 60 % 60 to "m", t % 60 to "s").filter { it.first > 0 }
        .joinToString(" ") { "${it.first}${it.second}" } + " Timer"
}

@Composable
private fun YouNav(st: YouStyle) = Row(Modifier.fillMaxWidth().background(st.nav).navigationBarsPadding().height(if (st.expressive) 68.dp else 76.dp), verticalAlignment = Alignment.CenterVertically) {
    val plural = if (st.expressive) "s" else ""
    listOf(
        "Alarm$plural" to Icons.Filled.Alarm,
        if (st.expressive) "World Clock" to Icons.Outlined.Language else "Clock" to Icons.Outlined.AccessTime,
        "Timer$plural" to Icons.Filled.HourglassEmpty, "Stopwatch" to Icons.Outlined.Timer, "Bedtime" to Icons.Outlined.Bed,
    ).forEachIndexed { i, (name, icon) ->
        val on = i == 2
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(56.dp, 30.dp).clip(CircleShape).background(if (on) st.pill else Color.Transparent), Alignment.Center) {
                Icon(icon, null, Modifier.size(22.dp), if (on) st.onPill else st.dim)
            }
            Spacer(Modifier.height(3.dp))
            T(name, 11.sp, if (on) st.text else st.dim, Fonts.Google, weight = if (on) FontWeight.Bold else FontWeight.Medium)
        }
    }
}
