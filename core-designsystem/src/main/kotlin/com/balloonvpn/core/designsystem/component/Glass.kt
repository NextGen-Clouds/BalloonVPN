package com.balloonvpn.core.designsystem.component

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.theme.Balloon

/** What lies behind the glass. */
class Backdrop {
    internal var layer: GraphicsLayer? = null
    internal var origin by mutableStateOf(Offset.Zero)
}

/** Records this content, so that glass above it can show it blurred. */
@Composable
fun Modifier.behindGlass(backdrop: Backdrop): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    val layer = rememberGraphicsLayer()
    backdrop.layer = layer
    return onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
}

/** Frosted glass over [backdrop]. Before Android 12 there is no blur, so the glass is less see-through. */
@Composable
fun Modifier.glass(backdrop: Backdrop?, shape: Shape, blur: Dp = 26.dp): Modifier {
    val colors = Balloon.colors
    val edge = Brush.verticalGradient(listOf(colors.sheen, colors.border))
    val blurs = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val tint = colors.elevated.copy(alpha = if (blurs) (if (colors.dark) .62f else .70f) else .96f)
    if (!blurs) return clip(shape).drawWithContent { drawRect(tint); drawContent() }.border(1.dp, edge, shape)
    val blurred = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { blur.toPx() }
    var at by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { at = it.positionInRoot() }
        .clip(shape)
        .drawWithContent {
            backdrop.layer?.let { source ->
                blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                blurred.record {
                    translate(backdrop.origin.x - at.x, backdrop.origin.y - at.y) { drawLayer(source) }
                }
                drawLayer(blurred)
            }
            drawRect(tint)
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (colors.dark) .05f else .3f), Color.Transparent)))
            drawContent()
        }
        .border(1.dp, edge, shape)
}
