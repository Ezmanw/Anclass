package app.anclass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anclass.Entry
import app.anclass.Phase
import app.anclass.R

/** Opens settings, where the era is chosen. Every era places its own [SettingsButton]. */
val LocalOpenSettings = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
fun SettingsButton(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 24.dp) =
    Pressable(LocalOpenSettings.current, modifier.size(48.dp), "Settings") { pressed ->
        Icon(icon, null, Modifier.size(iconSize), if (pressed) tint.copy(alpha = tint.alpha * .5f) else tint)
    }

class TimerActions(
    val setEntry: (Entry) -> Unit = {},
    val start: (seconds: Int) -> Unit = {},
    val pause: () -> Unit = {},
    val resume: () -> Unit = {},
    /** Back to the full duration, paused. */
    val restart: () -> Unit = {},
    val addMinute: () -> Unit = {},
    val cancel: () -> Unit = {},
)

/** Everything an era needs to draw itself. */
@Immutable
data class TimerUi(
    val phase: Phase,
    val remainingMs: Long,
    val totalMs: Long,
    val entry: Entry,
    val actions: TimerActions = TimerActions(),
) {
    val idle get() = phase == Phase.Idle
    val running get() = phase == Phase.Running
    val ringing get() = phase == Phase.Ringing
    val fraction get() = if (totalMs <= 0) 0f else (remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)

    /** What the big play/pause button does in the current phase. */
    fun toggle() = when (phase) {
        Phase.Idle -> actions.start(entry.seconds)
        Phase.Running -> actions.pause()
        Phase.Paused -> actions.resume()
        Phase.Ringing -> actions.cancel()
    }
}

object Fonts {
    val Droid = FontFamily(Font(R.font.droid_regular), Font(R.font.droid_bold, FontWeight.Bold))
    val Roboto = FontFamily(
        Font(R.font.roboto_thin, FontWeight.Thin), Font(R.font.roboto_light, FontWeight.Light),
        Font(R.font.roboto_regular), Font(R.font.roboto_medium, FontWeight.Medium),
        Font(R.font.roboto_bold, FontWeight.Bold),
    )
    val Google = FontFamily(
        Font(R.font.gflex_regular), Font(R.font.gflex_medium, FontWeight.Medium),
        Font(R.font.gflex_bold, FontWeight.Bold),
    )

    /** Stands in for Helvetica, which can't be redistributed. */
    val Helvetica = FontFamily(Font(R.font.arimo_regular), Font(R.font.arimo_bold, FontWeight.Bold))

    /** Stands in for San Francisco, which can't be redistributed. */
    val Sf = FontFamily(
        Font(R.font.inter_thin, FontWeight.Thin), Font(R.font.inter_extralight, FontWeight.ExtraLight),
        Font(R.font.inter_light, FontWeight.Light), Font(R.font.inter_regular),
        Font(R.font.inter_medium, FontWeight.Medium), Font(R.font.inter_semibold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold),
    )
}

/** Single-line text with fixed-width digits, so countdowns don't wobble. */
@Composable
fun T(
    text: String,
    size: TextUnit,
    color: Color,
    font: FontFamily,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Normal,
    spacing: TextUnit = 0.sp,
    shadow: Shadow? = null,
    align: TextAlign = TextAlign.Unspecified,
) = BasicText(
    text, modifier,
    TextStyle(
        color = color, fontSize = size, fontFamily = font, fontWeight = weight, letterSpacing = spacing,
        shadow = shadow, textAlign = align, fontFeatureSettings = "tnum",
    ),
    maxLines = 1, softWrap = false,
)

fun emboss(color: Color, dy: Float) = Shadow(color, Offset(0f, dy), 0.01f)

fun vertical(vararg stops: Pair<Float, Color>) = Brush.verticalGradient(*stops)

/** A button with no ripple that hands its pressed state to the content, for the pre-Material looks. */
@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.(pressed: Boolean) -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier
            .clickable(source, null, enabled, role = Role.Button, onClick = onClick)
            .semantics { if (label != null) contentDescription = label },
        Alignment.Center,
    ) { content(pressed) }
}

/** Countdown circle. [fraction] is what's left; [gap] is the empty space, in degrees, at each end of the arc. */
@Composable
fun Ring(
    fraction: Float,
    color: Color,
    track: Color,
    stroke: Dp,
    modifier: Modifier = Modifier,
    trackStroke: Dp = stroke,
    cap: StrokeCap = StrokeCap.Butt,
    gap: Float = 0f,
    diamond: Color? = null,
) = Canvas(modifier) {
    val w = stroke.toPx()
    val inset = maxOf(w, if (diamond != null) 12.dp.toPx() else 0f) / 2
    val d = Size(size.width - inset * 2, size.height - inset * 2)
    val at = Offset(inset, inset)
    val spent = (1 - fraction) * 360f
    val capGap = if (fraction in 0.001f..0.999f) gap else 0f
    if (gap == 0f) {
        drawArc(track, 0f, 360f, false, at, d, style = Stroke(trackStroke.toPx()))
    } else if (spent > capGap * 2) {
        drawArc(track, -90f + capGap, spent - capGap * 2, false, at, d, style = Stroke(trackStroke.toPx(), cap = cap))
    }
    val sweep = fraction * 360f - capGap * 2
    if (sweep > 0) drawArc(color, -90f + spent + capGap, sweep, false, at, d, style = Stroke(w, cap = cap))
    if (diamond != null) {
        val a = Math.toRadians((-90.0 + spent))
        val c = Offset(
            center.x + d.width / 2 * kotlin.math.cos(a).toFloat(),
            center.y + d.height / 2 * kotlin.math.sin(a).toFloat(),
        )
        val r = 7.dp.toPx()
        drawPath(
            androidx.compose.ui.graphics.Path().apply {
                moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close()
            },
            diamond,
        )
    }
}

/**
 * A snapping number wheel; the skin is up to [item], which gets its signed distance from the centre in rows.
 * [loop] makes the numbers wrap around.
 */
@Composable
fun Wheel(
    name: String,
    count: Int,
    value: Int,
    onChange: (Int) -> Unit,
    rowHeight: Dp,
    rows: Int,
    modifier: Modifier = Modifier,
    loop: Boolean = true,
    item: @Composable BoxScope.(value: Int, distance: Float) -> Unit,
) {
    val copies = if (loop) 200 else 1
    val home = count * (copies / 2)
    val list = rememberLazyListState(home + value)
    val position by remember {
        derivedStateOf {
            val h = list.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 1
            list.firstVisibleItemIndex + list.firstVisibleItemScrollOffset / h.toFloat()
        }
    }
    val currentValue by rememberUpdatedState(value)
    val report by rememberUpdatedState(onChange)

    LaunchedEffect(value) {
        if (!list.isScrollInProgress && Math.round(position) % count != value) list.scrollToItem(home + value)
    }
    LaunchedEffect(list) {
        // Only while a finger or fling is moving it: programmatic jumps must not echo back.
        snapshotFlow { Math.round(position) to list.isScrollInProgress }.collect { (row, moving) ->
            if (moving && row % count != currentValue) report(row % count)
        }
    }
    LazyColumn(
        modifier.height(rowHeight * rows).semantics { contentDescription = name; stateDescription = "$value" },
        list,
        PaddingValues(vertical = rowHeight * ((rows - 1) / 2f)),
        flingBehavior = rememberSnapFlingBehavior(list),
    ) {
        items(count * copies) { i ->
            Box(Modifier.fillMaxWidth().height(rowHeight), Alignment.Center) { item(i % count, i - position) }
        }
    }
}
