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

        /** Proportions measured on screenshots of Claude's own widget. */
        const val PADDING_DP = 12f
        const val GAP_DP = 8f
        const val TOP_ROW_MAX_DP = 58f
        const val TOP_ROW_SHARE = 0.4f
        const val STRIP_PADDING_SHARE = 0.15f
        const val STRIP_TILE_ASPECT = 1.05f

        /** Padding of the one-row strip, which scales with its height like the original. */
        fun stripPaddingDp(heightDp: Float): Float = (heightDp * STRIP_PADDING_SHARE).coerceIn(8f, 14f)

        /** Height of the "Ask Claude" bar, and of the top row of the 2x2 grid. */
        fun topRowDp(heightDp: Float): Float =
            minOf(TOP_ROW_MAX_DP, (heightDp - 2 * PADDING_DP - GAP_DP) * TOP_ROW_SHARE)

        fun forSize(widthDp: Float, heightDp: Float, buttons: List<ClaudeAction>): ClaudeWidgetLayout = when {
            heightDp < STRIP_MAX_HEIGHT_DP -> {
                val all = (listOf(ClaudeAction.NEW_CHAT, ClaudeAction.VOICE, ClaudeAction.CAMERA) + buttons).distinct()
                val padding = stripPaddingDp(heightDp)
                val side = (heightDp - 2 * padding).coerceAtLeast(1f)
                val room = widthDp - 2 * padding - side
                val tiles = (room / (side * STRIP_TILE_ASPECT + GAP_DP)).toInt().coerceAtLeast(0)
                Strip(all.take(1 + tiles))
            }
            widthDp < PANEL_MIN_WIDTH_DP -> Grid(
                top = listOf(ClaudeAction.NEW_CHAT, ClaudeAction.VOICE),
                bottom = buttons.take(2),
            )
            else -> Panel(buttons)
        }
    }
}
