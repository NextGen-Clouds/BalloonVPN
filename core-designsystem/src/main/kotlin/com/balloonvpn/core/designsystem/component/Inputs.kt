// The text of a form lives in its view model, so the fields use the variant with a value and a callback.
@file:Suppress("DEPRECATION")

package com.balloonvpn.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens

/** Persian and Arabic digits typed on a Persian keyboard, as the digits a server understands. */
fun String.latinDigits(): String = map { c ->
    when (c) {
        in '۰'..'۹' -> '0' + (c - '۰')
        in '٠'..'٩' -> '0' + (c - '٠')
        else -> c
    }
}.joinToString("")

/**
 * Text that a view model keeps. It goes there and comes back a frame later, and on a slow phone the
 * next letter is typed before that. So the field shows what was typed at once, an echo changes
 * nothing, and only a text that nobody typed here replaces it.
 */
@Composable
fun rememberTyped(value: String, onChange: (String) -> Unit): Pair<String, (String) -> Unit> {
    var text by rememberSaveable { mutableStateOf(value) }
    val sent = remember { ArrayDeque<String>() }
    LaunchedEffect(value) {
        val echo = sent.indexOf(value)
        if (echo >= 0) repeat(echo + 1) { sent.removeFirst() }
        else if (value != text) { sent.clear(); text = value }
    }
    return text to { typed -> sent.addLast(typed); text = typed; onChange(typed) }
}

/** [technical] is for phone numbers, codes and links: they read from left to right in both languages. */
@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String = "",
    icon: ImageVector? = null,
    error: String? = null,
    technical: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
    lines: Int = 1,
    ime: ImeAction = if (lines > 1) ImeAction.Default else ImeAction.Done,
    onIme: () -> Unit = {},
    showLabel: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = Balloon.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val edge by animateColorAsState(if (error != null) c.error else if (focused) c.primary2 else c.border, Balloon.motion.fade(), label = "edge")
    Column(modifier) {
        if (showLabel) Text(label, Modifier.padding(start = 4.dp, bottom = 6.dp), style = Balloon.type.secondary, color = c.text2)
        Row(
            Modifier.fillMaxWidth().clip(Dimens.field).background(if (c.dark) c.background2 else c.card).border(if (focused || error != null) 1.4.dp else 1.dp, edge, Dimens.field)
                .heightIn(min = 54.dp).padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = if (lines > 1) Alignment.Top else Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, null, Modifier.size(21.dp), tint = if (focused) c.primary2 else c.text2)
            val direction = if (technical) LayoutDirection.Ltr else LocalLayoutDirection.current
            val style = if (technical) Balloon.type.tech.copy(fontSize = Balloon.type.body.fontSize) else Balloon.type.body
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Box(Modifier.weight(1f).padding(vertical = if (lines > 1) 10.dp else 0.dp), contentAlignment = if (lines > 1) Alignment.TopStart else Alignment.CenterStart) {
                    if (value.isEmpty() && hint.isNotEmpty()) Text(hint, style = if (technical && hint.any { it.code > 0x7F }) Balloon.type.body else style, color = c.text3, maxLines = lines, overflow = TextOverflow.Ellipsis)
                    BasicTextField(
                        value, { onChange(if (technical) it.latinDigits() else it) },
                        Modifier.fillMaxWidth().semantics {
                            contentDescription = label
                            if (error != null) error(error)
                        },
                        textStyle = style.copy(color = c.text), cursorBrush = SolidColor(c.primary2), interactionSource = source,
                        singleLine = lines == 1, minLines = lines, maxLines = if (lines == 1) 1 else 8,
                        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ime), keyboardActions = KeyboardActions { onIme() },
                    )
                }
            }
            trailing?.invoke()
        }
        AnimatedVisibility(error != null) {
            Row(Modifier.padding(start = 4.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(BalloonIcons.Warning, null, Modifier.size(16.dp), tint = c.error)
                Text(error.orEmpty(), style = Balloon.type.caption, color = c.error)
            }
        }
    }
}

