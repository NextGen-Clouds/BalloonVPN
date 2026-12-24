package com.balloonvpn.app

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.VpnState
import kotlinx.coroutines.flow.map
import com.balloonvpn.feature.widgets.ConnectionNotice
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** Keeps the simulated connection and its notification alive after the user leaves the app. */
@AndroidEntryPoint
class DemoConnectionService : Service() {
    @Inject lateinit var notice: ConnectionNotice
    private val scope = MainScope()
    private var watching = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android expects a notification at once, even when the connection ended meanwhile
        ServiceCompat.startForeground(this, ConnectionNotice.ID, notice.build() ?: notice.blank(), if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
        if (!watching) {
            watching = true
            scope.launch {
                notice.current.collect {
                    if (it != null) getSystemService(NotificationManager::class.java).notify(ConnectionNotice.ID, it)
                    else {
                        ServiceCompat.stopForeground(this@DemoConnectionService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() = scope.cancel()
}

@Singleton
class DemoConnectionStart @Inject constructor(@ApplicationContext private val context: Context, private val engine: VpnEngine) : AppStart {
    override fun start() {
        MainScope().launch {
            engine.state.map { it is VpnState.Connected }.distinctUntilChanged().filter { it }.collect {
                // Android may refuse when the app is in the background; the demo then goes on without a notification
                runCatching { context.startForegroundService(Intent(context, DemoConnectionService::class.java)) }
            }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface DemoStartModule {
    @Binds
    @IntoSet
    fun connection(it: DemoConnectionStart): AppStart
}
