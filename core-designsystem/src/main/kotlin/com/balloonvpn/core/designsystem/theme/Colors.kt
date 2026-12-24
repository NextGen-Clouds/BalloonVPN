package com.balloonvpn.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** The brand colour used for the main action. The spec's electric blue is the default. */
enum class Accent { BLUE, VIOLET }

@Immutable
data class BalloonColors(
    val dark: Boolean,
    val background: Color,
    val background2: Color,
    val card: Color,
    val elevated: Color,
    val primary: Color,
    val primary2: Color,
    val light: Color,
    val onPrimary: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val success: Color,
    val error: Color,
    val gold: Color,
    val border: Color,
    /** The faint light on the upper edge of glass. */
    val sheen: Color,
    val scrim: Color,
    /** Start and end of the subscription and wallet cards. They stay dark in both themes. */
    val cardStart: Color,
    val cardEnd: Color,
)

private val darkBlue = BalloonColors(
    dark = true,
    background = Color(0xFF080A0F),
    background2 = Color(0xFF0D111B),
    card = Color(0xFF101522),
    elevated = Color(0xFF151B2A),
    primary = Color(0xFF2979FF),
    primary2 = Color(0xFF448AFF),
    light = Color(0xFF65C7FF),
    onPrimary = Color.White,
    text = Color.White,
    text2 = Color(0xFF8B95A7),
    text3 = Color(0xFF596273),
    success = Color(0xFF36E6A0),
    error = Color(0xFFFF5570),
    gold = Color(0xFFFFD66B),
    border = Color(0x14FFFFFF),
    sheen = Color(0x24FFFFFF),
    scrim = Color(0xB3040509),
    cardStart = Color(0xFF14224A),
    cardEnd = Color(0xFF1C4FC4),
)

private val lightBlue = BalloonColors(
    dark = false,
    background = Color(0xFFF3F6FD),
    background2 = Color(0xFFE8EEFA),
    card = Color(0xFFFFFFFF),
    elevated = Color(0xFFFFFFFF),
    primary = Color(0xFF1D66EA),
    primary2 = Color(0xFF2F78F5),
    light = Color(0xFF0E74C4),
    onPrimary = Color.White,
    text = Color(0xFF0B1020),
    text2 = Color(0xFF556078),
    text3 = Color(0xFF8D96A8),
    success = Color(0xFF07825A),
    error = Color(0xFFD42A49),
    gold = Color(0xFF946600),
    border = Color(0x170B1020),
    sheen = Color(0xFFFFFFFF),
    scrim = Color(0x800B1020),
    cardStart = Color(0xFF16265A),
    cardEnd = Color(0xFF2560DC),
)

fun balloonColors(dark: Boolean, accent: Accent): BalloonColors {
    val base = if (dark) darkBlue else lightBlue
    if (accent == Accent.BLUE) return base
    return base.copy(
        background = if (dark) Color(0xFF0A0812) else Color(0xFFF6F4FE),
        background2 = if (dark) Color(0xFF110D1E) else Color(0xFFEDE8FC),
        card = if (dark) Color(0xFF151026) else base.card,
        elevated = if (dark) Color(0xFF1C1531) else base.elevated,
        primary = if (dark) Color(0xFF7C4DFF) else Color(0xFF6334E3),
        primary2 = if (dark) Color(0xFF9468FF) else Color(0xFF7647F2),
        light = if (dark) Color(0xFFB79CFF) else Color(0xFF6B3FD6),
        cardStart = Color(0xFF21134F),
        cardEnd = Color(0xFF5B2FD6),
    )
}
