package com.jarzeckil.widgets

import android.content.Context
import android.graphics.Bitmap
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.compose
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jarzeckil.widgets.claude.ClaudeWidget
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders the Claude widget at the sizes of Claude's own widget screenshots and saves PNGs,
 * so the design can be compared without a phone. The views are shown in a real window and
 * captured from the screen: rounded corners are clipped only by hardware rendering.
 */
@OptIn(ExperimentalGlanceApi::class)
@RunWith(AndroidJUnit4::class)
class WidgetScreenshotTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext

    @Test
    fun rendersEverySize() {
        val out = File(context.filesDir, "screenshots").apply { mkdirs() }
        val sizes = mapOf(
            "strip-5x1" to DpSize(360.dp, 80.dp),
            "grid-2x2" to DpSize(170.dp, 175.dp),
            "panel-4x2" to DpSize(360.dp, 175.dp),
            "panel-4x3" to DpSize(360.dp, 260.dp),
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            for ((name, size) in sizes) {
                val views = runBlocking { ClaudeWidget().compose(context, size = size) }
                var bounds = IntArray(4)
                scenario.onActivity { activity -> bounds = show(activity, views, size) }
                instrumentation.waitForIdleSync()
                Thread.sleep(500)
                val screen = instrumentation.uiAutomation.takeScreenshot()
                val crop = Bitmap.createBitmap(screen, bounds[0], bounds[1], bounds[2], bounds[3])
                File(out, "$name.png").outputStream().use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        assertEquals(sizes.size, out.listFiles().orEmpty().size)
    }

    /** Shows [views] over the activity on a wallpaper-like backdrop; returns x, y, width, height on screen. */
    private fun show(activity: android.app.Activity, views: RemoteViews, size: DpSize): IntArray {
        fun px(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, activity.resources.displayMetrics).toInt()
        val margin = px(24f)
        val top = px(120f)
        val width = px(size.width.value)
        val height = px(size.height.value)
        val root = activity.window.decorView as ViewGroup
        root.findViewWithTag<FrameLayout>(TAG)?.let(root::removeView)
        val backdrop = FrameLayout(activity).apply {
            tag = TAG
            setBackgroundColor(0xFF7FA9E0.toInt())
        }
        backdrop.addView(
            views.apply(activity, backdrop),
            FrameLayout.LayoutParams(width, height).apply { leftMargin = margin; topMargin = top },
        )
        root.addView(backdrop, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val pad = px(8f)
        return intArrayOf(margin - pad, top - pad, width + 2 * pad, height + 2 * pad)
    }

    private companion object {
        const val TAG = "widget-screenshot"
    }
}
