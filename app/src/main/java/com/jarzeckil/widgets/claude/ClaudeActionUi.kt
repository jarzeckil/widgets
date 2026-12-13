package com.jarzeckil.widgets.claude

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.jarzeckil.widgets.R

val ClaudeAction.labelRes: Int
    @StringRes get() = when (this) {
        ClaudeAction.NEW_CHAT -> R.string.action_new_chat
        ClaudeAction.CAMERA -> R.string.action_camera
        ClaudeAction.CODE -> R.string.action_code
        ClaudeAction.CHATS -> R.string.action_chats
        ClaudeAction.ARTIFACTS -> R.string.action_artifacts
    }

val ClaudeAction.iconRes: Int
    @DrawableRes get() = when (this) {
        ClaudeAction.NEW_CHAT -> R.drawable.ic_claude_spark
        ClaudeAction.CAMERA -> R.drawable.ic_camera
        ClaudeAction.CODE -> R.drawable.ic_code
        ClaudeAction.CHATS -> R.drawable.ic_chats
        ClaudeAction.ARTIFACTS -> R.drawable.ic_artifacts
    }
