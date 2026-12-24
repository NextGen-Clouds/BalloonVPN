package com.balloonvpn.feature.club

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.buddy.BuddyStyle
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.Burst
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.CoinPicture
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.RollingText
import com.balloonvpn.core.designsystem.component.Segments
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.map
import com.balloonvpn.core.model.BuddyLook
import com.balloonvpn.core.model.ItemAccess
import com.balloonvpn.core.model.Rarity
import com.balloonvpn.core.model.WardrobeItem
import com.balloonvpn.core.model.WardrobeSlot
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.color
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.style
import com.balloonvpn.core.ui.words
import kotlinx.coroutines.flow.first
import com.balloonvpn.core.ui.R as Ui

@Composable
fun WardrobeScreen(model: ClubViewModel = hiltViewModel()) {
    val items by model.items.collectAsStateWithLifecycle()
    val look by model.look.collectAsStateWithLifecycle()
    val coins by model.coins.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val signedIn by model.signedIn.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val haptics = Balloon.haptics
    val f = fmt
    val c = Balloon.colors
    var slot by rememberSaveable { mutableStateOf(WardrobeSlot.OUTFIT) }
    var tried by rememberSaveable { mutableStateOf<String?>(null) }
    var confetti by remember { mutableIntStateOf(0) }
    val item = items.firstOrNull { it.id == tried }
    val shown = if (item != null) look.with(item) else look
    Listen(model) {
        haptics.success()
        if (it == ClubEvent.Bought) confetti++
        overlay.show(f.resources.getString(if (it == ClubEvent.Bought) R.string.bought_message else R.string.worn_message), ToastKind.GOOD)
    }
    Page(
        stringResource(R.string.wardrobe_title), nav::back, stringResource(Ui.string.back), scrolls = false, spacing = 12.dp,
        actions = {
            Row(Modifier.padding(end = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { CoinPicture(20.dp); RollingText(f.n(coins), Balloon.type.body.copy(fontWeight = FontWeight.Bold)) }
        },
        bottom = { Action(item, look, coins, busy, signedIn, model) },
    ) {
        Box(Modifier.fillMaxWidth().height(232.dp).clip(Dimens.card).background(Brush.radialGradient(listOf(c.primary.copy(alpha = .34f), c.card), radius = 620f)).border(1.dp, c.border, Dimens.card), contentAlignment = Alignment.Center) {
            Crossfade(shown, animationSpec = Balloon.motion.fade(), label = "look") { Buddy(if (confetti > 0 && item?.access == ItemAccess.OWNED) BuddyMood.CHEERING else BuddyMood.RISING, Modifier.size(232.dp), it.style()) }
            Burst(confetti, Modifier.fillMaxSize())
            if (item != null) Pill(stringResource(item.rarity.words), item.rarity.color, Modifier.align(Alignment.TopStart).padding(14.dp))
        }
        Segments(
            listOf(WardrobeSlot.OUTFIT to R.string.slot_outfit, WardrobeSlot.ACCESSORY to R.string.slot_accessory, WardrobeSlot.OCCASION to R.string.slot_occasion).map { it.first to stringResource(it.second) }, slot,
            { slot = it; tried = null },
        )
        LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items.filter { it.slot == slot }, key = { it.id }) { ItemCard(it, tried == it.id, look.has(it)) { tried = if (tried == it.id) null else it.id } }
        }
    }
}

private fun BuddyLook.has(item: WardrobeItem) = item.id == when (item.slot) { WardrobeSlot.OUTFIT -> outfit; WardrobeSlot.ACCESSORY -> accessory; WardrobeSlot.OCCASION -> occasion }

private fun BuddyLook.with(item: WardrobeItem) = when (item.slot) {
    WardrobeSlot.OUTFIT -> copy(outfit = item.id)
    WardrobeSlot.ACCESSORY -> copy(accessory = item.id)
    WardrobeSlot.OCCASION -> copy(occasion = item.id)
}

private fun BuddyLook.without(item: WardrobeItem) = when (item.slot) {
    WardrobeSlot.OUTFIT -> copy(outfit = "classic")
    WardrobeSlot.ACCESSORY -> copy(accessory = null)
    WardrobeSlot.OCCASION -> copy(occasion = null)
}

