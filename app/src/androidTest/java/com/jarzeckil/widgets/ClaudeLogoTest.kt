package com.jarzeckil.widgets

import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.OvalShape
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jarzeckil.widgets.claude.ClaudeLogo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Checks the logo extraction ClaudeLogo applies to Claude's launcher icon, on real icons. */
@RunWith(AndroidJUnit4::class)
class ClaudeLogoTest {
    @Test
    fun trimsAdaptiveForegroundToTheMark() {
        val mark = ShapeDrawable(OvalShape()).apply { paint.color = Color.RED }
        val icon = AdaptiveIconDrawable(ColorDrawable(Color.WHITE), InsetDrawable(mark, 0.35f))
        val logo = ClaudeLogo.extract(icon)!!
        // The mark fills the output: centre and edge midpoints are red, corners transparent.
        val mid = logo.width / 2
        assertEquals(Color.RED, logo.getPixel(mid, mid))
        assertTrue(Color.alpha(logo.getPixel(mid, 12)) > 200)
        assertEquals(0, Color.alpha(logo.getPixel(1, 1)))
    }

    @Test
    fun whiteMarkOnColouredBackgroundTakesTheBackgroundColour() {
        // Claude's launcher icon is a white spark on orange; its own widget draws the spark orange.
        val orange = Color.rgb(0xD9, 0x77, 0x57)
        val mark = ShapeDrawable(OvalShape()).apply { paint.color = Color.WHITE }
        val icon = AdaptiveIconDrawable(ColorDrawable(orange), InsetDrawable(mark, 0.35f))
        val logo = ClaudeLogo.extract(icon)!!
        val mid = logo.width / 2
        assertEquals(orange, logo.getPixel(mid, mid))
        assertEquals(0, Color.alpha(logo.getPixel(1, 1)))
    }

    @Test
    fun fallsBackToRoundIconWhenForegroundHasNoSeparateMark() {
        val icon = AdaptiveIconDrawable(ColorDrawable(Color.WHITE), ColorDrawable(Color.BLUE))
        val logo = ClaudeLogo.extract(icon)!!
        assertEquals(0, Color.alpha(logo.getPixel(1, 1)))
        assertTrue(Color.alpha(logo.getPixel(logo.width / 2, logo.height / 2)) == 255)
    }

    @Test
    fun extractsThisAppsOwnLauncherIcon() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertNotNull(ClaudeLogo.extract(context.packageManager.getApplicationIcon(context.packageName)))
    }
}
