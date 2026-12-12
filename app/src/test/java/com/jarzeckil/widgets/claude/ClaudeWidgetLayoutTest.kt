package com.jarzeckil.widgets.claude

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaudeWidgetLayoutTest {
    private val buttons = ClaudeWidgetSettings.DEFAULT_BUTTONS

    @Test
    fun shortWidgetIsOneRowThatFitsAsManyButtonsAsWidthAllows() {
        // 5x1 cell strip: about 330 x 70 dp. Buttons are 54 dp squares with 6 dp gaps: 5 fit.
        val layout = ClaudeWidgetLayout.forSize(330f, 70f, buttons) as ClaudeWidgetLayout.Strip
        assertEquals(
            listOf(ClaudeAction.NEW_CHAT, ClaudeAction.VOICE, ClaudeAction.CAMERA, ClaudeAction.DICTATION, ClaudeAction.CODE),
            layout.actions,
        )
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
    fun wideAndTallWidgetsArePanels() {
        assertTrue(ClaudeWidgetLayout.forSize(330f, 150f, buttons) is ClaudeWidgetLayout.Panel)
        assertTrue(ClaudeWidgetLayout.forSize(330f, 250f, buttons) is ClaudeWidgetLayout.Panel)
    }
}