/** One box for each digit of a code. */
@Composable
fun CodeField(value: String, onChange: (String) -> Unit, label: String, length: Int = 5, wrong: Boolean = false, hidden: Boolean = false, modifier: Modifier = Modifier) {
    val c = Balloon.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BasicTextField(
            value, { text -> onChange(text.latinDigits().filter(Char::isDigit).take(length)) },
            modifier.focusRequester(focus).semantics { contentDescription = label },
            keyboardOptions = KeyboardOptions(keyboardType = if (hidden) KeyboardType.NumberPassword else KeyboardType.Number, imeAction = ImeAction.Done),
            decorationBox = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                    repeat(length) { i ->
                        val here = i == value.length
                        val edge by animateColorAsState(if (wrong) c.error else if (here) c.primary2 else c.border, Balloon.motion.fade(), label = "box")
                        Box(
                            Modifier.weight(1f, fill = false).width(54.dp).height(60.dp).clip(RoundedCornerShape(16.dp)).background(if (c.dark) c.background2 else c.card)
                                .border(if (here || wrong) 1.6.dp else 1.dp, edge, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(value.getOrNull(i)?.let { if (hidden) "•" else it.toString() }.orEmpty(), style = Balloon.type.tech.copy(fontSize = Balloon.type.title.fontSize, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            },
        )
    }
}

/** Two to four choices with a marker that slides between them. */
@Composable
fun <T> Segments(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Balloon.colors
    val haptics = Balloon.haptics
    BoxWithConstraints(modifier.fillMaxWidth().height(48.dp).clip(Dimens.field).background(if (c.dark) c.background2 else c.background2).border(1.dp, c.border, Dimens.field).padding(4.dp)) {
        val each = maxWidth / options.size
        val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
        val x by animateDpAsState(each * index, Balloon.motion.card(), label = "marker")
        Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(each).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(if (c.dark) c.primary.copy(alpha = .26f) else c.card).border(1.dp, c.primary2.copy(alpha = .35f), RoundedCornerShape(14.dp)))
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEach { (value, text) ->
                val on = value == selected
                Box(
                    Modifier.weight(1f).fillMaxHeight().selectable(on, interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { haptics.tick(); onSelect(value) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text, Modifier.padding(horizontal = 4.dp), style = Balloon.type.secondary.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.Medium), color = if (on) c.text else c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = Balloon.colors
    val fill by animateColorAsState(if (selected) c.primary else if (c.dark) c.elevated else c.card, Balloon.motion.fade(), label = "chip")
    val ink = if (selected) c.onPrimary else c.text2
    Row(
        modifier.semantics { this.selected = selected }.tap(shrink = .95f, onClick = onClick).clip(Dimens.chip).background(fill).border(1.dp, if (selected) Color.Transparent else c.border, Dimens.chip)
            .heightIn(min = 40.dp).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(17.dp), tint = ink)
        Text(text, style = Balloon.type.secondary.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium), color = ink, maxLines = 1)
    }
}

/** Chips in one row that scrolls to the edges of the screen. */
@Composable
fun <T> ChipRow(options: List<Triple<T, String, ImageVector?>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier, edge: PaddingValues = PaddingValues(0.dp)) {
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, text, icon) -> Chip(text, value == selected, { onSelect(value) }, icon = icon) }
    }
}

/** One of several answers, in a sheet or a form. */
@Composable
fun Choice(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, detail: String? = null, icon: ImageVector? = null, enabled: Boolean = true, trailing: (@Composable () -> Unit)? = null) {
    val c = Balloon.colors
    val edge by animateColorAsState(if (selected) c.primary2 else c.border, Balloon.motion.fade(), label = "edge")
    Row(
        modifier.fillMaxWidth().semantics { this.selected = selected }.tap(enabled = enabled, role = Role.RadioButton, shrink = .985f, onClick = onClick)
            .clip(Dimens.cardSmall).background(if (selected) c.primary.copy(alpha = if (c.dark) .13f else .07f) else if (c.dark) c.card else c.card).border(if (selected) 1.5.dp else 1.dp, edge, Dimens.cardSmall)
            .heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) IconBubble(icon, if (!enabled) c.text3 else if (selected) c.primary2 else c.text2)
        Column(Modifier.weight(1f)) {
            Text(title, style = Balloon.type.body.copy(fontWeight = FontWeight.SemiBold), color = if (enabled) c.text else c.text3)
            if (detail != null) Text(detail, style = Balloon.type.caption, color = c.text2)
        }
        trailing?.invoke() ?: Tick(selected, round = true)
    }
}
