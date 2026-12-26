package app.anclass.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anclass.Era
import app.anclass.Platform

private val Bar = Color(0xFF0B0B0C)
private val Raised = Color(0xFF2A2A2D)
private val Dim = Color(0xFFA0A0A6)

/** The timer in its chosen era, with the time machine controls underneath. */
@Composable
fun App(era: Era, onEra: (Era) -> Unit, ui: TimerUi) {
    var picking by rememberSaveable { mutableStateOf(false) }
    BackHandler(picking) { picking = false }
    Column(Modifier.fillMaxSize().background(Bar)) {
        Box(Modifier.weight(1f)) {
            if (picking) EraList(era) { onEra(it); picking = false }
            else Crossfade(era, animationSpec = tween(220), label = "era") { EraScreen(it, ui) }
        }
        EraBar(era, onEra) { picking = !picking }
    }
}

@Composable
fun EraScreen(era: Era, ui: TimerUi) = when (era) {
    Era.A1, Era.A2 -> ClassicTimer(era, ui)
    Era.A4 -> HoloTimer(ui)
    Era.A5, Era.A6, Era.A7, Era.A8, Era.A9, Era.A10, Era.A11 -> MaterialTimer(era, ui)
    Era.A12, Era.A14, Era.A15, Era.A16, Era.A17 -> MaterialYouTimer(era, ui)
    Era.I1, Era.I2, Era.I3, Era.I4, Era.I5, Era.I6 -> GlossTimer(era, ui)
    else -> FlatTimer(era, ui)
}

@Composable
private fun EraBar(era: Era, onEra: (Era) -> Unit, onPick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Bar).navigationBarsPadding().height(56.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.clip(RoundedCornerShape(10.dp)).background(Raised).padding(3.dp)) {
            Platform.entries.forEach { p ->
                val on = p == era.platform
                Box(
                    Modifier.height(34.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (on) Color.White else Color.Transparent)
                        .selectable(on, role = Role.Tab) { onEra(era.counterpart(p)) }
                        .padding(horizontal = 12.dp),
                    Alignment.Center,
                ) { T(p.label, 13.sp, if (on) Color.Black else Color.White, Fonts.Google, weight = FontWeight.Medium) }
            }
        }
        Step(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Older version", era.step(-1), onEra)
        Column(
            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp))
                .clickable(onClickLabel = "Choose a version", role = Role.Button, onClick = onPick),
            Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            T(era.title, 15.sp, Color.White, Fonts.Google, weight = FontWeight.Medium)
            T("${era.year}", 12.sp, Dim, Fonts.Google)
        }
        Step(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Newer version", era.step(1), onEra)
    }
}

@Composable
private fun Step(icon: ImageVector, label: String, to: Era?, onEra: (Era) -> Unit) = Box(
    Modifier.size(48.dp).clip(RoundedCornerShape(24.dp))
        .clickable(enabled = to != null, role = Role.Button) { to?.let(onEra) },
    Alignment.Center,
) { Icon(icon, label, Modifier.size(28.dp), if (to != null) Color.White else Color(0xFF4A4A4F)) }

@Composable
private fun EraList(current: Era, onEra: (Era) -> Unit) {
    val eras = Era.of(current.platform).asReversed()
    val start = (eras.indexOf(current) - 3).coerceAtLeast(0)
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), rememberLazyListState(start)) {
        items(eras) { e ->
            Row(
                Modifier.fillMaxWidth().height(60.dp)
                    .background(if (e == current) Raised else Color.Transparent)
                    .selectable(e == current, role = Role.RadioButton) { onEra(e) }
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                T(e.title, 18.sp, Color.White, Fonts.Google, weight = FontWeight.Medium)
                Spacer(Modifier.width(12.dp))
                T(e.nickname, 14.sp, Dim, Fonts.Google, Modifier.weight(1f))
                T("${e.year}", 14.sp, Dim, Fonts.Google)
            }
        }
    }
}
