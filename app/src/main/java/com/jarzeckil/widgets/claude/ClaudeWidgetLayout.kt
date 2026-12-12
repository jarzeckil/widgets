package com.jarzeckil.widgets.claude

/**
 * Which arrangement the widget uses at a given size. One resizable widget covers the shapes
 * of Claude's own widget: a 1-row strip, a 2x2 grid, and a wide/tall panel with a top bar.
 */
sealed interface ClaudeWidgetLayout {
    /** One row of square buttons: logo, voice, camera, then the configured buttons. */
    data class Strip(val actions: List<ClaudeAction>) : ClaudeWidgetLayout

    /** 2x2 grid: logo and voice on top, the first two configured buttons below. */
    data class Grid(val top: List<ClaudeAction>, val bottom: List<ClaudeAction>) : ClaudeWidgetLayout

    /** "Ask Claude" bar with camera and voice, then a row of the four configured buttons. */
    data class Panel(val buttons: List<ClaudeAction>) : ClaudeWidgetLayout

    companion object {
        /** Below this height there is room for one row only. */
        const val STRIP_MAX_HEIGHT_DP = 100f

        /** From this width the "Ask Claude" bar and four buttons fit side by side. */
        const val PANEL_MIN_WIDTH_DP = 230f

        const val PADDING_DP = 8f
        const val GAP_DP = 6f

        fun forSize(widthDp: Float, heightDp: Float, buttons: List<ClaudeAction>): ClaudeWidgetLayout = when {
            heightDp < STRIP_MAX_HEIGHT_DP -> {
                val all = listOf(ClaudeAction.NEW_CHAT, ClaudeAction.VOICE, ClaudeAction.CAMERA) + buttons
                val side = (heightDp - 2 * PADDING_DP).coerceAtLeast(1f)
                val fit = ((widthDp - 2 * PADDING_DP + GAP_DP) / (side + GAP_DP)).toInt()
                Strip(all.distinct().take(fit.coerceIn(1, all.size)))
            }
            widthDp < PANEL_MIN_WIDTH_DP -> Grid(
                top = listOf(ClaudeAction.NEW_CHAT, ClaudeAction.VOICE),
                bottom = buttons.take(2),
            )
            else -> Panel(buttons)
        }
    }
}
