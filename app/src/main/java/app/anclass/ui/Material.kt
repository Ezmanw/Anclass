package app.anclass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anclass.Era
import app.anclass.clockText
import java.time.LocalTime

/** The clock app tinted itself by the hour from Lollipop to Nougat. Both tables are straight from AOSP. */
private val LollipopHours = longArrayOf(
    0x212121, 0x27232E, 0x2D253A, 0x332847, 0x382A53, 0x3E2C5F, 0x442E6C, 0x393A7A, 0x2E4687, 0x235395, 0x185FA2, 0x0D6BAF,
    0x0277BD, 0x0D6CB1, 0x1861A6, 0x23569B, 0x2D4A8F, 0x383F84, 0x433478, 0x3D3169, 0x382E5B, 0x322B4D, 0x2C273E, 0x272430,
)
private val NougatMorning = longArrayOf(
    0x212121, 0x20222A, 0x202233, 0x1F2242, 0x1E224F, 0x1D225C, 0x1B236B, 0x1A237E, 0x1D2783, 0x232E8B, 0x283593, 0x2C3998, 0x303F9F,
)

/** Overridden in screenshot tests so the hourly colours hold still. */
val LocalHour = staticCompositionLocalOf<Int?> { null }

private class MaterialStyle(
    val background: Color,
    val accent: Color,
    val onAccent: Color,
    val font: FontFamily,
    val text: Color = Color.White,
    val dim: Color = Color(0xB3FFFFFF),
    val track: Color = Color(0x42FFFFFF),
    val ring: Color = accent,
    val statusScrim: Color = Color(0x33000000),
    val labelledTabs: Boolean = false,
    val activeTab: Color = text,
    val card: Color? = null,
    val digitWeight: FontWeight = FontWeight.Light,
)

private fun style(era: Era, hour: Int): MaterialStyle {
    fun rgb(v: Long) = Color(0xFF000000 or v)
    val nougat = rgb(NougatMorning[if (hour <= 12) hour else 24 - hour])
    return when (era) {
        Era.A5 -> MaterialStyle(rgb(LollipopHours[hour]), Color(0xFFFF4081), Color.White, Fonts.Roboto, statusScrim = Color(0x26000000))
        Era.A6 -> MaterialStyle(nougat, Color(0xFFDA4336), Color.White, Fonts.Roboto, statusScrim = Color(0x66000000))
        Era.A7 -> MaterialStyle(nougat, Color(0xFFDA4336), Color.White, Fonts.Roboto, statusScrim = Color(0x66000000), digitWeight = FontWeight.Thin)
        Era.A8 -> MaterialStyle(
            Color(0xFF1B2130), Color(0xFF8AA4F8), Color(0xFF1B2130), Fonts.Roboto, statusScrim = Color.Transparent,
            labelledTabs = true, activeTab = Color(0xFF8AA4F8),
        )
        Era.A9 -> MaterialStyle(
            Color.White, Color(0xFF1A73E8), Color.White, Fonts.Google, text = Color(0xFF202124), dim = Color(0xFF5F6368),
            track = Color(0xFFDADCE0), statusScrim = Color.Transparent, labelledTabs = true, activeTab = Color(0xFF1A73E8), digitWeight = FontWeight.Normal,
        )
        Era.A10 -> MaterialStyle(
            Color(0xFF202124), Color(0xFF8AB4F8), Color(0xFF202124), Fonts.Google, text = Color(0xFFE8EAED), dim = Color(0xFF9AA0A6),
            track = Color(0xFF3C4043), statusScrim = Color.Transparent, labelledTabs = true, activeTab = Color(0xFF8AB4F8), digitWeight = FontWeight.Normal,
        )
        else -> MaterialStyle(
            Color(0xFF17181B), Color(0xFF8AB4F8), Color(0xFF202124), Fonts.Google, text = Color(0xFFE8EAED), dim = Color(0xFF9AA0A6),
            track = Color(0xFF3C4043), statusScrim = Color.Transparent, labelledTabs = true, activeTab = Color(0xFF8AB4F8),
            card = Color(0xFF26282C), digitWeight = FontWeight.Normal,
        )
    }
}

/** Android 5 to 11: Material Design, then the Google Material Theme. */
@Composable
fun MaterialTimer(era: Era, ui: TimerUi) {
    val st = style(era, LocalHour.current ?: LocalTime.now().hour)
    Column(Modifier.fillMaxSize().background(st.background).background(st.statusScrim).statusBarsPadding().background(st.background).navigationBarsPadding()) {
        Tabs(st)
        if (ui.idle) Setup(st, ui) else Running(st, ui, if (era.version >= 9) StrokeCap.Round else StrokeCap.Butt)
        Box(Modifier.fillMaxWidth().height(92.dp), Alignment.Center) {
            if (!ui.idle || ui.entry.seconds > 0) {
                val icon = if (ui.running) Icons.Filled.Pause else if (ui.ringing) Icons.Filled.Stop else Icons.Filled.PlayArrow
                val label = if (ui.running) "Pause" else if (ui.ringing) "Stop" else "Start"
                RippleBox(ui::toggle, label, CircleShape, st.accent, Modifier.size(60.dp), elevation = 6.dp) {
                    Icon(icon, null, Modifier.size(28.dp), st.onAccent)
                }
            }
            if (!ui.idle) Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                TextAction(st, "Delete", ui.actions.cancel)
                if (!ui.ringing && ui.phase == app.anclass.Phase.Paused) TextAction(st, "Reset", ui.actions.restart)
                else TextAction(st, "+1:00", ui.actions.addMinute)
            }
        }
    }
}

