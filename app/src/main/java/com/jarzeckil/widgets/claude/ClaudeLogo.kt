package com.jarzeckil.widgets.claude

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import java.io.File

/**
 * The Claude logo, taken at runtime from the Claude app installed on the phone, so this
 * repository ships no Anthropic artwork. Uses the foreground layer of Claude's launcher icon
 * (a public, stable API), trimmed to the mark itself. Cached as a PNG per Claude version.
 */
object ClaudeLogo {
    private const val TAG = "ClaudeLogo"
    private const val RENDER_PX = 432
    private const val OUTPUT_PX = 192

    /** Bump when [extract] changes, so logos cached by an older build are redrawn. */
    private const val FORMAT = 2

    /** Claude's logo, or `null` when Claude is missing or its icon has no usable mark. */
    fun load(context: Context): Bitmap? {
        val stamp = stamp(context) ?: return null
        val dir = File(context.filesDir, "claude_logo")
        val file = File(dir, "$stamp-v$FORMAT.png")
        if (file.isFile) BitmapFactory.decodeFile(file.path)?.let { return it }
        val bitmap = try {
            extract(context.packageManager.getApplicationIcon(ClaudeLaunchPlan.PACKAGE))
        } catch (e: Exception) {
            Log.w(TAG, "Could not read Claude's icon", e)
            null
        } ?: return null
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() } // Only the current Claude version is kept.
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bitmap
    }

    /** Whether the logo cached for the installed Claude exists (or Claude is missing, so nothing to draw). */
    fun isCurrent(context: Context): Boolean {
        val stamp = stamp(context) ?: return true
        return File(File(context.filesDir, "claude_logo"), "$stamp-v$FORMAT.png").isFile
    }

    private fun stamp(context: Context): String? = try {
        val info = context.packageManager.getPackageInfo(ClaudeLaunchPlan.PACKAGE, 0)
        "${info.longVersionCode}-${info.lastUpdateTime}"
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    /**
     * Foreground layer of an adaptive icon, trimmed to its visible pixels. A foreground that
     * fills the whole layer has no separate mark; then the full icon is used, cut to a circle.
     *
     * Claude's icon is a white mark on an orange background, while its widget draws the mark
     * orange. So a colourless mark on a coloured background takes the background's colour.
     */
    internal fun extract(icon: Drawable): Bitmap? {
        val adaptive = icon as? AdaptiveIconDrawable
        val foreground = adaptive?.foreground
        if (foreground != null) {
            val layer = render(foreground, RENDER_PX)
            val box = opaqueBounds(layer)
            if (box != null && !coversLayer(box, RENDER_PX)) {
                val mark = square(layer, box)
                val brand = adaptive.background?.let { averageColor(render(it, RENDER_PX)) }
                return if (brand != null && isColourless(averageColor(mark)) && !isColourless(brand)) tint(mark, brand) else mark
            }
        }
        return circle(render(icon, RENDER_PX))
    }

    /** Average colour of the opaque pixels, or `null` when there are none. */
    private fun averageColor(bitmap: Bitmap): Int? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0L
        for (p in pixels) if ((p ushr 24) > 128) {
            r += Color.red(p); g += Color.green(p); b += Color.blue(p); n++
        }
        return if (n == 0L) null else Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }

    /** White, grey or black: saturation below 20%. */
    private fun isColourless(color: Int?): Boolean {
        if (color == null) return false
        val hsv = FloatArray(3).also { Color.colorToHSV(color, it) }
        return hsv[1] < 0.2f
    }

    private fun tint(mark: Bitmap, color: Int): Bitmap {
        val out = Bitmap.createBitmap(mark.width, mark.height, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(mark, 0f, 0f, Paint().apply { colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN) })
        return out
    }

    private fun render(drawable: Drawable, px: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, px, px)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    /** Left, top, right, bottom (exclusive) of pixels with real alpha, or `null` if none. */
    private fun opaqueBounds(bitmap: Bitmap): IntArray? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
        var left = w
        var top = h
        var right = -1
        var bottom = -1
        for (y in 0 until h) for (x in 0 until w) {
            if ((pixels[y * w + x] ushr 24) > 24) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
        return if (right < 0) null else intArrayOf(left, top, right + 1, bottom + 1)
    }

    private fun coversLayer(box: IntArray, px: Int): Boolean =
        (box[2] - box[0]) > px * 0.95 && (box[3] - box[1]) > px * 0.95

    /** Crops [box] into a centred square with a small margin, scaled to [OUTPUT_PX]. */
    private fun square(source: Bitmap, box: IntArray): Bitmap {
        val side = maxOf(box[2] - box[0], box[3] - box[1])
        val padded = (side * 1.04f).toInt()
        val out = Bitmap.createBitmap(OUTPUT_PX, OUTPUT_PX, Bitmap.Config.ARGB_8888)
        val scale = OUTPUT_PX.toFloat() / padded
        val cx = (box[0] + box[2]) / 2f
        val cy = (box[1] + box[3]) / 2f
        Canvas(out).apply {
            translate(OUTPUT_PX / 2f, OUTPUT_PX / 2f)
            scale(scale, scale)
            translate(-cx, -cy)
            drawBitmap(source, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        return out
    }

    private fun circle(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(OUTPUT_PX, OUTPUT_PX, Bitmap.Config.ARGB_8888)
        val half = OUTPUT_PX / 2f
        Canvas(out).apply {
            clipPath(Path().apply { addCircle(half, half, half, Path.Direction.CW) })
            scale(OUTPUT_PX.toFloat() / source.width, OUTPUT_PX.toFloat() / source.height)
            drawBitmap(source, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        return out
    }
}
