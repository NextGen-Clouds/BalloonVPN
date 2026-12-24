@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.balloonvpn.core.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.balloonvpn.core.designsystem.buddy.BuddyStyle
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.model.BuddyLook

/** Buddy as the user dressed him. */
val LocalBuddyStyle = staticCompositionLocalOf { BuddyStyle() }

fun BuddyLook.style() = BuddyStyle(outfit, accessory, occasion)

val LocalSharedScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalScreenScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/** Travels to the element with the same [key] on the next screen. */
@Composable
fun Modifier.travels(key: String): Modifier {
    val shared = LocalSharedScope.current
    val screen = LocalScreenScope.current
    if (shared == null || screen == null || Balloon.motion.reduced) return this
    return with(shared) { this@travels.sharedBounds(rememberSharedContentState(key), screen) }
}
