package com.jarzeckil.widgets.claude

import org.junit.Assert.assertEquals
import org.junit.Test

/** Links below were checked on a phone against Claude 1.261211.19 (see docs/claude-widget.md). */
class ClaudeLaunchPlanTest {
    private fun firstTarget(action: ClaudeAction) = ClaudeLaunchPlan.plan(action).first()

    @Test
    fun newChatUsesTheHttpsLinkBecauseClaudeNewPutsNewInTheHost() {
        assertEquals(LaunchTarget.Link("https://claude.ai/new"), firstTarget(ClaudeAction.NEW_CHAT))
    }

    @Test
    fun chatsArtifactsAndCodeUseClaudeSchemeLinks() {
        assertEquals(LaunchTarget.Link("claude://chats"), firstTarget(ClaudeAction.CHATS))
        assertEquals(LaunchTarget.Link("claude://artifacts"), firstTarget(ClaudeAction.ARTIFACTS))
        assertEquals(LaunchTarget.Link("claude://code"), firstTarget(ClaudeAction.CODE))
    }

    @Test
    fun cameraTakesAPhotoAndSharesItBecauseClaudesCameraModeIsAppOnly() {
        assertEquals(LaunchTarget.CameraShare, firstTarget(ClaudeAction.CAMERA))
    }

    @Test
    fun everyPlanEndsByOpeningClaude() {
        ClaudeAction.entries.forEach { assertEquals(it.name, LaunchTarget.OpenApp, ClaudeLaunchPlan.plan(it).last()) }
    }

    @Test
    fun everyActionIsOfferedForTheButtons() {
        assertEquals(ClaudeAction.entries.toSet(), ClaudeAction.configurable.toSet())
    }
}
