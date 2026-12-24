package com.balloonvpn.feature.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.balloonvpn.core.designsystem.buddy.buddyPicture
import com.balloonvpn.core.domain.TunnelTraffic
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.busyOrOn
import com.balloonvpn.core.domain.server
import com.balloonvpn.core.model.AppLanguage
import com.balloonvpn.core.ui.Format
import com.balloonvpn.core.ui.style
import com.balloonvpn.core.designsystem.R as Art

private enum class Size { SMALL, MEDIUM, LARGE }

class SmallWidget : BalloonWidget(Size.SMALL)
class MediumWidget : BalloonWidget(Size.MEDIUM)
class LargeWidget : BalloonWidget(Size.LARGE)

class SmallWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = SmallWidget() }
class MediumWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = MediumWidget() }
class LargeWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = LargeWidget() }

internal suspend fun updateWidgets(context: Context) {
    SmallWidget().updateAll(context)
    MediumWidget().updateAll(context)
    LargeWidget().updateAll(context)
}

internal suspend fun updateSpeed(context: Context) = LargeWidget().updateAll(context)

class ToggleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        if (!Outside.of(context).toggle()) context.startActivity(Outside.appIntent(context, Outside.CONNECT))
    }
}

private val white = ColorProvider(Color.White)
private val soft = ColorProvider(Color(0xFFB9C7EA))
private val bright = ColorProvider(Color(0xFF8FB7FF))

abstract class BalloonWidget internal constructor(private val size: Enum<*>) : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val outside = Outside.of(context)
        provideContent {
            val s by outside.state.collectAsState()
            val traffic by outside.engine.traffic.collectAsState()
            val words = remember(s.language) { outside.words() }
            val on = s.vpn.busyOrOn
            Box(GlanceModifier.fillMaxSize().background(ImageProvider(if (on) R.drawable.widget_back_on else R.drawable.widget_back)).clickable(actionStartActivity(Outside.appIntent(context)))) {
                when (size) {
                    Size.SMALL -> Small(words, s, on)
                    Size.MEDIUM -> Medium(words, s, on, outside.isDemo)
                    else -> Large(words, s, on, traffic, outside.isDemo)
                }
            }
        }
    }
}

@Composable
private fun Small(words: Context, s: OutsideState, on: Boolean) = Column(
    GlanceModifier.fillMaxSize().padding(6.dp).clickable(actionRunCallback<ToggleAction>()), Alignment.Vertical.CenterVertically, Alignment.Horizontal.CenterHorizontally,
) {
    Image(ImageProvider(Art.drawable.ic_balloon_mark), words.getString(if (on) R.string.out_disconnect else R.string.out_connect), GlanceModifier.size(28.dp), colorFilter = ColorFilter.tint(if (on) white else bright))
    Text(words.getString(s.words), GlanceModifier.padding(top = 3.dp), TextStyle(if (on) white else soft, 10.sp, FontWeight.Medium, textAlign = TextAlign.Center), maxLines = 1)
}

@Composable
private fun Medium(words: Context, s: OutsideState, on: Boolean, demo: Boolean) = Column(GlanceModifier.fillMaxSize().padding(10.dp), Alignment.Vertical.CenterVertically, Alignment.Horizontal.CenterHorizontally) {
    Character(words, s, GlanceModifier.defaultWeight().fillMaxWidth())
    Text(words.getString(s.words), style = TextStyle(white, 14.sp, FontWeight.Bold), maxLines = 1)
    Text(listOfNotNull(place(words, s), if (demo) words.getString(R.string.out_demo) else null).joinToString(" · "), style = TextStyle(soft, 11.sp), maxLines = 1)
    Toggle(words, on, GlanceModifier.fillMaxWidth().padding(top = 6.dp))
}

@Composable
private fun Large(words: Context, s: OutsideState, on: Boolean, traffic: TunnelTraffic, demo: Boolean) = Row(GlanceModifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp), Alignment.Horizontal.Start, Alignment.Vertical.CenterVertically) {
    val f = Format(words.resources, s.language == AppLanguage.PERSIAN)
    Character(words, s, GlanceModifier.width(96.dp).fillMaxHeight())
    Column(GlanceModifier.defaultWeight().padding(start = 12.dp), Alignment.Vertical.CenterVertically) {
        Text(words.getString(s.words) + if (demo) " · " + words.getString(R.string.out_demo) else "", style = TextStyle(white, 16.sp, FontWeight.Bold), maxLines = 1)
        Text(place(words, s), style = TextStyle(soft, 12.sp), maxLines = 1)
        val sub = s.subscription
        val down = f.speed(traffic.downBps)
        val up = f.speed(traffic.upBps)
        if (s.vpn is VpnState.Connected && s.showSpeed && down != null && up != null) Text("\u2066↓ ${down.first} ${down.second}  ↑ ${up.first} ${up.second}\u2069", style = TextStyle(bright, 12.sp, FontWeight.Medium), maxLines = 1)
        if (sub != null) {
            val left = words.getString(R.string.out_left, f.size(sub.remaining))
            Text((left + " · " + words.getString(R.string.out_until, f.date(sub.expiresAt, year = false))).inOrder(s), style = TextStyle(soft, 11.sp), maxLines = 1)
        }
        Toggle(words, on, GlanceModifier.fillMaxWidth().padding(top = 8.dp))
    }
}

/** The launcher lays a widget out in the phone's language. A Persian line that starts with a number keeps its order. */
private fun String.inOrder(s: OutsideState) = if (s.language == AppLanguage.PERSIAN) "\u2067$this\u2069" else this

private fun place(words: Context, s: OutsideState): String {
    val f = Format(words.resources, s.language == AppLanguage.PERSIAN)
    return s.vpn.server?.let { f.text(it.country.name) + " – " + f.text(it.city) } ?: words.getString(R.string.out_auto)
}

@Composable
private fun Character(words: Context, s: OutsideState, modifier: GlanceModifier) {
    val resources = LocalContext.current.resources
    val picture = remember(s.mood, s.look) { buddyPicture(resources, s.mood, s.look.style(), 320) }
    Image(ImageProvider(picture), words.getString(s.words), modifier, ContentScale.Fit)
}

@Composable
private fun Toggle(words: Context, on: Boolean, modifier: GlanceModifier) = Box(modifier) {
    Box(GlanceModifier.fillMaxWidth().height(36.dp).background(ImageProvider(if (on) R.drawable.widget_button_off else R.drawable.widget_button_on)).clickable(actionRunCallback<ToggleAction>()), Alignment.Center) {
        Text(words.getString(if (on) R.string.out_disconnect else R.string.out_connect), style = TextStyle(white, 13.sp, FontWeight.Bold), maxLines = 1)
    }
}
