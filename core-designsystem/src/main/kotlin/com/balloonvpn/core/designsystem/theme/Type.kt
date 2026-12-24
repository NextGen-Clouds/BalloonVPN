package com.balloonvpn.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.balloonvpn.core.designsystem.R

/** Vazirmatn stands in for Peyda or Yekan Bakh, which need a licence. Swap the files to change it. */
private val persian = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold),
)

private val latin = FontFamily(
    Font(R.font.jakarta_regular, FontWeight.Normal),
    Font(R.font.jakarta_medium, FontWeight.Medium),
    Font(R.font.jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.jakarta_bold, FontWeight.Bold),
    Font(R.font.jakarta_extrabold, FontWeight.ExtraBold),
)

private val mono = FontFamily(Font(R.font.mono_medium, FontWeight.Medium), Font(R.font.mono_bold, FontWeight.Bold))

@Immutable
class BalloonType(isPersian: Boolean) {
    private val family = if (isPersian) persian else latin
    private val ratio = if (isPersian) 1.6 else 1.4

    val display = style(32.sp, FontWeight.ExtraBold, 1.35)
    val title = style(24.sp, FontWeight.Bold, 1.4)
    val subtitle = style(20.sp, FontWeight.Bold, 1.45)
    val section = style(18.sp, FontWeight.Bold)
    val body = style(16.sp, FontWeight.Medium)
    val secondary = style(14.sp, FontWeight.Medium)
    val caption = style(12.sp, FontWeight.Medium)
    val button = style(16.sp, FontWeight.Bold)

    /** Times, speeds, pings, codes and addresses. Always read from left to right. */
    val tech = TextStyle(fontFamily = mono, fontWeight = FontWeight.Medium, fontSize = 14.sp, textDirection = TextDirection.Ltr, letterSpacing = (-0.02).em)

    /** The wordmark is drawn in Latin letters in both languages. */
    val wordmark = TextStyle(fontFamily = latin, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, letterSpacing = (-0.03).em, textDirection = TextDirection.Ltr)

    private fun style(size: TextUnit, weight: FontWeight, height: Double = ratio) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size,
        lineHeight = size * height,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
}
