package com.jarzeckil.widgets.claude

/**
 * Which arrangement the widget uses at a given size. One resizable widget covers the shapes
 * of Claude's own widget: a 1-row strip, a 2x2 grid, and a wide/tall panel with a top bar.
 */
sealed interface ClaudeWidgetLayout {
    /**
     * One row: logo, camera, then the configured buttons, as many as the width holds.
     * [heightDp] is the drawn height, capped like Claude's own strip and centered in a taller cell.
     */
    data class Strip(val actions: List<ClaudeAction>, val heightDp: Float, val paddingDp: Float) : ClaudeWidgetLayout {
        val sideDp: Float get() = (heightDp - 2 * paddingDp).coerceAtLeast(1f)
    }

    /** 2x2 grid: logo and camera on top, the first two other configured buttons below. */
    data class Grid(val top: List<ClaudeAction>, val bottom: List<ClaudeAction>) : ClaudeWidgetLayout

    /** "Ask Claude" bar with a camera button, then a row of the configured buttons not already on the bar. */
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
        const val STRIP_PADDING_SHARE = 0.137f

        /**
         * Claude's strip stays 83.5 dp tall however tall the cell is. Measured on a phone
         * screenshot at 2.625 px/dp: pill 219 px tall, logo 158 px, padding 30 px, gaps 21 px.
         * The whole pill (background included) is capped and centred in the cell, so the width
         * decides the button count.
         */
        const val STRIP_MAX_DRAWN_HEIGHT_DP = 83.5f

        /** A button is at least as wide as it is tall; extra width is shared out evenly. */
        const val STRIP_TILE_MIN_ASPECT = 1.0f

        /** Padding of the one-row strip, which scales with its height like the original. */
        fun stripPaddingDp(heightDp: Float): Float = (heightDp * STRIP_PADDING_SHARE).coerceIn(6f, 12f)

        /** Height of the "Ask Claude" bar, and of the top row of the 2x2 grid. */
        fun topRowDp(heightDp: Float): Float =
            minOf(TOP_ROW_MAX_DP, (heightDp - 2 * PADDING_DP - GAP_DP) * TOP_ROW_SHARE)

        fun forSize(widthDp: Float, heightDp: Float, buttons: List<ClaudeAction>): ClaudeWidgetLayout = when {
            heightDp < STRIP_MAX_HEIGHT_DP -> {
                val all = (listOf(ClaudeAction.NEW_CHAT, ClaudeAction.CAMERA) + buttons).distinct()
                val height = minOf(heightDp, STRIP_MAX_DRAWN_HEIGHT_DP)
                val padding = stripPaddingDp(height)
                val side = (height - 2 * padding).coerceAtLeast(1f)
                val room = widthDp - 2 * padding - side
                val tiles = (room / (side * STRIP_TILE_MIN_ASPECT + GAP_DP)).toInt().coerceAtLeast(0)
                Strip(all.take(1 + tiles), height, padding)
            }
            widthDp < PANEL_MIN_WIDTH_DP -> {
                val top = listOf(ClaudeAction.NEW_CHAT, ClaudeAction.CAMERA)
                Grid(top = top, bottom = buttons.filterNot { it in top }.distinct().take(2))
            }
            // The bar already opens a new chat and the camera; the row holds the other buttons.
            else -> Panel(buttons.filterNot { it == ClaudeAction.NEW_CHAT || it == ClaudeAction.CAMERA }.distinct())
        }
    }
}
