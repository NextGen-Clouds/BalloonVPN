package com.balloonvpn.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyImages
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.buddy.BuddyStyle
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.BalloonTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Draws Buddy in every mood and in every outfit, so a change to the puppet can be seen at a glance. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h800dp-xhdpi")
class BuddyPicturesTest {
    @get:Rule
    val compose = createComposeRule()

    private fun picture(name: String, content: @Composable () -> Unit) {
        BuddyImages.immediate = true
        compose.setContent { BalloonTheme(animations = false) { Column(Modifier.background(Balloon.colors.background)) { content() } } }
        compose.onRoot().captureRoboImage(System.getProperty("pictures") + "/$name.png")
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun moods() = picture("moods") {
        FlowRow(maxItemsInEachRow = 5) {
            BuddyMood.entries.forEach { Column { Buddy(it, Modifier.size(190.dp)); Text(it.name, style = Balloon.type.tech) } }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun wardrobe() = picture("wardrobe") {
        FlowRow(maxItemsInEachRow = 5) {
            listOf("classic", "white", "blue", "space", "pilot", "ninja", "winter", "vip").filter { "legs_${it}_11" in com.balloonvpn.core.designsystem.buddy.pictureNames }
                .forEach { Buddy(BuddyMood.WAVING, Modifier.size(150.dp), BuddyStyle(it)) }
            listOf("headphones", "sunglasses", "cap", "crown", "backpack", "gaming", "goldphones", "stethoscope").forEach { Buddy(BuddyMood.WAITING, Modifier.size(150.dp), BuddyStyle(accessory = it)) }
            listOf("yalda", "nowruz", "santa", "blackfriday", "balloonday", "birthday").forEach { Buddy(BuddyMood.CURIOUS, Modifier.size(150.dp), BuddyStyle(occasion = it)) }
        }
    }
}
