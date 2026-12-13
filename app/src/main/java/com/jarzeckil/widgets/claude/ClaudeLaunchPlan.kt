package com.jarzeckil.widgets.claude

/** What a widget button does in the Claude app. */
enum class ClaudeAction {
    NEW_CHAT, VOICE, CAMERA, DICTATION, CODE, CHATS, ARTIFACTS, PROJECTS;

    companion object {
        /** Options offered for the four configurable buttons. */
        val configurable: List<ClaudeAction> = listOf(DICTATION, CODE, CHATS, ARTIFACTS, PROJECTS, CAMERA, VOICE, NEW_CHAT)
    }
}

/** One way to open Claude. A plan is an ordered list; the launcher uses the first one Android can resolve. */
sealed interface LaunchTarget {
    /** Explicit intent to Claude's MainActivity with `START_CHAT_MODE` (how Claude's own entry points start chats). */
    data class ChatMode(val mode: String, val voiceEntrySource: String? = null) : LaunchTarget

    /** `ACTION_VIEW` of a Claude link, restricted to the Claude package. */
    data class Link(val uri: String) : LaunchTarget

    /** Take a photo with the system camera, then share it to a new Claude chat. */
    data object CameraShare : LaunchTarget

    /** Claude's launcher activity, when nothing more specific works. */
    data object OpenApp : LaunchTarget
}

object ClaudeLaunchPlan {
    const val PACKAGE = "com.anthropic.claude"
    const val MAIN_ACTIVITY = "com.anthropic.claude.mainactivity.MainActivity"
    const val EXTRA_START_CHAT_MODE = "com.anthropic.claude.intent.extra.START_CHAT_MODE"
    const val EXTRA_VOICE_ENTRY_SOURCE = "com.anthropic.claude.intent.extra.START_CHAT_VOICE_ENTRY_SOURCE"

    /**
     * Intent action Claude's router uses for start modes (seen in a decompiled copy of Claude's
     * IntentRouter). Sent only when the installed Claude defines it: with ACTION_MAIN, as in the
     * first version, Claude ignored the mode and opened a plain new chat.
     */
    const val ACTION_START_CHAT = "com.anthropic.claude.intent.action.START_CHAT"

    /** Known values, seen in third-party apps that launch Claude (see README, "How buttons open Claude"). */
    const val MODE_DEFAULT = "DEFAULT"
    const val MODE_VOICE = "BELL_MODE"
    const val VOICE_SOURCE_APP_INTENT = "APP_INTENT"

    /**
     * Builds the ordered launch plan for [action].
     *
     * [modes] are the `START_CHAT_MODE` values found in the installed Claude app by
     * [ClaudeProbe]; empty when the probe has not run or found nothing.
     */
    fun plan(action: ClaudeAction, modes: Set<String>): List<LaunchTarget> {
        fun modeMatching(vararg needles: String): LaunchTarget.ChatMode? =
            modes.sorted()
                .firstOrNull { mode -> needles.any { mode.contains(it) } }
                ?.let { LaunchTarget.ChatMode(it) }

        val targets: List<LaunchTarget?> = when (action) {
            ClaudeAction.NEW_CHAT -> listOf(
                LaunchTarget.ChatMode(MODE_DEFAULT),
                LaunchTarget.Link("claude://claude.ai/new"),
            )
            ClaudeAction.VOICE -> listOf(
                LaunchTarget.ChatMode(MODE_VOICE, VOICE_SOURCE_APP_INTENT),
            )
            ClaudeAction.DICTATION -> listOf(
                modeMatching("DICTAT"),
                LaunchTarget.ChatMode(MODE_DEFAULT),
            )
            ClaudeAction.CAMERA -> listOf(
                modeMatching("CAMERA", "PHOTO"),
                LaunchTarget.CameraShare,
            )
            ClaudeAction.CHATS -> listOf(
                modeMatching("CHAT_LIST", "CHATS", "RECENT", "HISTORY"),
                LaunchTarget.Link("claude://claude.ai/recents"),
            )
            ClaudeAction.CODE -> listOf(
                LaunchTarget.Link("claude://code"),
                LaunchTarget.Link("https://claude.ai/code"),
            )
            ClaudeAction.ARTIFACTS -> listOf(
                modeMatching("ARTIFACT"),
                LaunchTarget.Link("https://claude.ai/artifacts"),
                LaunchTarget.Link("claude://claude.ai/artifacts"),
            )
            ClaudeAction.PROJECTS -> listOf(
                modeMatching("PROJECT"),
                LaunchTarget.Link("https://claude.ai/projects"),
                // Claude's link docs: a project link without a valid id opens the projects list.
                LaunchTarget.Link("claude://claude.ai/project"),
            )
        }
        return targets.filterNotNull() + LaunchTarget.OpenApp
    }

    /** Keeps only names that look like enum constants; drops unrelated constants found next to them. */
    fun modeLikeConstants(strings: Set<String>): Set<String> =
        strings.filter { MODE_NAME.matches(it) }.toSet()

    private val MODE_NAME = Regex("[A-Z][A-Z0-9_]{2,40}")
}
