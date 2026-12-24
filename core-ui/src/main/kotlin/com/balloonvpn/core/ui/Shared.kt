@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.balloonvpn.core.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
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

/** Copies something that opens a service, and asks Android not to show it in the clipboard preview. */
fun Context.copySecret(text: String) {
    val clip = ClipData.newPlainText("BalloonVPN", text)
    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

fun Context.copyText(text: String) = getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("BalloonVPN", text))

fun Context.shareText(text: String) = startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))

/** Opens a page of Android's settings, or the main page on phones that lack it. */
fun Context.openSystem(action: String) {
    try {
        startActivity(Intent(action))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
    }
}
