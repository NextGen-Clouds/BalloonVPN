package com.balloonvpn.core.device

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.balloonvpn.core.domain.AppLock
import com.balloonvpn.core.domain.PhoneApps
import com.balloonvpn.core.model.InstalledApp
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** The phone's own network, whatever the VPN is doing. */
@Singleton
class PhoneNetwork @Inject constructor(@ApplicationContext context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val networks = mutableSetOf<Network>()
    private val _online = MutableStateFlow(
        manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ?: false,
    )
    val online: StateFlow<Boolean> = _online

    init {
        manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = change { networks += network }
            override fun onLost(network: Network) = change { networks -= network }
        })
    }

    private fun change(block: () -> Unit) = synchronized(networks) {
        block()
        _online.value = networks.isNotEmpty()
    }
}

class LaunchableApps @Inject constructor(@ApplicationContext private val context: Context) : PhoneApps {
    override suspend fun installed(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val packages = context.packageManager
        packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .map { InstalledApp(it.packageName, it.loadLabel(packages).toString(), it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0) }
            .sortedBy { it.label.lowercase() }
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface DeviceModule {
    @Binds
    fun lock(it: PinLock): AppLock

    @Binds
    fun seal(it: KeystoreSeal): DeviceSeal

    @Binds
    fun apps(it: LaunchableApps): PhoneApps
}
