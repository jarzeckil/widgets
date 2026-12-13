package com.jarzeckil.widgets.claude

import org.junit.Assert.assertEquals
import org.junit.Test

class ClaudeLaunchPlanTest {
    @Test
    fun voiceUsesBellModeFromAnAppIntent() {
        assertEquals(
            listOf(LaunchTarget.ChatMode("BELL_MODE", "APP_INTENT"), LaunchTarget.OpenApp),
            ClaudeLaunchPlan.plan(ClaudeAction.VOICE, emptySet()),
        )
    }

    @Test
    fun dictationPrefersDiscoveredModeOverPlainNewChat() {
        val plan = ClaudeLaunchPlan.plan(ClaudeAction.DICTATION, setOf("DEFAULT", "BELL_MODE", "DICTATION"))
        assertEquals(LaunchTarget.ChatMode("DICTATION"), plan.first())
    }

    @Test
    fun dictationFallsBackToNewChatWhenClaudeHasNoDictationMode() {
        assertEquals(
            listOf(LaunchTarget.ChatMode("DEFAULT"), LaunchTarget.OpenApp),
            ClaudeLaunchPlan.plan(ClaudeAction.DICTATION, setOf("DEFAULT", "BELL_MODE")),
        )
    }

    @Test
    fun cameraFallsBackToSystemCameraShare() {
        assertEquals(
            listOf(LaunchTarget.CameraShare, LaunchTarget.OpenApp),
            ClaudeLaunchPlan.plan(ClaudeAction.CAMERA, setOf("DEFAULT")),
        )
        assertEquals(
            LaunchTarget.ChatMode("CAMERA"),
            ClaudeLaunchPlan.plan(ClaudeAction.CAMERA, setOf("CAMERA")).first(),
        )
    }

    @Test
    fun chatsUsesDiscoveredChatListMode() {
        assertEquals(
            LaunchTarget.ChatMode("CHAT_LIST"),
            ClaudeLaunchPlan.plan(ClaudeAction.CHATS, setOf("DEFAULT", "CHAT_LIST")).first(),
        )
    }

    @Test
    fun codeUsesDocumentedLink() {
        assertEquals(LaunchTarget.Link("claude://code"), ClaudeLaunchPlan.plan(ClaudeAction.CODE, emptySet()).first())
    }

    @Test
    fun everyPlanEndsWithOpeningClaude() {
        ClaudeAction.entries.forEach { action ->
            assertEquals(LaunchTarget.OpenApp, ClaudeLaunchPlan.plan(action, emptySet()).last())
        }
    }

    @Test
    fun keepsOnlyEnumLikeNames() {
        assertEquals(
            setOf("BELL_MODE", "DEFAULT"),
            ClaudeLaunchPlan.modeLikeConstants(setOf("BELL_MODE", "DEFAULT", "com.anthropic.x", "Mixed", "AB")),
        )
    }
}
