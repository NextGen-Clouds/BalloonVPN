package com.balloonvpn.core.ui

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.domain.DemoControls
import com.balloonvpn.core.domain.NoDemo
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.busyOrOn

val LocalDemo = staticCompositionLocalOf<DemoControls> { NoDemo }

/** Starts and stops the connection, after asking for Android's permission when it is missing. */
@Stable
class Connector internal constructor(private val engine: VpnEngine?, private val ask: () -> Unit) {
    fun connect() {
        val e = engine ?: return
        if (e.permitted.value) e.connect() else ask()
    }

    fun disconnect() {
        engine?.disconnect()
    }

    fun toggle() {
        if (engine?.state?.value?.busyOrOn == true) disconnect() else connect()
    }
}

val LocalConnector = staticCompositionLocalOf { Connector(null) {} }

/**
 * Asks for the VPN permission. In the demo the question is a labelled imitation, because the
 * system would otherwise say that a VPN is on when there is none.
 */
@Composable
fun ConnectGate(engine: VpnEngine, demo: DemoControls, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var asking by remember { mutableStateOf(false) }
    val system = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { engine.onPermissionResult(it.resultCode == Activity.RESULT_OK) }
    val connector = remember(engine) {
        Connector(engine) {
            if (demo.enabled) asking = true
            else VpnService.prepare(context)?.let(system::launch) ?: engine.onPermissionResult(true)
        }
    }
    CompositionLocalProvider(LocalConnector provides connector, LocalDemo provides demo) {
        content()
        val answer = { granted: Boolean -> asking = false; engine.onPermissionResult(granted) }
        BalloonSheet(asking, { answer(false) }, stringResource(R.string.perm_title)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBubble(BalloonIcons.Key, size = 48.dp)
                Text(stringResource(R.string.perm_text), style = Balloon.type.secondary, color = Balloon.colors.text2)
            }
            Note(stringResource(R.string.perm_demo))
            BalloonButton(stringResource(R.string.perm_allow), { answer(true) }, Modifier.fillMaxWidth())
            BalloonButton(stringResource(R.string.perm_deny), { answer(false) }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
        }
    }
    val permitted by engine.permitted.collectAsStateWithLifecycle()
    if (permitted) asking = false
}
