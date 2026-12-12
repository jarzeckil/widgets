package com.jarzeckil.widgets.claude

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.jarzeckil.widgets.R
import kotlinx.coroutines.flow.first

class ClaudeWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = ClaudeWidgetSettingsStore(context)
        val initial = store.settings.first()
        // Warm the launch-plan cache so the first tap does not wait for the APK scan.
        ClaudeProbe.get(context)
        provideContent {
            val settings by store.settings.collectAsState(initial)
            GlanceTheme { ClaudeWidgetContent(settings) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { GlanceTheme { ClaudeWidgetContent(ClaudeWidgetSettings()) } }
    }

    companion object {
        suspend fun refresh(context: Context) = ClaudeWidget().updateAll(context)
    }
}

class ClaudeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClaudeWidget()
}

private val PADDING = ClaudeWidgetLayout.PADDING_DP.dp
private val GAP = ClaudeWidgetLayout.GAP_DP.dp

@Composable
private fun ClaudeWidgetContent(settings: ClaudeWidgetSettings) {
    val size = LocalSize.current
    val layout = ClaudeWidgetLayout.forSize(size.width.value, size.height.value, settings.buttons)
    val buttonCorner = settings.buttonCornerDp.dp
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(settings.widgetCornerDp.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .padding(PADDING),
    ) {
        when (layout) {
            is ClaudeWidgetLayout.Strip -> Row(GlanceModifier.fillMaxSize()) {
                layout.actions.forEachIndexed { index, action ->
                    if (index > 0) Spacer(GlanceModifier.width(GAP))
                    Tile(action, settings, buttonCorner, showLabel = false, modifier = GlanceModifier.defaultWeight().fillMaxHeight())
                }
            }
            is ClaudeWidgetLayout.Grid -> Column(GlanceModifier.fillMaxSize()) {
                val tileHeight = (size.height - PADDING * 2 - GAP) / 2
                listOf(layout.top, layout.bottom).forEachIndexed { rowIndex, row ->
                    if (rowIndex > 0) Spacer(GlanceModifier.height(GAP))
                    Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                        row.forEachIndexed { index, action ->
                            if (index > 0) Spacer(GlanceModifier.width(GAP))
                            Tile(
                                action, settings, buttonCorner,
                                showLabel = rowIndex == 1 && tileHeight >= 64.dp,
                                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                            )
                        }
                    }
                }
            }
            is ClaudeWidgetLayout.Panel -> Column(GlanceModifier.fillMaxSize()) {
                val barHeight = minOf(64.dp, (size.height - PADDING * 2 - GAP) * 0.45f)
                AskBar(settings, buttonCorner, barHeight)
                Spacer(GlanceModifier.height(GAP))
                Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    layout.buttons.forEachIndexed { index, action ->
                        if (index > 0) Spacer(GlanceModifier.width(GAP))
                        Tile(action, settings, buttonCorner, showLabel = true, modifier = GlanceModifier.defaultWeight().fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun AskBar(settings: ClaudeWidgetSettings, corner: Dp, height: Dp) {
    val context = androidx.glance.LocalContext.current
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(height)
            .cornerRadius(corner)
            .background(GlanceTheme.colors.secondaryContainer)
            .clickable(actionStartActivity(ClaudeLaunchActivity.intent(context, ClaudeAction.NEW_CHAT)))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Logo(settings, 26.dp)
        Spacer(GlanceModifier.width(10.dp))
        Text(
            text = context.getString(R.string.ask_claude),
            style = TextStyle(
                color = GlanceTheme.colors.onSecondaryContainer,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        listOf(ClaudeAction.CAMERA, ClaudeAction.VOICE).forEach { action ->
            Box(
                modifier = GlanceModifier
                    .size(height)
                    .cornerRadius(height / 2)
                    .clickable(actionStartActivity(ClaudeLaunchActivity.intent(context, action))),
                contentAlignment = Alignment.Center,
            ) {
                ActionIcon(action, 24.dp)
            }
        }
    }
}

@Composable
private fun Tile(
    action: ClaudeAction,
    settings: ClaudeWidgetSettings,
    corner: Dp,
    showLabel: Boolean,
    modifier: GlanceModifier,
) {
    val context = androidx.glance.LocalContext.current
    val isLogo = action == ClaudeAction.NEW_CHAT
    Box(
        modifier = modifier
            .cornerRadius(corner)
            .background(if (isLogo) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.secondaryContainer)
            .clickable(actionStartActivity(ClaudeLaunchActivity.intent(context, action))),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (isLogo) Logo(settings, 30.dp) else ActionIcon(action, 26.dp)
            if (showLabel) {
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = context.getString(action.labelRes),
                    style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 13.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun Logo(settings: ClaudeWidgetSettings, size: Dp) {
    Image(
        provider = ImageProvider(R.drawable.ic_claude_spark),
        contentDescription = androidx.glance.LocalContext.current.getString(R.string.action_new_chat),
        modifier = GlanceModifier.size(size),
        colorFilter = if (settings.brandLogo) null else ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
    )
}

@Composable
private fun ActionIcon(action: ClaudeAction, size: Dp) {
    Image(
        provider = ImageProvider(action.iconRes),
        contentDescription = androidx.glance.LocalContext.current.getString(action.labelRes),
        modifier = GlanceModifier.size(size),
        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
    )
}
