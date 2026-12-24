package com.balloonvpn.feature.subscriptions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.Bars
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Ring
import com.balloonvpn.core.designsystem.component.Segments
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.StatePanel
import com.balloonvpn.core.designsystem.component.fitWidth
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.map
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.Bytes
import com.balloonvpn.core.model.UsageRange
import com.balloonvpn.core.model.UsageReport
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.RetryPanel
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.rememberNow
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.words
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import com.balloonvpn.core.ui.R as Ui

@Composable
fun UsageScreen(id: String, model: UsageViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val subs by model.subscriptions.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val f = fmt
    val c = Balloon.colors
    LaunchedEffect(id) { model.load(id) }
    val sub = subs.valueOrNull?.firstOrNull { it.id == id }
    Page(stringResource(R.string.usage_title), nav::back, stringResource(Ui.string.back)) {
        if (sub == null) return@Page SkeletonList(3, 150.dp)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Ring(sub.remainingFraction, Modifier.size(216.dp), stroke = 18.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(f.size(sub.remaining), Modifier.widthIn(max = 146.dp).fitWidth(), style = Balloon.type.title.copy(fontSize = 28.sp), maxLines = 1, softWrap = false)
                    Text(stringResource(R.string.usage_left), style = Balloon.type.secondary, color = c.text2)
                    Text(stringResource(Ui.string.sub_left_of, f.percent((sub.remainingFraction * 100).roundToInt()), f.size(sub.total)), style = Balloon.type.caption, color = c.text3)
                }
            }
        }
        Segments(
            listOf(UsageRange.TODAY to R.string.usage_today, UsageRange.WEEK to R.string.usage_week, UsageRange.MONTH to R.string.usage_month, UsageRange.PERIOD to R.string.usage_period).map { it.first to stringResource(it.second) },
            state.range, { model.load(id, it) },
        )
        when (val report = state.report) {
            Load.Loading -> SkeletonList(2, 180.dp)
            is Load.Failed -> RetryPanel(stringResource(report.reason.words), { model.load(id) })
            is Load.Ready -> Report(report.value, daysLeft = sub.daysLeft(rememberNow()))
        }
        DemoTag()
    }
}

@Composable
private fun Report(r: UsageReport, daysLeft: Int) {
    val f = fmt
    val c = Balloon.colors
    if (r.points.all { it.total.value == 0L }) return StatePanel(BuddyMood.SLEEPY, stringResource(R.string.usage_none), stringResource(R.string.usage_none_text), style = LocalBuddyStyle.current)
    var selected by remember(r.range) { mutableStateOf<Int?>(null) }
    val top = r.points.maxOf { it.total.value }.coerceAtLeast(1).toFloat()
    val point = selected?.let { r.points.getOrNull(it) }
    Panel(Modifier.fillMaxWidth(), spacing = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(f.size(point?.total ?: (r.down + r.up)), style = Balloon.type.subtitle)
                Text(
                    if (point == null) stringResource(R.string.usage_tap) else if (r.range == UsageRange.TODAY) f.time(point.at) else f.date(point.at, year = false),
                    style = Balloon.type.caption, color = c.text2,
                )
            }
            Key(R.string.usage_down, c.primary)
            Key(R.string.usage_up, c.light)
        }
        Bars(r.points.map { it.down.value / top to it.up.value / top }, selected, { selected = it }, stringResource(R.string.usage_chart), Modifier.fillMaxWidth().height(170.dp))
        Row {
            val show = when { r.points.size <= 7 -> r.points.indices.toList(); else -> listOf(0, r.points.size / 2, r.points.lastIndex) }
            show.forEachIndexed { i, at ->
                Text(
                    r.points[at].let { if (r.range == UsageRange.TODAY) f.time(it.at) else if (r.points.size <= 7) f.weekday(it.at) else f.date(it.at, year = false) }, Modifier.weight(1f), style = Balloon.type.caption, color = c.text3,
                    textAlign = if (r.points.size <= 7) TextAlign.Center else if (i == 0) TextAlign.Start else if (i == show.lastIndex) TextAlign.End else TextAlign.Center,
                )
            }
        }
    }
    val empty = r.daysUntilEmpty
    val forecast = when {
        empty == null -> stringResource(R.string.usage_no_forecast)
        empty >= daysLeft -> stringResource(R.string.usage_enough)
        else -> stringResource(R.string.usage_forecast, f.plural(Ui.plurals.days, empty))
    }
    Note(forecast, icon = BalloonIcons.Clock)
    val days = r.points.count { it.total.value > 0 }.coerceAtLeast(1)
    LineGroup {
        Line(stringResource(R.string.usage_down), icon = BalloonIcons.ArrowDown, value = f.size(r.down)); Hairline()
        Line(stringResource(R.string.usage_up), icon = BalloonIcons.ArrowUp, value = f.size(r.up)); Hairline()
        Line(stringResource(R.string.usage_time), icon = BalloonIcons.Clock, value = f.duration(r.connectedMinutes))
        if (r.range != UsageRange.TODAY) {
            Hairline()
            Line(stringResource(R.string.usage_average), icon = BalloonIcons.Chart, value = f.size(Bytes((r.down + r.up).value / days))); Hairline()
            val peak = r.points.maxBy { it.total.value }
            Line(stringResource(R.string.usage_peak), icon = BalloonIcons.Bolt, value = f.size(peak.total), detail = f.date(peak.at))
        }
        Hairline()
        Line(stringResource(R.string.usage_speed), icon = BalloonIcons.Gauge, trailing = { Text(f.speed(r.averageSpeedBps)?.let { "${it.first} ${it.second}" } ?: "—", style = Balloon.type.tech) })
        r.topServer?.let { s -> Hairline(); Line(stringResource(R.string.usage_server), icon = BalloonIcons.Globe, value = s.country.name.here() + " · " + s.name) }
    }
    Text(stringResource(R.string.usage_official), style = Balloon.type.caption, color = c.text2)
    Panel(Modifier.fillMaxWidth(), spacing = 4.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(BalloonIcons.Phone, null, Modifier.size(20.dp), tint = c.text2)
            Text(stringResource(R.string.usage_device), Modifier.weight(1f), style = Balloon.type.body.copy(fontWeight = FontWeight.SemiBold))
            Text(f.size(r.deviceDown + r.deviceUp), style = Balloon.type.body)
        }
        Text(stringResource(R.string.usage_device_text), style = Balloon.type.caption, color = c.text2)
    }
}

@Composable
private fun Key(name: Int, color: Color) = Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(9.dp).clip(CircleShape).background(color))
    Text(stringResource(name), style = Balloon.type.caption, color = Balloon.colors.text2)
}
