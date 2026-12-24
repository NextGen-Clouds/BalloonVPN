package com.balloonvpn.feature.support

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.component.Flag
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.IconTap
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.SectionTitle
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.Spinner
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.model.ComponentKind
import com.balloonvpn.core.model.Health
import com.balloonvpn.core.model.Incident
import com.balloonvpn.core.model.StatusComponent
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.RetryPanel
import com.balloonvpn.core.ui.color
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.rememberNow
import com.balloonvpn.core.ui.words
import com.balloonvpn.core.ui.R as Ui

@Composable
fun StatusScreen(model: SupportViewModel = hiltViewModel()) {
    val load by model.status.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val f = fmt
    val c = Balloon.colors
    val now = rememberNow()
    Listen(model)
    Page(
        stringResource(R.string.status_title), nav::back, stringResource(Ui.string.back),
        actions = { if (busy == "status") Spinner(size = 22.dp, modifier = Modifier.padding(11.dp)) else IconTap(BalloonIcons.Refresh, stringResource(Ui.string.retry), model::refreshStatus) },
    ) {
        val s = when (val l = load) {
            Load.Loading -> return@Page SkeletonList(4)
            is Load.Failed -> return@Page RetryPanel(stringResource(l.reason.words), model::refreshStatus)
            is Load.Ready -> l.value
        }
        Panel(Modifier.fillMaxWidth(), glow = s.overall.color) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBubble(if (s.overall == Health.OPERATIONAL) BalloonIcons.ShieldCheck else if (s.overall == Health.UNKNOWN) BalloonIcons.Question else BalloonIcons.Warning, s.overall.color, 48.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(
                            when (s.overall) {
                                Health.OPERATIONAL -> R.string.overall_ok
                                Health.DEGRADED, Health.MAINTENANCE -> R.string.overall_degraded
                                Health.PARTIAL_OUTAGE -> R.string.overall_partial
                                Health.MAJOR_OUTAGE -> R.string.overall_major
                                Health.UNKNOWN -> R.string.overall_unknown
                            },
                        ),
                        style = Balloon.type.section,
                    )
                    Text(stringResource(R.string.status_updated, f.ago(s.updatedAt, now)), style = Balloon.type.caption, color = c.text2)
                }
            }
        }
        if (!s.live) Note(stringResource(R.string.status_not_live), icon = BalloonIcons.WifiOff, color = c.gold)
        val (countries, parts) = s.components.partition { it.kind == ComponentKind.COUNTRY }
        SectionTitle(stringResource(R.string.status_components))
        Parts(parts, s.live)
        SectionTitle(stringResource(R.string.status_countries))
        Parts(countries, s.live)
        val (planned, incidents) = s.incidents.partition { it.planned }
        SectionTitle(stringResource(R.string.status_incidents))
        if (incidents.isEmpty()) Text(stringResource(R.string.status_none), style = Balloon.type.secondary, color = c.text2)
        incidents.forEach { IncidentCard(it) }
        if (planned.isNotEmpty()) {
            SectionTitle(stringResource(R.string.status_planned))
            planned.forEach { IncidentCard(it) }
        }
        DemoTag()
    }
}

@Composable
private fun Parts(parts: List<StatusComponent>, live: Boolean) = LineGroup {
    parts.forEachIndexed { i, p ->
        if (i > 0) Hairline()
        Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val code = p.countryCode
            if (code != null) Flag(code, 28.dp)
            Text(p.name.here(), Modifier.weight(1f), style = Balloon.type.body)
            Pill(stringResource(p.health.words), if (live) p.health.color else Balloon.colors.text2)
        }
    }
}

@Composable
private fun IncidentCard(incident: Incident) {
    val f = fmt
    val c = Balloon.colors
    val over = incident.resolvedAt != null
    Panel(Modifier.fillMaxWidth(), shape = Dimens.cardSmall, spacing = 6.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(incident.title.here(), Modifier.weight(1f), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold))
            if (incident.planned) Pill(stringResource(R.string.health_maintenance), c.gold) else Pill(stringResource(if (over) R.string.status_resolved else R.string.status_ongoing), if (over) c.success else c.error)
        }
        Text(incident.body.here(), style = Balloon.type.secondary, color = c.text2)
        Text(stringResource(R.string.status_when, f.dateTime(incident.startedAt)), style = Balloon.type.caption, color = c.text3)
        incident.estimatedEnd?.takeIf { !over }?.let { Text(stringResource(R.string.status_eta, f.dateTime(it)), style = Balloon.type.caption, color = c.gold) }
    }
}

@get:StringRes
private val Health.words: Int
    get() = when (this) {
        Health.OPERATIONAL -> R.string.health_ok
        Health.DEGRADED -> R.string.health_degraded
        Health.PARTIAL_OUTAGE -> R.string.health_partial
        Health.MAJOR_OUTAGE -> R.string.health_major
        Health.MAINTENANCE -> R.string.health_maintenance
        Health.UNKNOWN -> R.string.health_unknown
    }

private val Health.color: Color
    @Composable get() = when (this) {
        Health.OPERATIONAL -> Balloon.colors.success
        Health.DEGRADED, Health.MAINTENANCE -> Balloon.colors.gold
        Health.PARTIAL_OUTAGE, Health.MAJOR_OUTAGE -> Balloon.colors.error
        Health.UNKNOWN -> Balloon.colors.text2
    }
