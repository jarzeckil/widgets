package com.jarzeckil.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jarzeckil.widgets.claude.ClaudeAction
import com.jarzeckil.widgets.claude.ClaudeInfo
import com.jarzeckil.widgets.claude.ClaudeLaunchActivity
import com.jarzeckil.widgets.claude.ClaudeLaunchPlan
import com.jarzeckil.widgets.claude.ClaudeLauncher
import com.jarzeckil.widgets.claude.ClaudeProbe
import com.jarzeckil.widgets.claude.ClaudeWidget
import com.jarzeckil.widgets.claude.ClaudeWidgetSettings
import com.jarzeckil.widgets.claude.ClaudeWidgetSettingsStore
import com.jarzeckil.widgets.claude.iconRes
import com.jarzeckil.widgets.claude.labelRes
import com.jarzeckil.widgets.ui.WidgetsTheme
import kotlinx.coroutines.launch

/** Home of the app: settings for each widget. Also the configure screen of the Claude widget. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val configuring = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        if (configuring) {
            // Placing the widget succeeds even if the user leaves with Back.
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        }
        setContent {
            WidgetsTheme {
                SettingsScreen(onDone = if (configuring) ({ finish() }) else null)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(onDone: (() -> Unit)?) {
    val context = LocalContext.current
    val store = remember { ClaudeWidgetSettingsStore(context) }
    val settings by store.settings.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    fun save(block: suspend ClaudeWidgetSettingsStore.() -> Unit) {
        scope.launch {
            store.block()
            ClaudeWidget.refresh(context)
        }
    }

    Scaffold(
        topBar = { LargeTopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        bottomBar = {
            if (onDone != null) {
                Button(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(stringResource(R.string.settings_done))
                }
            }
        },
    ) { padding ->
        val current = settings ?: return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.settings_claude_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.add_widget_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            current.buttons.forEachIndexed { index, action ->
                ActionDropdown(
                    label = stringResource(R.string.settings_button_n, index + 1),
                    selected = action,
                    onSelect = { save { setButton(index, it) } },
                )
            }
            Text(
                stringResource(R.string.settings_buttons_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_brand_logo), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.settings_brand_logo_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = current.brandLogo, onCheckedChange = { save { setBrandLogo(it) } })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_round_shapes), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.settings_round_shapes_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = current.roundShapes, onCheckedChange = { save { setRoundShapes(it) } })
                }
                CornerSlider(
                    label = stringResource(R.string.settings_widget_corners),
                    value = current.widgetCornerDp,
                    max = ClaudeWidgetSettings.MAX_WIDGET_CORNER_DP,
                    onChange = { save { setWidgetCorner(it) } },
                )
                CornerSlider(
                    label = stringResource(R.string.settings_button_corners),
                    value = current.buttonCornerDp,
                    max = ClaudeWidgetSettings.MAX_BUTTON_CORNER_DP,
                    onChange = { save { setButtonCorner(it) } },
                )
            }
            Diagnostics(context)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionDropdown(label: String, selected: ClaudeAction, onSelect: (ClaudeAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = stringResource(selected.labelRes),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = { Icon(painterResource(selected.iconRes), contentDescription = null, Modifier.size(24.dp)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ClaudeAction.configurable.forEach { action ->
                DropdownMenuItem(
                    text = { Text(stringResource(action.labelRes)) },
                    leadingIcon = { Icon(painterResource(action.iconRes), contentDescription = null, Modifier.size(24.dp)) },
                    onClick = {
                        expanded = false
                        onSelect(action)
                    },
                )
            }
        }
    }
}

@Composable
private fun CornerSlider(label: String, value: Int, max: Int, onChange: (Int) -> Unit) {
    // Local state while dragging; saved once the finger lifts, so the widget redraws once.
    var dragging by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column {
        Row {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.settings_dp, dragging.toInt()), style = MaterialTheme.typography.bodyMedium)
        }
        Slider(
            value = dragging,
            onValueChange = { dragging = it },
            onValueChangeFinished = { onChange(dragging.toInt()) },
            valueRange = 0f..max.toFloat(),
            steps = max - 1,
        )
    }
}

@Composable
private fun Diagnostics(context: Context) {
    var info by remember { mutableStateOf<ClaudeInfo?>(ClaudeProbe.cached(context)) }
    LaunchedEffect(Unit) { info = ClaudeProbe.get(context) }
    Text(stringResource(R.string.diagnostics_title), style = MaterialTheme.typography.titleMedium)
    SettingsCard {
        val current = info
        when {
            current == null -> Text(stringResource(R.string.diagnostics_scanning))
            !current.installed -> Text(stringResource(R.string.diagnostics_not_installed))
            else -> {
                Text(stringResource(R.string.diagnostics_claude_version, current.versionName.orEmpty()))
                Text(
                    stringResource(
                        R.string.diagnostics_modes,
                        current.modes.sorted().joinToString().ifEmpty { stringResource(R.string.diagnostics_none) },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ClaudeAction.entries.forEach { action ->
                    val target = ClaudeLauncher.choose(context, ClaudeLaunchPlan.plan(action, current.modes), current)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(action.labelRes), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                ClaudeLauncher.describe(target),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { context.startActivity(ClaudeLaunchActivity.intent(context, action)) }) {
                            Text(stringResource(R.string.diagnostics_test))
                        }
                    }
                }
            }
        }
    }
}