@Composable
private fun TextAction(st: MaterialStyle, text: String, onClick: () -> Unit) =
    RippleBox(onClick, null, RoundedCornerShape(4.dp), Color.Transparent, Modifier.width(120.dp).height(48.dp)) {
        T(if (st.font == Fonts.Roboto) text.uppercase() else text, 14.sp, if (st.labelledTabs) st.activeTab else st.text, st.font, weight = FontWeight.Medium)
    }

@Composable
private fun Tabs(st: MaterialStyle) = Row(Modifier.fillMaxWidth().height(if (st.labelledTabs) 72.dp else 56.dp), verticalAlignment = Alignment.CenterVertically) {
    val tabs = listOf(
        "Alarm" to Icons.Filled.Alarm, "Clock" to Icons.Filled.AccessTime,
        "Timer" to Icons.Filled.HourglassEmpty, "Stopwatch" to Icons.Outlined.Timer,
    )
    tabs.forEach { (name, icon) ->
        val on = name == "Timer"
        val color = if (on) st.activeTab else st.dim
        Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f), Arrangement.Center, Alignment.CenterHorizontally) {
                Icon(icon, null, Modifier.size(24.dp), color)
                if (st.labelledTabs) {
                    Spacer(Modifier.height(4.dp))
                    T(if (st.font == Fonts.Roboto) name.uppercase() else name, if (st.font == Fonts.Roboto) 11.sp else 13.sp, color, st.font, weight = FontWeight.Medium)
                }
            }
            val google = st.font == Fonts.Google
            Box(
                Modifier.fillMaxWidth(if (google) .5f else 1f).height(if (google) 3.dp else 2.dp)
                    .background(if (on) st.activeTab else Color.Transparent, if (google) RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp) else RoundedCornerShape(0.dp)),
            )
        }
    }
    SettingsButton(Icons.Filled.MoreVert, st.dim)
}

@Composable
private fun ColumnScope.Setup(st: MaterialStyle, ui: TimerUi) {
    val e = ui.entry
    val set = ui.actions.setEntry
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        val color = if (e.digits > 0 && st.labelledTabs) st.activeTab else st.text
        Row(Modifier.weight(1f), Arrangement.Center) {
            listOf("h" to e.h, "m" to e.m, "s" to e.s).forEach { (unit, n) ->
                T("%02d".format(n), 50.sp, color, st.font, Modifier.alignByBaseline(), st.digitWeight)
                T(unit, 16.sp, color, st.font, Modifier.alignByBaseline().padding(start = 2.dp, end = 10.dp))
            }
        }
        RippleBox({ set(e.pop()) }, "Delete digit", CircleShape, Color.Transparent, Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.Backspace, null, Modifier.size(24.dp), st.dim)
        }
    }
    Box(Modifier.padding(horizontal = 24.dp, vertical = 10.dp).fillMaxWidth().height(1.dp).background(st.track))
    Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 36.dp)) {
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9), listOf(null, 0, null)).forEach { row ->
            Row(Modifier.weight(1f)) {
                row.forEach { d ->
                    if (d == null) Box(Modifier.weight(1f))
                    else RippleBox({ set(e.push(d)) }, null, CircleShape, Color.Transparent, Modifier.weight(1f).fillMaxHeight()) {
                        T("$d", 32.sp, st.text, st.font, weight = if (st.font == Fonts.Roboto) FontWeight.Light else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Running(st: MaterialStyle, ui: TimerUi, cap: StrokeCap) = Box(Modifier.weight(1f).fillMaxWidth().padding(if (st.card != null) 16.dp else 32.dp), Alignment.Center) {
    val card = if (st.card != null) Modifier.clip(RoundedCornerShape(12.dp)).background(st.card).border(1.dp, st.track, RoundedCornerShape(12.dp)).padding(28.dp) else Modifier
    Box(card.widthIn(max = 300.dp).aspectRatio(1f), Alignment.Center) {
        Ring(ui.fraction, st.ring, st.track, if (st.labelledTabs) 6.dp else 4.dp, Modifier.fillMaxSize(), trackStroke = 4.dp, cap = cap)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            T("Timer", 16.sp, st.dim, st.font)
            val text = clockText(ui.remainingMs, st.font == Fonts.Roboto)
            T(text, if (text.length > 5) 50.sp else 68.sp, if (ui.ringing) st.accent else st.text, st.font, weight = st.digitWeight)
            T(if (ui.ringing) "Time's up" else if (ui.running) " " else "Paused", 14.sp, st.dim, st.font)
        }
    }
}

/** Material's basic building block: a shape with a colour and a ripple. */
@Composable
fun RippleBox(
    onClick: () -> Unit,
    label: String?,
    shape: Shape,
    color: Color,
    modifier: Modifier = Modifier,
    elevation: Dp = 0.dp,
    interaction: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = interaction ?: remember { MutableInteractionSource() }
    Box(
        modifier.shadow(elevation, shape).clip(shape).background(color)
            .clickable(source, ripple(), role = Role.Button, onClick = onClick)
            .semantics { if (label != null) contentDescription = label },
        Alignment.Center, content = content,
    )
}
