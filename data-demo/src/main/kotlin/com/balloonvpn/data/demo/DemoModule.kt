package com.balloonvpn.data.demo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import com.balloonvpn.core.device.PhoneNetwork
import com.balloonvpn.core.domain.AccountRepository
import com.balloonvpn.core.domain.AppLock
import com.balloonvpn.core.domain.Clock
import com.balloonvpn.core.domain.ClubRepository
import com.balloonvpn.core.domain.ConnectionDoctor
import com.balloonvpn.core.domain.Connectivity
import com.balloonvpn.core.domain.DemoControls
import com.balloonvpn.core.domain.NoticeRepository
import com.balloonvpn.core.domain.ReleaseRepository
import com.balloonvpn.core.domain.ServerRepository
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.SettingsRepository
import com.balloonvpn.core.domain.StoreRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.SupportRepository
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.WalletRepository
import com.balloonvpn.core.domain.WardrobeRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Singleton

private object SavedState : Serializer<DemoState?> {
    override val defaultValue: DemoState? = null

    override suspend fun readFrom(input: InputStream): DemoState? = try {
        demoJson.decodeFromString(DemoState.serializer(), input.readBytes().decodeToString())
    } catch (e: SerializationException) {
        throw androidx.datastore.core.CorruptionException("The saved demo cannot be read", e)
    }

    override suspend fun writeTo(t: DemoState?, output: OutputStream) {
        if (t != null) output.write(demoJson.encodeToString(DemoState.serializer(), t).encodeToByteArray())
    }
}

/**
 * Everything that is only true in the demo is bound here. For production, write a module that
 * binds the same interfaces to the Balloon API and to an engine around Xray-core, and leave
 * this module out of the build. No screen changes.
 */
@Module
@InstallIn(SingletonComponent::class)
object DemoModule {
    @Provides
    @Singleton
    fun clock(): Clock = Clock(System::currentTimeMillis)

    @Provides
    @Singleton
    fun store(@ApplicationContext context: Context, clock: Clock, network: PhoneNetwork): DemoStore {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val file: DataStore<DemoState?> = DataStoreFactory.create(
            SavedState, ReplaceFileCorruptionHandler { null }, scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        ) { context.dataStoreFile("demo.json") }
        val storage = object : DemoStorage {
            override suspend fun load() = file.data.first()
            override suspend fun save(state: DemoState) {
                file.updateData { state }
            }
        }
        val content = DemoContent { name -> context.assets.open("demo/$name.json").use { it.readBytes().decodeToString() } }
        return DemoStore(storage, content, clock, scope, network.online)
    }

    @Provides
    @Singleton
    internal fun demoServers(store: DemoStore) = DemoServers(store)

    @Provides
    @Singleton
    internal fun demoEngine(store: DemoStore, servers: DemoServers) = DemoVpnEngine(store, servers.list)

    @Provides
    @Singleton
    internal fun demoShop(store: DemoStore) = DemoShop(store)

    @Provides
    fun servers(it: DemoServers): ServerRepository = it

    @Provides
    fun engine(it: DemoVpnEngine): VpnEngine = it

    @Provides
    fun shop(it: DemoShop): StoreRepository = it

    @Provides
    @Singleton
    fun settings(store: DemoStore): SettingsRepository = DemoSettings(store)

    @Provides
    @Singleton
    fun sessions(store: DemoStore): SessionRepository = DemoSessions(store)

    @Provides
    @Singleton
    fun account(store: DemoStore): AccountRepository = DemoAccount(store)

    @Provides
    @Singleton
    fun subscriptions(store: DemoStore, servers: DemoServers): SubscriptionRepository = DemoSubscriptions(store, servers.list)

    @Provides
    @Singleton
    fun wallet(store: DemoStore): WalletRepository = DemoWallet(store)

    @Provides
    @Singleton
    fun club(store: DemoStore): ClubRepository = DemoClub(store)

    @Provides
    @Singleton
    fun wardrobe(store: DemoStore): WardrobeRepository = DemoWardrobe(store)

    @Provides
    @Singleton
    fun notices(store: DemoStore): NoticeRepository = DemoNotices(store)

    @Provides
    @Singleton
    fun support(store: DemoStore): SupportRepository = DemoSupport(store)

    @Provides
    @Singleton
    fun connectivity(store: DemoStore): Connectivity = DemoConnectivity(store)

    @Provides
    @Singleton
    fun releases(@ApplicationContext context: Context, store: DemoStore): ReleaseRepository = DemoReleases(store, context.version)

    @Provides
    @Singleton
    fun doctor(@ApplicationContext context: Context, store: DemoStore, servers: DemoServers, engine: DemoVpnEngine): ConnectionDoctor = DemoDoctor(store, servers, engine, context.version)

    @Provides
    @Singleton
    fun controls(store: DemoStore, shop: DemoShop, engine: DemoVpnEngine, lock: AppLock): DemoControls = DemoSwitches(store, shop, engine, lock)
}

/** The version of the installed app, without the "-demo" at its end. */
private val Context.version: String get() = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty().substringBefore('-')
