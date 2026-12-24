package com.balloonvpn.core.designsystem.theme

import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

object Dimens {
    val margin = 20.dp
    val card = RoundedCornerShape(24.dp)
    val cardSmall = RoundedCornerShape(20.dp)
    val button = RoundedCornerShape(18.dp)
    val field = RoundedCornerShape(18.dp)
    val chip = RoundedCornerShape(50)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val buttonHeight = 56.dp
    val touch = 48.dp
    val navHeight = 72.dp

    /** Content does not grow past this on a tablet. */
    val maxWidth = 560.dp
}

/** Durations from the spec. [reduced] is set by the system, the app's own setting or Battery Saver. */
@Immutable
class Motion(val reduced: Boolean) {
    val ease = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    fun <T> press(): FiniteAnimationSpec<T> = if (reduced) snap() else spring(dampingRatio = 0.62f, stiffness = 900f)
    fun <T> fade(): FiniteAnimationSpec<T> = tween(if (reduced) 120 else 240, easing = ease)
    fun <T> screen(): FiniteAnimationSpec<T> = if (reduced) snap() else tween(300, easing = ease)
    fun <T> sheet(): FiniteAnimationSpec<T> = if (reduced) snap() else tween(320, easing = ease)
    fun <T> card(): FiniteAnimationSpec<T> = if (reduced) snap() else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
    fun <T> slow(ms: Int): FiniteAnimationSpec<T> = if (reduced) snap() else tween(ms, easing = ease)
}

@Immutable
class Haptics(private val view: View?, private val enabled: Boolean) {
    fun tick() = play(HapticFeedbackConstants.CLOCK_TICK)
    fun press() = play(HapticFeedbackConstants.VIRTUAL_KEY)
    fun strong() = play(HapticFeedbackConstants.LONG_PRESS)
    fun success() = play(if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    fun reject() = play(if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
    private fun play(kind: Int) {
        if (enabled) view?.performHapticFeedback(kind)
    }
}

private val LocalColors = staticCompositionLocalOf { balloonColors(true, Accent.BLUE) }
private val LocalType = staticCompositionLocalOf { BalloonType(true) }
private val LocalMotion = staticCompositionLocalOf { Motion(false) }
private val LocalHaptics = staticCompositionLocalOf { Haptics(null, false) }
private val LocalPersian = staticCompositionLocalOf { true }

object Balloon {
    val colors: BalloonColors @Composable @ReadOnlyComposable get() = LocalColors.current
    val type: BalloonType @Composable @ReadOnlyComposable get() = LocalType.current
    val motion: Motion @Composable @ReadOnlyComposable get() = LocalMotion.current
    val haptics: Haptics @Composable @ReadOnlyComposable get() = LocalHaptics.current
    val persian: Boolean @Composable @ReadOnlyComposable get() = LocalPersian.current
}

@Composable
fun BalloonTheme(
    dark: Boolean = true,
    accent: Accent = Accent.BLUE,
    persian: Boolean = true,
    animations: Boolean = true,
    haptics: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = remember(dark, accent) { balloonColors(dark, accent) }
    val type = remember(persian) { BalloonType(persian) }
    val resolver = LocalContext.current.contentResolver
    val systemMotion = remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    val motion = remember(animations, systemMotion) { Motion(reduced = !animations || !systemMotion) }
    val view = LocalView.current
    val touch = remember(view, haptics) { Haptics(view, haptics) }
    val scheme = remember(colors) {
        val base = if (dark) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = colors.primary, onPrimary = colors.onPrimary, secondary = colors.primary2, tertiary = colors.light,
            background = colors.background, onBackground = colors.text, surface = colors.card, onSurface = colors.text,
            onSurfaceVariant = colors.text2, outline = colors.border, error = colors.error,
        )
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalColors provides colors,
            LocalType provides type,
            LocalMotion provides motion,
            LocalHaptics provides touch,
            LocalPersian provides persian,
            LocalContentColor provides colors.text,
            LocalTextStyle provides type.body,
            content = content,
        )
    }
}
