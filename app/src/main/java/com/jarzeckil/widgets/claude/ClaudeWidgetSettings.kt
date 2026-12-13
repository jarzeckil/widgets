package com.jarzeckil.widgets.claude

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Settings shared by every Claude widget on the home screen. */
data class ClaudeWidgetSettings(
    /** The four configurable buttons, in order. */
    val buttons: List<ClaudeAction> = DEFAULT_BUTTONS,
    /** Corner radius of the widget background, in dp. */
    val widgetCornerDp: Int = 28,
    /** Corner radius of each button, in dp. 15 matches Claude's widget (about 39 px at 2.625 px/dp). */
    val buttonCornerDp: Int = 15,
    /** Show the Claude logo in its own color instead of the wallpaper-based accent. */
    val brandLogo: Boolean = true,
    /**
     * Round shapes like Claude's own widget: circular logo button, pill-shaped "Ask Claude" bar
     * and one-row strip, round camera button. Off: they use the corner radii above.
     */
    val roundShapes: Boolean = true,
) {
    companion object {
        val DEFAULT_BUTTONS = listOf(ClaudeAction.CHATS, ClaudeAction.ARTIFACTS, ClaudeAction.CODE, ClaudeAction.CAMERA)
        const val MAX_WIDGET_CORNER_DP = 40
        const val MAX_BUTTON_CORNER_DP = 32
    }
}

private val Context.claudeWidgetStore by preferencesDataStore(name = "claude_widget")

class ClaudeWidgetSettingsStore(private val context: Context) {
    private val buttonKeys = List(4) { stringPreferencesKey("button_${it + 1}") }
    private val widgetCornerKey = intPreferencesKey("widget_corner_dp")
    private val buttonCornerKey = intPreferencesKey("button_corner_dp")
    private val brandLogoKey = booleanPreferencesKey("brand_logo")
    private val roundShapesKey = booleanPreferencesKey("round_shapes")

    val settings: Flow<ClaudeWidgetSettings> = context.claudeWidgetStore.data.map(::read)

    private fun read(prefs: Preferences): ClaudeWidgetSettings {
        val defaults = ClaudeWidgetSettings()
        return ClaudeWidgetSettings(
            buttons = buttonKeys.mapIndexed { index, key ->
                prefs[key]?.let { name -> ClaudeAction.entries.firstOrNull { it.name == name } }
                    ?: defaults.buttons[index]
            },
            widgetCornerDp = (prefs[widgetCornerKey] ?: defaults.widgetCornerDp)
                .coerceIn(0, ClaudeWidgetSettings.MAX_WIDGET_CORNER_DP),
            buttonCornerDp = (prefs[buttonCornerKey] ?: defaults.buttonCornerDp)
                .coerceIn(0, ClaudeWidgetSettings.MAX_BUTTON_CORNER_DP),
            brandLogo = prefs[brandLogoKey] ?: defaults.brandLogo,
            roundShapes = prefs[roundShapesKey] ?: defaults.roundShapes,
        )
    }

    suspend fun setButton(index: Int, action: ClaudeAction) {
        context.claudeWidgetStore.edit { it[buttonKeys[index]] = action.name }
    }

    suspend fun setWidgetCorner(dp: Int) {
        context.claudeWidgetStore.edit { it[widgetCornerKey] = dp }
    }

    suspend fun setButtonCorner(dp: Int) {
        context.claudeWidgetStore.edit { it[buttonCornerKey] = dp }
    }

    suspend fun setRoundShapes(enabled: Boolean) {
        context.claudeWidgetStore.edit { it[roundShapesKey] = enabled }
    }

    suspend fun setBrandLogo(enabled: Boolean) {
        context.claudeWidgetStore.edit { it[brandLogoKey] = enabled }
    }
}
