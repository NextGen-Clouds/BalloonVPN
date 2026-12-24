package com.balloonvpn.feature.widgets

import com.balloonvpn.core.ui.Format
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.domain.TunnelTraffic
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.busyOrOn
import com.balloonvpn.core.domain.server
import com.balloonvpn.core.model.AppLanguage
import com.balloonvpn.core.model.Notice
import com.balloonvpn.core.model.NoticeKind
import com.balloonvpn.core.ui.words
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import com.balloonvpn.core.designsystem.R as Art

internal enum class Channel(val id: String, @param:StringRes val words: Int, val importance: Int) {
    CONNECTION("connection", R.string.channel_connection, NotificationManager.IMPORTANCE_LOW),
    SERVICE("service", R.string.channel_service, NotificationManager.IMPORTANCE_HIGH),
    SUPPORT("support", R.string.channel_support, NotificationManager.IMPORTANCE_DEFAULT),
    CLUB("club", R.string.channel_club, NotificationManager.IMPORTANCE_DEFAULT),
    OFFERS("offers", R.string.channel_offers, NotificationManager.IMPORTANCE_LOW),
}

internal val NoticeKind.channel: Channel
    get() = when (this) {
        NoticeKind.TRAFFIC, NoticeKind.EXPIRY, NoticeKind.PAYMENT, NoticeKind.UPDATE, NoticeKind.OUTAGE, NoticeKind.CONNECTION -> Channel.SERVICE
        NoticeKind.SUPPORT -> Channel.SUPPORT
        NoticeKind.REWARD, NoticeKind.DAILY -> Channel.CLUB
        NoticeKind.OFFER -> Channel.OFFERS
    }

/** [words] is a context in the user's language. */
internal fun createChannels(words: Context) = words.getSystemService(NotificationManager::class.java).createNotificationChannels(
    Channel.entries.map { c -> NotificationChannel(c.id, words.getString(c.words), c.importance).apply { setShowBadge(c != Channel.CONNECTION) } },
)

private const val BRAND = 0xFF2979FF.toInt()

private fun open(context: Context, what: String?, code: Int) = PendingIntent.getActivity(context, code, Outside.appIntent(context, what), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

internal fun post(words: Context, notice: Notice, language: AppLanguage) {
    if (Build.VERSION.SDK_INT >= 33 && words.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    val persian = language == AppLanguage.PERSIAN
    val body = if (persian) notice.body.fa else notice.body.en
    NotificationManagerCompat.from(words).notify(
        notice.id, 2,
        NotificationCompat.Builder(words, notice.kind.channel.id).setSmallIcon(Art.drawable.ic_balloon_mark).setColor(BRAND).setContentTitle(if (persian) notice.title.fa else notice.title.en).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setContentIntent(open(words, null, 2)).setAutoCancel(true).build(),
    )
}

/**
 * The notification of a running connection. Whatever keeps the connection alive in the foreground
 * shows it: the demo's service today, the real VpnService later.
 */
@Singleton
class ConnectionNotice @Inject constructor(private val outside: Outside, private val engine: VpnEngine) {
    /** The notification to show now, or null when there is nothing to keep alive. */
    val current: Flow<Notification?> = combine(outside.state, engine.traffic) { s, traffic -> build(s, traffic) }

    fun build(s: OutsideState = outside.state.value, traffic: TunnelTraffic = engine.traffic.value): Notification? {
        val v = s.vpn
        if (!v.busyOrOn && v !is VpnState.Disconnecting) return null
        val words = outside.words()
        createChannels(words)
        val f = Format(words.resources, s.language == AppLanguage.PERSIAN)
        val place = v.server?.let { f.text(it.country.name) + " – " + f.text(it.city) }
        val speed = if (v is VpnState.Connected && s.showSpeed) listOfNotNull(f.speed(traffic.downBps)?.let { "↓ ${it.first} ${it.second}" }, f.speed(traffic.upBps)?.let { "↑ ${it.first} ${it.second}" }).joinToString("   ") else ""
        fun button(action: String, code: Int) = PendingIntent.getBroadcast(words, code, Intent(words, OutsideActions::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(words, Channel.CONNECTION.id).setSmallIcon(Art.drawable.ic_balloon_mark).setColor(BRAND).setContentTitle("Balloon VPN")
            .setContentText(if (v is VpnState.Connected) place else listOfNotNull(words.getString(s.words), place).joinToString(" · "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(listOfNotNull(if (v is VpnState.Connected) place else words.getString(s.words), speed.ifEmpty { null }?.let { "\u2066$it\u2069" }).joinToString("\n")))
            .setSubText(if (outside.isDemo) words.getString(R.string.out_demo) else null)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setCategory(NotificationCompat.CATEGORY_SERVICE).setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setShowWhen(v is VpnState.Connected).setUsesChronometer(v is VpnState.Connected).apply { if (v is VpnState.Connected) setWhen(v.since) }
            .setContentIntent(open(words, null, 3))
            .addAction(0, words.getString(R.string.out_disconnect), button(OutsideActions.DISCONNECT, 4))
            .addAction(0, words.getString(R.string.out_server), open(words, Outside.SERVERS, 5))
            .addAction(0, words.getString(R.string.out_reconnect), button(OutsideActions.RECONNECT, 6))
            .build()
    }

    fun blank(): Notification = outside.words().let { words -> createChannels(words); NotificationCompat.Builder(words, Channel.CONNECTION.id).setSmallIcon(Art.drawable.ic_balloon_mark).setContentTitle("Balloon VPN").setSilent(true).build() }

    companion object {
        const val ID = 1
    }
}
