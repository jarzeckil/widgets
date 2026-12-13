package com.jarzeckil.widgets.claude

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.jarzeckil.widgets.R

val ClaudeAction.labelRes: Int
    @StringRes get() = when (this) {
        ClaudeAction.NEW_CHAT -> R.string.action_new_chat
        ClaudeAction.VOICE -> R.string.action_voice
        ClaudeAction.CAMERA -> R.string.action_camera
        ClaudeAction.DICTATION -> R.string.action_dictation
        ClaudeAction.CODE -> R.string.action_code
        ClaudeAction.CHATS -> R.string.action_chats
        ClaudeAction.ARTIFACTS -> R.string.action_artifacts
        ClaudeAction.PROJECTS -> R.string.action_projects
    }

val ClaudeAction.iconRes: Int
    @DrawableRes get() = when (this) {
        ClaudeAction.NEW_CHAT -> R.drawable.ic_claude_spark
        ClaudeAction.VOICE -> R.drawable.ic_voice
        ClaudeAction.CAMERA -> R.drawable.ic_camera
        ClaudeAction.DICTATION -> R.drawable.ic_mic
        ClaudeAction.CODE -> R.drawable.ic_code
        ClaudeAction.CHATS -> R.drawable.ic_chats
        ClaudeAction.ARTIFACTS -> R.drawable.ic_artifacts
        ClaudeAction.PROJECTS -> R.drawable.ic_projects
    }
