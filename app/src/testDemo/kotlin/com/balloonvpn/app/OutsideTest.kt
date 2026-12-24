package com.balloonvpn.app

import android.app.Application
import android.app.Notification
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.allViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import androidx.test.core.app.ApplicationProvider
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.feature.widgets.ConnectionNotice
import com.balloonvpn.feature.widgets.LargeWidget
import com.balloonvpn.feature.widgets.MediumWidget
import com.balloonvpn.feature.widgets.Outside
import com.balloonvpn.feature.widgets.SmallWidget
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import javax.inject.Inject

/** What the app shows outside its own window: the widgets and the notification of the connection. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = "w393dp-h852dp-xhdpi")
class OutsideTest {
    @get:Rule val hilt = HiltAndroidRule(this)
    @Inject lateinit var demo: Demo
    @Inject lateinit var notice: ConnectionNotice
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    private fun ready() {
        stillLife()
        hilt.inject()
        demo.signIn()
        Outside.of(app).start(MutableStateFlow(false))
    }

    /** Draws the widget as a launcher does and returns the words on it. */
    private fun draw(name: String, widget: GlanceAppWidget, size: DpSize): List<String> = runBlocking {
        val views = widget.compose(app, size = size)
        val scale = app.resources.displayMetrics.density
        val frame = FrameLayout(app)
        frame.addView(views.apply(app, frame))
        val (w, h) = (size.width.value * scale).toInt() to (size.height.value * scale).toInt()
        frame.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
        frame.layout(0, 0, w, h)
        val picture = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        frame.draw(Canvas(picture))
        File(System.getProperty("pictures")!!, "widgets/$name.png").apply { parentFile!!.mkdirs() }.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        frame.allViews.filterIsInstance<TextView>().map { it.text.toString() }.filter { it.isNotEmpty() }.toList()
    }

    private fun drawAll(state: String) = listOf(
        draw("small-$state", SmallWidget(), DpSize(72.dp, 72.dp)), draw("medium-$state", MediumWidget(), DpSize(156.dp, 172.dp)), draw("large-$state", LargeWidget(), DpSize(330.dp, 156.dp)),
    )

    @Test
    fun `widgets follow the connection and say that they are a demo`() {
        ready()
        val off = drawAll("off")
        demo.connect()
        runBlocking { Outside.of(app).state.first { it.vpn == demo.engine.state.value } }
        val on = drawAll("on")
        off.zip(on).forEach { (before, after) -> assertTrue("$before then $after", before.isNotEmpty() && before != after) }
        for (widget in listOf(off[1], off[2], on[1], on[2])) assertTrue("$widget", widget.any { "نمایشی" in it })
    }

    @Test
    fun `the notification lives as long as the connection`() {
        ready()
        assertNull(notice.build())
        demo.connect()
        val shown = runBlocking { Outside.of(app).state.first { it.vpn == demo.engine.state.value }; notice.current.filterNotNull().first { it.usesClock } }
        assertEquals(3, shown.actions.size)
        assertTrue(shown.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals("Balloon VPN", shown.extras.getString(Notification.EXTRA_TITLE))
        assertTrue("نمایشی" in shown.extras.getCharSequence(Notification.EXTRA_SUB_TEXT)!!)
        demo.engine.disconnect()
        runBlocking { Outside.of(app).state.first { it.vpn == VpnState.Disconnected } }
        assertNull(notice.build())
    }

    private val Notification.usesClock get() = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)
}
