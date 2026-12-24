package com.balloonvpn.feature.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.ConfirmSheet
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.component.sky
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.rememberNow
import kotlinx.coroutines.delay
import com.balloonvpn.core.ui.R as Ui

private const val LENGTH = 4

@Composable
fun PinSetupScreen(model: SettingsViewModel = hiltViewModel()) {
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val saved = stringResource(R.string.pin_saved)
    var first by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableIntStateOf(0) }
    Listen(model) { if (it == SettingsEvent.PinSaved) { overlay.show(saved, ToastKind.GOOD); nav.back() } }
    LaunchedEffect(pin) {
        if (pin.length < LENGTH) return@LaunchedEffect
        delay(140)
        val before = first
        if (before == null) first = pin else if (before == pin) return@LaunchedEffect model.setPin(pin) else { first = null; wrong++ }
        pin = ""
    }
    Page(stringResource(R.string.pin), nav::back, stringResource(Ui.string.back)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Buddy(BuddyMood.CURIOUS, Modifier.size(140.dp), LocalBuddyStyle.current)
            Text(stringResource(if (first == null) R.string.pin_new else R.string.pin_again), style = Balloon.type.subtitle)
            Text(stringResource(if (wrong > 0 && first == null) R.string.pin_mismatch else R.string.pin_text), Modifier.padding(top = 4.dp).widthIn(max = 320.dp), style = Balloon.type.secondary, color = if (wrong > 0 && first == null) Balloon.colors.error else Balloon.colors.text2, textAlign = TextAlign.Center)
            Pad(pin, wrong, null) { pin = it }
        }
    }
}

/** Covers everything until the right PIN or fingerprint. */
@Composable
fun LockScreen(onForgotten: () -> Unit, model: LockViewModel = hiltViewModel()) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val wrong by model.wrong.collectAsStateWithLifecycle()
    val retryAt by model.retryAt.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val title = stringResource(R.string.lock_title)
    val cancel = stringResource(Ui.string.cancel)
    var pin by remember { mutableStateOf("") }
    var leaving by rememberSaveable { mutableStateOf(false) }
    val left = ((retryAt - rememberNow(1_000) + 999) / 1_000).toInt().coerceAtLeast(0)
    val scan = { context.askBiometrics(title, cancel) { model.unlockWithBiometric() } }
    val canScan = settings.biometric && remember { context.canUseBiometrics() }
    LaunchedEffect(canScan) { if (canScan) scan() }
    LaunchedEffect(pin) { if (pin.length == LENGTH) { delay(140); model.unlock(pin); pin = "" } }
    Listen(model) { leaving = false; onForgotten() }
    BackHandler { context.findActivity()?.moveTaskToBack(true) }
    Column(
        Modifier.fillMaxSize().background(Balloon.colors.background).sky(strength = 1.4f).pointerInput(Unit) { detectTapGestures { } }.systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.margin),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Buddy(if (wrong > 0) BuddyMood.WORRIED else BuddyMood.SLEEPY, Modifier.size(160.dp), LocalBuddyStyle.current)
        Text(title, Modifier.semantics { heading() }, style = Balloon.type.title)
        Text(
            if (left > 0) stringResource(R.string.lock_wait, fmt.n(left)) else stringResource(if (wrong > 0) R.string.lock_wrong else R.string.lock_text), Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
            style = Balloon.type.secondary, color = if (left > 0 || wrong > 0) Balloon.colors.error else Balloon.colors.text2,
        )
        Pad(pin, wrong, if (canScan) scan else null) { if (left == 0) pin = it }
        BalloonButton(stringResource(R.string.lock_forgot), { leaving = true }, kind = ButtonKind.QUIET, compact = true)
    }
    ConfirmSheet(leaving, stringResource(R.string.lock_forgot_title), stringResource(R.string.lock_forgot_text), stringResource(R.string.lock_forgot_go), cancel, model::forget, { leaving = false }, danger = true, busy = busy == "forget")
}

/** Dots and digits. The digits keep the order of a phone in both directions of writing. */
@Composable
private fun Pad(pin: String, wrong: Int, onScan: (() -> Unit)?, onChange: (String) -> Unit) {
    val f = fmt
    val c = Balloon.colors
    val haptics = Balloon.haptics
    val shake = remember { Animatable(0f) }
    LaunchedEffect(wrong) { if (wrong > 0) { haptics.reject(); shake.animateTo(0f, spring(.25f, 700f), 1_400f) } }
    val label = stringResource(R.string.pin_label)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.padding(vertical = 22.dp).graphicsLayer { translationX = shake.value }.semantics { contentDescription = label; stateDescription = f.n(pin.length) }, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(LENGTH) { i ->
                val on by animateFloatAsState(if (i < pin.length) 1f else 0f, Balloon.motion.press(), label = "dot")
                Box(Modifier.size(16.dp).border(1.5.dp, c.primary2, CircleShape).graphicsLayer { scaleX = on; scaleY = on }.clip(CircleShape).background(c.primary2))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("123", "456", "789", "x0<").forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEach { key ->
                        when (key) {
                            '<' -> PadKey({ onChange(pin.dropLast(1)) }, stringResource(R.string.pin_delete), false) { Icon(BalloonIcons.Back, null, Modifier.size(24.dp)) }
                            'x' -> if (onScan != null) PadKey(onScan, stringResource(R.string.lock_biometric), false) { Icon(BalloonIcons.Fingerprint, null, Modifier.size(30.dp), tint = c.primary2) } else Spacer(Modifier.size(72.dp))
                            else -> PadKey({ if (pin.length < LENGTH) onChange(pin + key) }, null, true) { Text(f.digits(key.toString()), style = Balloon.type.title) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PadKey(onClick: () -> Unit, label: String?, filled: Boolean, content: @Composable () -> Unit) = Box(
    Modifier.semantics(mergeDescendants = true) { if (label != null) contentDescription = label }.tap(shrink = .9f, onClick = onClick).size(72.dp).clip(CircleShape)
        .background(if (filled) Balloon.colors.elevated else Color.Transparent).border(1.dp, if (filled) Balloon.colors.border else Color.Transparent, CircleShape),
    contentAlignment = Alignment.Center,
) { content() }

private tailrec fun Context.findActivity(): Activity? = this as? Activity ?: (this as? ContextWrapper)?.baseContext?.findActivity()

internal fun Context.canUseBiometrics(): Boolean = when {
    Build.VERSION.SDK_INT >= 30 -> getSystemService(BiometricManager::class.java).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    Build.VERSION.SDK_INT >= 29 -> @Suppress("DEPRECATION") (getSystemService(BiometricManager::class.java).canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS)
    Build.VERSION.SDK_INT >= 28 -> packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
    else -> false
}

internal fun Context.askBiometrics(title: String, cancel: String, onUnlocked: () -> Unit) {
    if (Build.VERSION.SDK_INT < 28) return
    val activity = findActivity() ?: return
    BiometricPrompt.Builder(activity).setTitle(title).setNegativeButton(cancel, activity.mainExecutor) { _, _ -> }.build().authenticate(
        CancellationSignal(), activity.mainExecutor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = onUnlocked()
        },
    )
}
