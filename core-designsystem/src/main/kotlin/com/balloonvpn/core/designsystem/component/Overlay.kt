package com.balloonvpn.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class SheetEntry {
    var visible by mutableStateOf(false)
    var title by mutableStateOf<String?>(null)
    var content by mutableStateOf<@Composable ColumnScope.() -> Unit>({})
    var onDismiss: () -> Unit = {}
}

enum class ToastKind { INFO, GOOD, BAD, COIN }

internal data class ToastMessage(val text: String, val kind: ToastKind, val id: Int)

/** Sheets and messages live above the whole app, so the glass can blur everything under them. */
class Overlay {
    internal val sheets = mutableStateListOf<SheetEntry>()
    internal var toast by mutableStateOf<ToastMessage?>(null)
    private var count = 0

    fun show(text: String, kind: ToastKind = ToastKind.INFO) {
        toast = ToastMessage(text, kind, count++)
    }

    val sheetOpen: Boolean get() = sheets.any { it.visible }
}

val LocalOverlay = staticCompositionLocalOf { Overlay() }

/** A panel from below. It is declared where it is used and drawn above everything. */
@Composable
fun BalloonSheet(visible: Boolean, onDismiss: () -> Unit, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val overlay = LocalOverlay.current
    val entry = remember { SheetEntry() }
    SideEffect {
        entry.title = title
        entry.content = content
        entry.onDismiss = onDismiss
        entry.visible = visible
    }
    DisposableEffect(overlay) {
        overlay.sheets += entry
        onDispose { overlay.sheets -= entry }
    }
}

/** A sheet about one thing. It keeps showing that thing while it slides away. */
@Composable
fun <T : Any> SheetFor(item: T?, onDismiss: () -> Unit, title: @Composable (T) -> String? = { null }, content: @Composable ColumnScope.(T) -> Unit) {
    var last by remember { mutableStateOf(item) }
    if (item != null && item != last) SideEffect { last = item }
    val shown = item ?: last
    BalloonSheet(item != null, onDismiss, shown?.let { title(it) }) { if (shown != null) content(shown) }
}

@Composable
fun OverlayLayer(overlay: Overlay, backdrop: Backdrop?, closeLabel: String) {
    Box(Modifier.fillMaxSize()) {
        overlay.sheets.forEach { entry -> androidx.compose.runtime.key(entry) { Sheet(entry, backdrop, closeLabel) } }
        Toast(overlay)
    }
}

@Composable
private fun Sheet(entry: SheetEntry, backdrop: Backdrop?, closeLabel: String) {
    val motion = Balloon.motion
    val shown by animateFloatAsState(if (entry.visible) 1f else 0f, motion.sheet(), label = "sheet")
    if (!entry.visible && shown == 0f) return
    val drag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val limit = with(LocalDensity.current) { 110.dp.toPx() }
    LaunchedEffect(entry.visible) { if (entry.visible) drag.snapTo(0f) }
    BackHandler(entry.visible) { entry.onDismiss() }

    suspend fun settle(velocity: Float) {
        if (drag.value > limit || velocity > 1_600f) entry.onDismiss() else drag.animateTo(0f, motion.card())
    }

    val scrolling = remember(entry) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0 || drag.value <= 0f) return Offset.Zero
                val used = available.y.coerceAtLeast(-drag.value)
                scope.launch { drag.snapTo(drag.value + used) }
                return Offset(0f, used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0 || source != NestedScrollSource.UserInput) return Offset.Zero
                scope.launch { drag.snapTo(drag.value + available.y) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drag.value <= 0f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }
    val c = Balloon.colors
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = shown }.background(c.scrim)
                .clickable(remember { MutableInteractionSource() }, null, onClickLabel = closeLabel) { entry.onDismiss() },
        )
        val height = maxHeight
        Column(
            Modifier.align(Alignment.BottomCenter).widthIn(max = Dimens.maxWidth).fillMaxWidth()
                .graphicsLayer { translationY = (1f - shown) * size.height + drag.value }
                .statusBarsPadding().padding(top = 24.dp)
                .glass(backdrop, Dimens.sheet, blur = 34.dp)
                .semantics { isTraversalGroup = true; paneTitle = entry.title ?: closeLabel }
                .clickable(remember { MutableInteractionSource() }, null, enabled = false) {}
                .draggable(rememberDraggableState { d -> scope.launch { drag.snapTo((drag.value + d).coerceAtLeast(0f)) } }, Orientation.Vertical, onDragStopped = { settle(it) })
                .imePadding().navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.padding(top = 10.dp, bottom = 6.dp).width(40.dp).height(4.dp).clip(CircleShape).background(c.text3.copy(alpha = .6f)))
            entry.title?.let {
                Text(it, Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() }, style = Balloon.type.subtitle, textAlign = TextAlign.Center)
            }
            Column(
                Modifier.fillMaxWidth().heightIn(max = height * .82f).nestedScroll(scrolling).verticalScroll(rememberScrollState())
                    .padding(start = Dimens.margin, end = Dimens.margin, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = entry.content,
            )
        }
    }
}

@Composable
private fun Toast(overlay: Overlay) {
    val message = overlay.toast
    var last by remember { mutableStateOf(message) }
    if (message != null && message != last) SideEffect { last = message }
    LaunchedEffect(message) {
        if (message != null) {
            delay(2_800)
            if (overlay.toast == message) overlay.toast = null
        }
    }
    val c = Balloon.colors
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = Dimens.margin, vertical = 10.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            message != null,
            enter = slideInVertically(Balloon.motion.sheet()) { -it } + fadeIn(Balloon.motion.fade()),
            exit = slideOutVertically(Balloon.motion.sheet()) { -it } + fadeOut(Balloon.motion.fade()),
        ) {
            val it = message ?: last ?: return@AnimatedVisibility
            val (icon: ImageVector, tint) = when (it.kind) {
                ToastKind.INFO -> BalloonIcons.Info to c.primary2
                ToastKind.GOOD -> BalloonIcons.Check to c.success
                ToastKind.BAD -> BalloonIcons.Warning to c.error
                ToastKind.COIN -> BalloonIcons.Coin to c.gold
            }
            Row(
                Modifier.widthIn(max = 480.dp).glass(null, Dimens.cardSmall).semantics { liveRegion = LiveRegionMode.Polite }.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, Modifier.size(20.dp), tint = tint)
                Text(it.text, style = Balloon.type.secondary)
            }
        }
    }
}

/** Asks before something that cannot be taken back. */
@Composable
fun ConfirmSheet(visible: Boolean, title: String, text: String, confirm: String, cancel: String, onConfirm: () -> Unit, onDismiss: () -> Unit, danger: Boolean = false, busy: Boolean = false) {
    BalloonSheet(visible, onDismiss, title) {
        Text(text, Modifier.fillMaxWidth().padding(bottom = 8.dp), style = Balloon.type.secondary, color = Balloon.colors.text2, textAlign = TextAlign.Center)
        BalloonButton(confirm, onConfirm, Modifier.fillMaxWidth(), kind = if (danger) ButtonKind.DANGER else ButtonKind.PRIMARY, loading = busy)
        BalloonButton(cancel, onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    }
}
