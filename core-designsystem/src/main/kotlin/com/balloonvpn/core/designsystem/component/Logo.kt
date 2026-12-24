package com.balloonvpn.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.balloonvpn.core.designsystem.theme.Balloon

/** The brand mark: a shield tied off like a balloon, with the signal inside. */
val BalloonMark: ImageVector by lazy {
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        fun stroke(d: String, width: Float = 1.45f) =
            addPath(addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = width, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        stroke("M12 1.8c2.4 1.9 5 3.1 8 3.5v4.9c0 4.6-3 7.9-8 10.3-5-2.4-8-5.7-8-10.3V5.3c3-.4 5.6-1.6 8-3.5z")
        stroke("M12 20.5l-1.3 1.7h2.6z")
        stroke("M7.2 9.9a6.8 6.8 0 0 1 9.6 0", 1.7f)
        stroke("M9.3 12.5a3.85 3.85 0 0 1 5.4 0", 1.7f)
        addPath(addPathNodes("M10.9 15.2a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0-2.2 0"), fill = SolidColor(Color.Black))
    }.build()
}

/** "BalloonVPN" as the brand writes it, from left to right in both languages. */
@Composable
fun Wordmark(modifier: Modifier = Modifier, size: TextUnit = 28.sp, mark: Boolean = false, color: Color = Balloon.colors.text, accent: Color = Balloon.colors.primary2) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier.clearAndSetSemantics { contentDescription = "BalloonVPN" },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (mark) Icon(BalloonMark, null, Modifier.size((size.value * 1.15f).dp), tint = accent)
            Text(
                buildAnnotatedString {
                    append("Balloon")
                    withStyle(SpanStyle(color = accent)) { append("VPN") }
                },
                style = Balloon.type.wordmark.copy(fontSize = size, fontStyle = FontStyle.Italic),
                color = color,
                maxLines = 1,
            )
        }
    }
}
