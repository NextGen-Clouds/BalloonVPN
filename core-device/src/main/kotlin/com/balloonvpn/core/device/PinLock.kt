package com.balloonvpn.core.device

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import com.balloonvpn.core.domain.AppLock
import com.balloonvpn.core.domain.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/** Ties a value to this phone, so a copied file cannot be searched for the PIN elsewhere. */
fun interface DeviceSeal {
    fun seal(value: ByteArray): ByteArray
}

class KeystoreSeal @Inject constructor() : DeviceSeal {
    private val key: SecretKey by lazy {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, STORE).run {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN).build())
            generateKey()
        }
    }

    override fun seal(value: ByteArray): ByteArray = Mac.getInstance("HmacSHA256").run {
        init(key)
        doFinal(value)
    }

    private companion object {
        const val STORE = "AndroidKeyStore"
        const val ALIAS = "balloon.pin"
    }
}

@Singleton
class PinLock @Inject constructor(
    @ApplicationContext context: Context,
    private val settings: SettingsRepository,
    private val seal: DeviceSeal,
) : AppLock {
    private val prefs = context.getSharedPreferences("app_lock", Context.MODE_PRIVATE)
    private val _locked = MutableStateFlow(prefs.contains(HASH))
    override val locked: StateFlow<Boolean> = _locked
    private val _retryAt = MutableStateFlow(prefs.getLong(RETRY_AT, 0))
    override val retryAt: StateFlow<Long> = _retryAt

    override suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val hash = hash(pin, salt)
        prefs.edit {
            putString(SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            putString(HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
        }
        settings.update { it.copy(pinSet = true) }
    }

    override suspend fun clearPin() {
        prefs.edit { clear() }
        _locked.value = false
        _retryAt.value = 0
        settings.update { it.copy(pinSet = false, biometric = false) }
    }

    override suspend fun unlock(pin: String): Boolean {
        val salt = prefs.getString(SALT, null) ?: return true.also { _locked.value = false }
        if (System.currentTimeMillis() < _retryAt.value) return false
        val saved = Base64.decode(prefs.getString(HASH, null), Base64.NO_WRAP)
        val right = MessageDigest.isEqual(saved, hash(pin, Base64.decode(salt, Base64.NO_WRAP)))
        val misses = if (right) 0 else prefs.getInt(MISSES, 0) + 1
        // five tries, then a wait that doubles from half a minute up to an hour
        val wait = if (misses < 5) 0L else (30_000L shl (misses - 5).coerceAtMost(7)).coerceAtMost(3_600_000L)
        _retryAt.value = if (wait == 0L) 0L else System.currentTimeMillis() + wait
        prefs.edit { putInt(MISSES, misses).putLong(RETRY_AT, _retryAt.value) }
        if (right) _locked.value = false
        return right
    }

    override fun unlockWithBiometric() {
        _locked.value = false
    }

    override fun lock() {
        if (prefs.contains(HASH)) _locked.value = true
    }

    private suspend fun hash(pin: String, salt: ByteArray) = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        seal.seal(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded)
    }

    private companion object {
        const val SALT = "salt"
        const val HASH = "hash"
        const val MISSES = "misses"
        const val RETRY_AT = "retry_at"
    }
}