@get:StringRes
private val Rarity.words: Int
    get() = when (this) {
        Rarity.COMMON -> R.string.rarity_common
        Rarity.RARE -> R.string.rarity_rare
        Rarity.EPIC -> R.string.rarity_epic
        Rarity.SEASONAL -> R.string.rarity_seasonal
    }

private val Rarity.color: Color
    @Composable get() = when (this) {
        Rarity.COMMON -> Balloon.colors.text2
        Rarity.RARE -> Balloon.colors.primary2
        Rarity.EPIC -> Balloon.colors.gold
        Rarity.SEASONAL -> Balloon.colors.success
    }

@Composable
private fun ItemCard(item: WardrobeItem, picked: Boolean, worn: Boolean, onClick: () -> Unit) {
    val c = Balloon.colors
    val open = item.access == ItemAccess.OWNED || item.access == ItemAccess.FOR_SALE
    val look = when (item.slot) {
        WardrobeSlot.OUTFIT -> BuddyStyle(outfit = item.id)
        WardrobeSlot.ACCESSORY -> BuddyStyle(accessory = item.id)
        WardrobeSlot.OCCASION -> BuddyStyle(occasion = item.id)
    }
    Panel(Modifier.fillMaxWidth().semantics { selected = picked }, onClick = onClick, glow = if (picked) c.primary else null, shape = Dimens.cardSmall, padding = PaddingValues(8.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Buddy(BuddyMood.WAITING, Modifier.size(84.dp).alpha(if (open) 1f else .45f), look, animate = false)
            if (!open) Icon(BalloonIcons.Lock, null, Modifier.align(Alignment.TopEnd).size(16.dp), tint = c.text2)
            if (worn) Icon(BalloonIcons.Check, null, Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(c.success).padding(3.dp), tint = Color(0xFF04271A))
        }
        Text(item.name.here(), Modifier.fillMaxWidth(), style = Balloon.type.caption.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            when {
                worn -> Text(stringResource(R.string.wearing), style = Balloon.type.caption, color = c.success)
                item.access == ItemAccess.OWNED -> Text(stringResource(R.string.owned), style = Balloon.type.caption, color = c.text2)
                item.access == ItemAccess.FOR_SALE -> { CoinPicture(14.dp); Text(" " + fmt.n(item.price ?: 0), style = Balloon.type.caption.copy(fontWeight = FontWeight.Bold), color = c.gold) }
                else -> Text(stringResource(item.rarity.words), style = Balloon.type.caption, color = item.rarity.color)
            }
        }
    }
}

/** The one thing that can be done with the chosen item, or how to get it. */
@Composable
private fun Action(item: WardrobeItem?, look: BuddyLook, coins: Int, busy: String?, signedIn: Boolean, model: ClubViewModel) {
    val f = fmt
    val nav = LocalNavigator.current
    val fill = Modifier.fillMaxWidth()
    if (item == null) return BalloonButton(stringResource(R.string.wearing), {}, fill, enabled = false, kind = ButtonKind.SOFT)
    val price = item.price ?: 0
    when (item.access) {
        ItemAccess.OWNED ->
            if (look.has(item)) BalloonButton(stringResource(R.string.take_off), { model.wear(look.without(item)) }, fill, kind = ButtonKind.SOFT, enabled = item.id != "classic", loading = busy == "wear")
            else BalloonButton(stringResource(R.string.wear), { model.wear(look.with(item)) }, fill, icon = BalloonIcons.Shirt, loading = busy == "wear")
        ItemAccess.FOR_SALE ->
            if (!signedIn) BalloonButton(stringResource(R.string.club_sign_in_go), { nav.go(Route.Login()) }, fill)
            else if (coins < price) Note(stringResource(R.string.reward_short, f.n(price - coins)), icon = BalloonIcons.Coin, color = Balloon.colors.gold)
            else BalloonButton(stringResource(R.string.buy_for, f.n(price)), { model.buy(item.id) }, fill, kind = ButtonKind.GOLD, loading = busy == "buy")
        else -> Note(
            item.condition?.here() ?: stringResource(when (item.access) { ItemAccess.VIP_ONLY -> R.string.locked_vip; ItemAccess.OUT_OF_SEASON -> R.string.locked_season; else -> R.string.locked_mission }), icon = BalloonIcons.Lock,
        )
    }
}
