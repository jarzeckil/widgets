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
import androidx.glance.LocalContext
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

class ClaudeWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = ClaudeWidgetSettingsStore(context)
        val initial = store.settings.first()
        // Warm the launch-plan cache so the first tap does not wait for the APK scan.
        ClaudeProbe.get(context)
        val logo = withContext(Dispatchers.IO) { ClaudeLogo.load(context) }
        provideContent {
            val settings by store.settings.collectAsState(initial)
            CompositionLocalProvider(LocalLogo provides logo) {
                GlanceTheme { ClaudeWidgetContent(settings) }
            }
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

/** Claude's logo read from the installed Claude app, or `null` to show our own spark. */
private val LocalLogo = staticCompositionLocalOf<Bitmap?> { null }

private val PADDING = ClaudeWidgetLayout.PADDING_DP.dp
private val GAP = ClaudeWidgetLayout.GAP_DP.dp
private val ICON = 20.dp
private val LABEL = 12.sp

/** Colors close to Claude's widget (dark panel, lighter tiles, light voice button), from the wallpaper. */
private object WidgetColors {
    val panel @Composable get() = GlanceTheme.colors.widgetBackground
    val tile @Composable get() = GlanceTheme.colors.surfaceVariant
    val content @Composable get() = GlanceTheme.colors.onSurface
    val accent @Composable get() = GlanceTheme.colors.inverseSurface
    val onAccent @Composable get() = GlanceTheme.colors.inverseOnSurface
}

@Composable
private fun ClaudeWidgetContent(settings: ClaudeWidgetSettings) {
    val size = LocalSize.current
    val layout = ClaudeWidgetLayout.forSize(size.width.value, size.height.value, settings.buttons)
    val round = settings.roundShapes
    val buttonCorner = settings.buttonCornerDp.dp
    when (layout) {
        is ClaudeWidgetLayout.Strip -> {
            val height = layout.heightDp.dp
            val side = layout.sideDp.dp
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(height)
                        .cornerRadius(if (round) height / 2 else settings.widgetCornerDp.dp)
                        .background(WidgetColors.panel)
                        .padding(layout.paddingDp.dp),
                ) {
                    Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        layout.actions.forEachIndexed { index, action ->
                            if (index > 0) Spacer(GlanceModifier.width(GAP))
                            if (action == ClaudeAction.NEW_CHAT) {
                                LogoButton(settings, GlanceModifier.size(side), if (round) side / 2 else buttonCorner)
                            } else {
                                Tile(action, buttonCorner, showLabel = false, GlanceModifier.defaultWeight().height(side))
                            }
                        }
                    }
                }
            }
        }
        is ClaudeWidgetLayout.Grid -> Panel(settings.widgetCornerDp.dp, PADDING) {
            val top = ClaudeWidgetLayout.topRowDp(size.height.value).dp
            val bottomHeight = size.height - PADDING * 2 - GAP - top
            Column(GlanceModifier.fillMaxSize()) {
                Row(GlanceModifier.fillMaxWidth().height(top)) {
                    Box(GlanceModifier.defaultWeight().fillMaxHeight(), contentAlignment = Alignment.Center) {
                        if (round) {
                            LogoButton(settings, GlanceModifier.size(top), top / 2)
                        } else {
                            LogoButton(settings, GlanceModifier.fillMaxSize(), buttonCorner)
                        }
                    }
                    Spacer(GlanceModifier.width(GAP))
                    Tile(ClaudeAction.VOICE, buttonCorner, showLabel = false, GlanceModifier.defaultWeight().fillMaxHeight())
                }
                Spacer(GlanceModifier.height(GAP))
                Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    layout.bottom.forEachIndexed { index, action ->
                        if (index > 0) Spacer(GlanceModifier.width(GAP))
                        Tile(action, buttonCorner, showLabel = bottomHeight >= 64.dp, GlanceModifier.defaultWeight().fillMaxHeight())
                    }
                }
            }
        }
        is ClaudeWidgetLayout.Panel -> Panel(settings.widgetCornerDp.dp, PADDING) {
            val top = ClaudeWidgetLayout.topRowDp(size.height.value).dp
            val tileHeight = size.height - PADDING * 2 - GAP - top
            Column(GlanceModifier.fillMaxSize()) {
                AskBar(settings, if (round) top / 2 else buttonCorner, top)
                Spacer(GlanceModifier.height(GAP))
                Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    layout.buttons.forEachIndexed { index, action ->
                        if (index > 0) Spacer(GlanceModifier.width(GAP))
                        Tile(action, buttonCorner, showLabel = tileHeight >= 64.dp, GlanceModifier.defaultWeight().fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun Panel(corner: Dp, padding: Dp, content: @Composable () -> Unit) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(corner)
            .background(WidgetColors.panel)
            .padding(padding),
    ) { content() }
}

private fun openAction(context: Context, action: ClaudeAction) =
    actionStartActivity(ClaudeLaunchActivity.intent(context, action))

@Composable
private fun AskBar(settings: ClaudeWidgetSettings, corner: Dp, height: Dp) {
    val context = LocalContext.current
    val voiceSize = height * 0.66f
    val inset = (height - voiceSize) / 2
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(height)
            .cornerRadius(corner)
            .background(WidgetColors.tile)
            .clickable(openAction(context, ClaudeAction.NEW_CHAT))
            .padding(start = 16.dp, end = inset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Logo(settings, 22.dp)
        Spacer(GlanceModifier.width(12.dp))
        Text(
            text = context.getString(R.string.ask_claude),
            style = TextStyle(color = WidgetColors.content, fontSize = 16.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        Box(
            modifier = GlanceModifier.size(voiceSize).cornerRadius(voiceSize / 2).clickable(openAction(context, ClaudeAction.CAMERA)),
            contentAlignment = Alignment.Center,
        ) { ActionIcon(ClaudeAction.CAMERA, ICON) }
        Spacer(GlanceModifier.width(6.dp))
        Box(
            modifier = GlanceModifier
                .size(voiceSize)
                .cornerRadius(if (settings.roundShapes) voiceSize / 2 else minOf(corner, voiceSize / 2))
                .background(WidgetColors.accent)
                .clickable(openAction(context, ClaudeAction.VOICE)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(ClaudeAction.VOICE.iconRes),
                contentDescription = context.getString(ClaudeAction.VOICE.labelRes),
                modifier = GlanceModifier.size(ICON),
                colorFilter = ColorFilter.tint(WidgetColors.onAccent),
            )
        }
    }
}

@Composable
private fun LogoButton(settings: ClaudeWidgetSettings, modifier: GlanceModifier, corner: Dp) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .cornerRadius(corner)
            .background(WidgetColors.tile)
            .clickable(openAction(context, ClaudeAction.NEW_CHAT)),
        contentAlignment = Alignment.Center,
    ) { Logo(settings, 28.dp) }
}

@Composable
private fun Tile(action: ClaudeAction, corner: Dp, showLabel: Boolean, modifier: GlanceModifier) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .cornerRadius(corner)
            .background(WidgetColors.tile)
            .clickable(openAction(context, action)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ActionIcon(action, ICON)
            if (showLabel) {
                Spacer(GlanceModifier.height(8.dp))
                Text(
                    text = context.getString(action.labelRes),
                    style = TextStyle(color = WidgetColors.content, fontSize = LABEL),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun Logo(settings: ClaudeWidgetSettings, size: Dp) {
    // Logo from the installed Claude app; our own spark when Claude is missing or unreadable.
    val logo = LocalLogo.current
    Image(
        provider = if (logo != null) ImageProvider(logo) else ImageProvider(R.drawable.ic_claude_spark),
        contentDescription = LocalContext.current.getString(R.string.action_new_chat),
        modifier = GlanceModifier.size(size),
        colorFilter = if (settings.brandLogo) null else ColorFilter.tint(GlanceTheme.colors.primary),
    )
}

@Composable
private fun ActionIcon(action: ClaudeAction, size: Dp) {
    Image(
        provider = ImageProvider(action.iconRes),
        contentDescription = LocalContext.current.getString(action.labelRes),
        modifier = GlanceModifier.size(size),
        colorFilter = ColorFilter.tint(WidgetColors.content),
    )
}
