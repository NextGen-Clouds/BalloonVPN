package com.balloonvpn.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.balloonvpn.core.designsystem.theme.Balloon

/** The app's answer to a finger: the thing gives way a little and brightens. */
@Composable
fun Modifier.tap(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    label: String? = null,
    shrink: Float = .97f,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val haptics = Balloon.haptics
    val light = Balloon.colors.text
    val scale by animateFloatAsState(if (pressed && !Balloon.motion.reduced) shrink else 1f, Balloon.motion.press(), label = "press")
    val glow by animateFloatAsState(if (pressed) .07f else if (focused) .05f else 0f, Balloon.motion.press(), label = "glow")
    return graphicsLayer { scaleX = scale; scaleY = scale }
        .drawWithContent {
            drawContent()
            if (glow > .001f) drawRoundRect(light.copy(alpha = glow.coerceIn(0f, 1f)), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension.coerceAtMost(60f) / 2))
        }
        .clickable(source, indication = null, enabled = enabled, onClickLabel = label, role = role) {
            haptics.press()
            onClick()
        }
}
