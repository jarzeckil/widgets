package com.jarzeckil.widgets.claude

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaudeWidgetLayoutTest {
    private val buttons = ClaudeWidgetSettings.DEFAULT_BUTTONS

    @Test
    fun shortWidgetIsOneRowThatFitsAsManyButtonsAsWidthAllows() {
        // 4x1 cell strip, about 260 x 70 dp: logo circle plus three buttons fit.
        val layout = ClaudeWidgetLayout.forSize(260f, 70f, buttons) as ClaudeWidgetLayout.Strip
        assertEquals(
            listOf(ClaudeAction.NEW_CHAT, ClaudeAction.CAMERA, ClaudeAction.CHATS, ClaudeAction.ARTIFACTS),
            layout.actions,
        )
    }

    @Test
    fun tallCellOnACustomGridStillFitsFiveItemsAcrossLikeTheOriginal() {
        // Measured on Łukasz's phone: the slot is ~380 dp wide and ~96 dp tall. Claude's own
        // strip shows logo + 4 buttons there; deriving button size from cell height gave only 4.
        val layout = ClaudeWidgetLayout.forSize(379f, 96f, buttons) as ClaudeWidgetLayout.Strip
        assertEquals(5, layout.actions.size)
        assertEquals(83.5f, layout.heightDp, 0.01f)
        // Original: padding 30 px and logo 158 px at 2.625 px/dp.
        assertEquals(11.4f, layout.paddingDp, 0.2f)
        assertEquals(60.2f, layout.sideDp, 0.5f)
    }

    @Test
    fun buttonCountGrowsWithWidthNotHeight() {
        val counts = listOf(70f, 84f, 96f).map {
            (ClaudeWidgetLayout.forSize(379f, it, buttons) as ClaudeWidgetLayout.Strip).actions.size
        }
        assertTrue("a taller cell must not drop below five items: $counts", counts.all { it >= 5 })
        val narrow = ClaudeWidgetLayout.forSize(250f, 96f, buttons) as ClaudeWidgetLayout.Strip
        assertEquals(3, narrow.actions.size)
    }

    @Test
    fun narrowStripStillShowsTheLogo() {
        val layout = ClaudeWidgetLayout.forSize(60f, 60f, buttons) as ClaudeWidgetLayout.Strip
        assertEquals(listOf(ClaudeAction.NEW_CHAT), layout.actions)
    }

    @Test
    fun stripDoesNotRepeatAButtonChosenTwice() {
        val layout = ClaudeWidgetLayout.forSize(600f, 70f, listOf(ClaudeAction.NEW_CHAT, ClaudeAction.CODE, ClaudeAction.CODE, ClaudeAction.CAMERA))
            as ClaudeWidgetLayout.Strip
        assertEquals(layout.actions.distinct(), layout.actions)
    }

    @Test
    fun squareWidgetIsTwoByTwoGrid() {
        val layout = ClaudeWidgetLayout.forSize(150f, 150f, buttons)
        assertEquals(
            ClaudeWidgetLayout.Grid(
                top = listOf(ClaudeAction.NEW_CHAT, ClaudeAction.CAMERA),
                bottom = listOf(ClaudeAction.CHATS, ClaudeAction.ARTIFACTS),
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

    @Test
    fun panelRowLeavesOutWhatTheBarAlreadyOpens() {
        val layout = ClaudeWidgetLayout.forSize(330f, 180f, buttons) as ClaudeWidgetLayout.Panel
        assertEquals(listOf(ClaudeAction.CHATS, ClaudeAction.ARTIFACTS, ClaudeAction.CODE), layout.buttons)
    }
}
