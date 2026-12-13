package com.jarzeckil.widgets.claude

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaudeWidgetLayoutTest {
    private val buttons = ClaudeWidgetSettings.DEFAULT_BUTTONS

    @Test
    fun shortWidgetIsOneRowThatFitsAsManyButtonsAsWidthAllows() {
        // 5x1 cell strip, about 330 x 70 dp: logo circle plus four buttons fit, as on Claude's widget.
        val layout = ClaudeWidgetLayout.forSize(330f, 70f, buttons) as ClaudeWidgetLayout.Strip
        assertEquals(
            listOf(ClaudeAction.NEW_CHAT, ClaudeAction.VOICE, ClaudeAction.CAMERA, ClaudeAction.DICTATION, ClaudeAction.CODE),
            layout.actions,
        )
    }

    @Test
    fun tallCellOnACustomGridStillFitsFiveItemsAcrossLikeTheOriginal() {
        // Measured on Łukasz's phone: the slot is ~380 dp wide and ~96 dp tall. Claude's own
        // strip shows logo + 4 buttons there; deriving button size from cell height gave only 4.
        val layout = ClaudeWidgetLayout.forSize(379f, 96f, buttons) as ClaudeWidgetLayout.Strip
        assertEquals(5, layout.actions.size)
        assertEquals(84f, layout.heightDp, 0.01f)
    }

    @Test
    fun buttonCountGrowsWithWidthNotHeight() {
        val counts = listOf(70f, 84f, 96f).map {
            (ClaudeWidgetLayout.forSize(379f, it, buttons) as ClaudeWidgetLayout.Strip).actions.size
        }
        assertTrue("a taller cell must not drop below five items: $counts", counts.all { it >= 5 })
        val wide = ClaudeWidgetLayout.forSize(520f, 96f, buttons) as ClaudeWidgetLayout.Strip
        assertEquals(7, wide.actions.size)
    }

    @Test
    fun narrowStripStillShowsTheLogo() {
        val layout = ClaudeWidgetLayout.forSize(60f, 60f, buttons) as ClaudeWidgetLayout.Strip
        assertEquals(listOf(ClaudeAction.NEW_CHAT), layout.actions)
    }

    @Test
    fun stripDoesNotRepeatAButtonChosenTwice() {
        val layout = ClaudeWidgetLayout.forSize(600f, 70f, listOf(ClaudeAction.VOICE, ClaudeAction.CODE, ClaudeAction.CODE, ClaudeAction.CAMERA))
            as ClaudeWidgetLayout.Strip
        assertEquals(layout.actions.distinct(), layout.actions)
    }

    @Test
    fun squareWidgetIsTwoByTwoGrid() {
        val layout = ClaudeWidgetLayout.forSize(150f, 150f, buttons)
        assertEquals(
            ClaudeWidgetLayout.Grid(
                top = listOf(ClaudeAction.NEW_CHAT, ClaudeAction.VOICE),
                bottom = listOf(ClaudeAction.DICTATION, ClaudeAction.CODE),
            ),
            layout,
        )
    }

    @Test
    fun topRowIsCappedLikeTheOriginalBar() {
        assertEquals(58f, ClaudeWidgetLayout.topRowDp(400f), 0.01f)
        assertEquals((150f - 24f - 8f) * 0.4f, ClaudeWidgetLayout.topRowDp(150f), 0.01f)
    }

    @Test
    fun wideAndTallWidgetsArePanels() {
        assertTrue(ClaudeWidgetLayout.forSize(330f, 150f, buttons) is ClaudeWidgetLayout.Panel)
        assertTrue(ClaudeWidgetLayout.forSize(330f, 250f, buttons) is ClaudeWidgetLayout.Panel)
    }
}
