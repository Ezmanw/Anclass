package app.anclass.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anclass.Era
import app.anclass.Platform

private val Back = Color(0xFF0B0B0C)
private val Raised = Color(0xFF2A2A2D)
private val Dim = Color(0xFFA0A0A6)

/** The timer in its chosen era, or the settings screen where that era is picked. */
@Composable
fun App(era: Era, onEra: (Era) -> Unit, ui: TimerUi, settings: Boolean, onSettings: (Boolean) -> Unit) {
    BackHandler(settings) { onSettings(false) }
    CompositionLocalProvider(LocalOpenSettings provides { onSettings(true) }) {
        if (settings) Settings(era, onEra) { onSettings(false) }
        else Crossfade(era, Modifier.background(Color.Black), tween(220), label = "era") { EraScreen(it, ui) }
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
private fun Settings(era: Era, onEra: (Era) -> Unit, onClose: () -> Unit) = Column(Modifier.fillMaxSize().background(Back).statusBarsPadding()) {
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClose), Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", Modifier.size(24.dp), Color.White)
        }
        T("Settings", 22.sp, Color.White, Fonts.Google, Modifier.padding(start = 8.dp), FontWeight.Medium)
    }
    T("Timer style", 14.sp, Dim, Fonts.Google, Modifier.padding(horizontal = 24.dp, vertical = 8.dp), FontWeight.Medium)
    Row(Modifier.padding(horizontal = 24.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Raised).padding(4.dp)) {
        Platform.entries.forEach { p ->
            val on = p == era.platform
            Box(
                Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(9.dp))
                    .background(if (on) Color.White else Color.Transparent)
                    .selectable(on, role = Role.Tab) { onEra(era.counterpart(p)) },
                Alignment.Center,
            ) { T(p.label, 16.sp, if (on) Color.Black else Color.White, Fonts.Google, weight = FontWeight.Medium) }
        }
    }
    Spacer(Modifier.height(12.dp))
    // A fresh list per platform, so it opens at the selected version.
    key(era.platform) {
        val eras = Era.of(era.platform).asReversed()
        val list = rememberLazyListState((eras.indexOf(era) - 3).coerceAtLeast(0))
        LazyColumn(Modifier.weight(1f), list, WindowInsets.navigationBars.asPaddingValues()) {
            items(eras) { e ->
                Row(
                    Modifier.fillMaxWidth().height(60.dp)
                        .background(if (e == era) Raised else Color.Transparent)
                        .selectable(e == era, role = Role.RadioButton) { onEra(e); onClose() }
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
}
