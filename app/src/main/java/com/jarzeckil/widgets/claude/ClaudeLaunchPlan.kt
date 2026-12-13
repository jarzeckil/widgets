package com.jarzeckil.widgets.claude

/**
 * What a widget button does in the Claude app. Only places another app can open are listed:
 * voice, dictation and the Projects list are reachable only from inside Claude (see
 * docs/claude-widget.md), so offering them would open a plain new chat.
 */
enum class ClaudeAction {
    NEW_CHAT, CAMERA, CHATS, ARTIFACTS, CODE;

    companion object {
        /** Options offered for the four configurable buttons. */
        val configurable: List<ClaudeAction> = listOf(CHATS, ARTIFACTS, CODE, CAMERA, NEW_CHAT)
    }
}

/** One way to open Claude. A plan is an ordered list; the launcher uses the first one Android can resolve. */
sealed interface LaunchTarget {
    /** `ACTION_VIEW` of a Claude link, restricted to the Claude package. */
    data class Link(val uri: String) : LaunchTarget

    /** Take a photo with the system camera, then share it to a new Claude chat. */
    data object CameraShare : LaunchTarget

    /** Claude's launcher activity, when nothing more specific works. */
    data object OpenApp : LaunchTarget
}

object ClaudeLaunchPlan {
    const val PACKAGE = "com.anthropic.claude"

    /**
     * Links checked on a phone against Claude 1.261211.19, cold and warm start. Claude's
     * exported link handler accepts them. Note `claude://new` does not work: "new" becomes the
     * host, so the new chat uses the https form.
     */
    const val LINK_NEW_CHAT = "https://claude.ai/new"
    const val LINK_CHATS = "claude://chats"
    const val LINK_ARTIFACTS = "claude://artifacts"

    /** Opens the list of Code sessions; `https://claude.ai/code` opens a new-session form instead. */
    const val LINK_CODE = "claude://code"

    fun plan(action: ClaudeAction): List<LaunchTarget> {
        val first: LaunchTarget = when (action) {
            ClaudeAction.NEW_CHAT -> LaunchTarget.Link(LINK_NEW_CHAT)
            ClaudeAction.CHATS -> LaunchTarget.Link(LINK_CHATS)
            ClaudeAction.ARTIFACTS -> LaunchTarget.Link(LINK_ARTIFACTS)
            ClaudeAction.CODE -> LaunchTarget.Link(LINK_CODE)
            // Claude's own camera mode is app-only; sharing a photo to Claude is public.
            ClaudeAction.CAMERA -> LaunchTarget.CameraShare
        }
        return listOf(first, LaunchTarget.OpenApp)
    }
}
