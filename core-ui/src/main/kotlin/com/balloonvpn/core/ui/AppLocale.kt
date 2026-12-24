package com.balloonvpn.core.ui

import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.balloonvpn.core.model.AppLanguage
import java.util.Locale

private fun Context.configurationFor(language: AppLanguage) = Configuration(resources.configuration).apply {
    val locale = Locale.forLanguageTag(language.tag)
    setLocale(locale)
    setLayoutDirection(locale)
}

/** This context in [language], for words outside the interface: notifications, the tile and widgets. */
fun Context.inLanguage(language: AppLanguage): Context = createConfigurationContext(configurationFor(language))

/** Switches words, digits and direction at once, without restarting the app. */
@Composable
fun AppLocale(language: AppLanguage, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val outside = LocalConfiguration.current
    val here = remember(context, outside, language) {
        // a wrapper, not a new context: the activity stays reachable for launchers and view models
        object : ContextThemeWrapper(context, 0) {
            override fun getTheme() = context.theme
        }.apply { applyOverrideConfiguration(context.configurationFor(language)) }
    }
    val persian = language == AppLanguage.PERSIAN
    CompositionLocalProvider(
        LocalContext provides here,
        LocalConfiguration provides here.resources.configuration,
        LocalLayoutDirection provides if (persian) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalFormat provides remember(here, persian) { Format(here.resources, persian) },
        content = content,
    )
}
