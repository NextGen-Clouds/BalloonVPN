package com.balloonvpn.app

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.SystemClock
import com.balloonvpn.core.domain.AppLock
import com.balloonvpn.feature.widgets.Outside
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow

/** Work of a build flavour that begins with the process, such as keeping a connection alive. */
fun interface AppStart {
    fun start()
}

@Module
@InstallIn(SingletonComponent::class)
interface AppStartModule {
    @Multibinds
    fun starts(): Set<AppStart>
}

@HiltAndroidApp
class BalloonApp : Application() {
    @Inject lateinit var outside: Outside
    @Inject lateinit var lock: AppLock
    @Inject lateinit var starts: Set<@JvmSuppressWildcards AppStart>
    private val visible = MutableStateFlow(false)
    private var leftAt = 0L

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                // a short visit elsewhere, such as choosing a picture, does not ask for the PIN again
                if (leftAt > 0 && SystemClock.elapsedRealtime() - leftAt > LOCK_AFTER) lock.lock()
                leftAt = 0
                visible.value = true
            }

            override fun onActivityStopped(activity: Activity) {
                if (activity.isChangingConfigurations) return
                leftAt = SystemClock.elapsedRealtime()
                visible.value = false
            }

            override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        outside.start(visible)
        starts.forEach(AppStart::start)
    }

    private companion object {
        const val LOCK_AFTER = 30_000L
    }
}
