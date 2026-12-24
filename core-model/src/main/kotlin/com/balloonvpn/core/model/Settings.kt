package com.balloonvpn.core.model

import kotlinx.serialization.Serializable

enum class AppLanguage(val tag: String) { PERSIAN("fa"), ENGLISH("en") }

enum class ThemeChoice { DARK, LIGHT, SYSTEM }

/** The brand colour of buttons and lights. */
enum class AccentChoice { BLUE, VIOLET }

enum class Protocol { AUTO, VLESS, VMESS, TROJAN, SHADOWSOCKS }

enum class DnsChoice { AUTO, CLOUDFLARE, GOOGLE, QUAD9, CUSTOM }

enum class Ipv6Choice { AUTO, ON, OFF }

enum class SplitMode { OFF, INCLUDE, EXCLUDE }

/** Where traffic to sites inside the country goes in Smart Routing. */
enum class DomesticRoute { DIRECT, TUNNEL }

@Serializable
data class Settings(
    val language: AppLanguage = AppLanguage.PERSIAN,
    val theme: ThemeChoice = ThemeChoice.DARK,
    val accent: AccentChoice = AccentChoice.BLUE,
    val onboarded: Boolean = false,

    val connectOnLaunch: Boolean = false,
    val connectOnBoot: Boolean = false,
    val autoReconnect: Boolean = true,
    val switchServerOnFailure: Boolean = true,
    val showSpeed: Boolean = true,
    val animations: Boolean = true,
    val haptics: Boolean = true,

    val mode: ConnectionMode = ConnectionMode.SMART,
    val domestic: DomesticRoute = DomesticRoute.DIRECT,
    val protocol: Protocol = Protocol.AUTO,
    val dns: DnsChoice = DnsChoice.AUTO,
    val customDns: String = "",
    val ipv6: Ipv6Choice = Ipv6Choice.AUTO,
    val localProxy: Boolean = false,
    val connectionLog: Boolean = false,
    val maxRetries: Int = 4,
    val timeoutSeconds: Int = 12,

    val splitMode: SplitMode = SplitMode.OFF,
    val splitApps: Set<String> = emptySet(),

    val biometric: Boolean = false,
    val pinSet: Boolean = false,
    val crashReports: Boolean = false,

    val notifyService: Boolean = true,
    val notifyOffers: Boolean = true,
    val notifyClub: Boolean = true,
    val notifySupport: Boolean = true,
)

data class InstalledApp(val packageName: String, val label: String, val system: Boolean)

data class AppRelease(val version: String, val required: Boolean, val notes: List<LocalText>)
