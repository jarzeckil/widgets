package com.jarzeckil.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.TypedValue
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.compose
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jarzeckil.widgets.claude.ClaudeWidget
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders the Claude widget at the sizes of Claude's own widget screenshots and saves PNGs,
 * so the design can be compared without a phone. Also fails if a size cannot be rendered.
 */
@OptIn(ExperimentalGlanceApi::class)
@RunWith(AndroidJUnit4::class)
class WidgetScreenshotTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rendersEverySize() = runBlocking {
        val out = File(context.filesDir, "screenshots").apply { mkdirs() }
        val sizes = mapOf(
            "strip-5x1" to DpSize(360.dp, 80.dp),
            "grid-2x2" to DpSize(170.dp, 175.dp),
            "panel-4x2" to DpSize(360.dp, 175.dp),
            "panel-4x3" to DpSize(360.dp, 260.dp),
        )
        for ((name, size) in sizes) {
            val views = ClaudeWidget().compose(context, size = size)
            val bitmap = withContext(Dispatchers.Main) { render(views, size) }
            File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        assertTrue(out.listFiles().orEmpty().size == sizes.size)
    }

    private fun render(views: android.widget.RemoteViews, size: DpSize): Bitmap {
        fun px(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).toInt()
        val width = px(size.width.value)
        val height = px(size.height.value)
        val parent = FrameLayout(context)
        val view = views.apply(context, parent)
        parent.addView(view, FrameLayout.LayoutParams(width, height))
        parent.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
        parent.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply { drawColor(0xFF7FA9E0.toInt()) }.also { parent.draw(it) }
        return bitmap
    }
}
