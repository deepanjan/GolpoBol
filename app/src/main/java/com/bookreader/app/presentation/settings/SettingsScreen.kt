package com.bookreader.app.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookreader.app.domain.model.AppTheme
import com.bookreader.app.domain.model.HighlightMode
import com.bookreader.app.domain.model.TtsProvider
import com.bookreader.app.domain.model.UserPreferences
import com.bookreader.app.presentation.theme.BookTheme
import com.bookreader.app.presentation.theme.BookTypography

/**
 * Reading preferences: page look, narration behaviour and highlighting.
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackPress: () -> Unit = {},
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(BookTheme.bookColors.paper)) {
        TopAppBar(
            title = {
                Text(
                    text = "Settings",
                    style = BookTypography.displaySmall,
                    color = BookTheme.bookColors.ink,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBackPress) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = BookTheme.bookColors.ink,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = BookTheme.bookColors.paperDark,
                titleContentColor = BookTheme.bookColors.ink,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                SettingsSection(title = "Reading", icon = Icons.Default.TextFields) {
                    ReadingSettings(preferences = preferences, viewModel = viewModel)
                }
            }
            item {
                SettingsSection(title = "Appearance", icon = Icons.Default.Palette) {
                    AppearanceSettings(preferences = preferences, viewModel = viewModel)
                }
            }
            item {
                SettingsSection(title = "Narration", icon = Icons.Default.VolumeUp) {
                    NarrationSettings(preferences = preferences, viewModel = viewModel)
                }
            }
            item {
                SettingsSection(title = "About", icon = Icons.Default.Info) {
                    AboutSettings()
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = BookTheme.bookColors.paperDark,
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BookTheme.bookColors.gold,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = BookTypography.labelLarge,
                    color = BookTheme.bookColors.ink,
                )
            }
            Box(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ReadingSettings(
    preferences: UserPreferences?,
    viewModel: SettingsViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LabeledSlider(
            label = "Font size",
            value = preferences?.fontSize ?: 18f,
            valueRange = 12f..32f,
            steps = 9,
            valueLabel = "${(preferences?.fontSize ?: 18f).toInt()} sp",
            onValueChange = viewModel::updateFontSize,
        )
        LabeledSlider(
            label = "Line spacing",
            value = preferences?.lineSpacing ?: 1.5f,
            valueRange = 1.0f..2.5f,
            steps = 5,
            valueLabel = "${"%.1f".format(preferences?.lineSpacing ?: 1.5f)}x",
            onValueChange = viewModel::updateLineSpacing,
        )
        LabeledSlider(
            label = "Page margins",
            value = preferences?.marginSize ?: 24f,
            valueRange = 8f..48f,
            steps = 9,
            valueLabel = "${(preferences?.marginSize ?: 24f).toInt()} dp",
            onValueChange = viewModel::updateMarginSize,
        )
    }
}

@Composable
private fun AppearanceSettings(
    preferences: UserPreferences?,
    viewModel: SettingsViewModel,
) {
    val currentTheme = preferences?.theme ?: AppTheme.SYSTEM

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Theme",
            style = BookTypography.labelMedium,
            color = BookTheme.bookColors.inkLight,
        )
        AppTheme.entries.forEach { theme ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.updateTheme(theme) }
                    .padding(vertical = 2.dp),
            ) {
                RadioButton(
                    selected = currentTheme == theme,
                    onClick = { viewModel.updateTheme(theme) },
                )
                Text(
                    text = theme.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = BookTypography.bodyMedium,
                    color = BookTheme.bookColors.ink,
                )
            }
        }

        Box(modifier = Modifier.height(8.dp))
        Text(
            text = "Highlight colour",
            style = BookTypography.labelMedium,
            color = BookTheme.bookColors.inkLight,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("#FFD700", "#FFB300", "#90CAF9", "#A5D6A7", "#EF9A9A").forEach { hex ->
                val color = runCatching { Color(android.graphics.Color.parseColor(hex)) }
                    .getOrDefault(BookTheme.bookColors.gold)
                val selected = preferences?.highlightColor == hex
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(color, CircleShape)
                        .border(
                            width = if (selected) 3.dp else 0.dp,
                            color = BookTheme.bookColors.ink,
                            shape = CircleShape,
                        )
                        .clickable { viewModel.updateHighlightColor(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = BookTheme.bookColors.ink,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NarrationSettings(
    preferences: UserPreferences?,
    viewModel: SettingsViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Voice",
            style = BookTypography.labelMedium,
            color = BookTheme.bookColors.inkLight,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VoiceChoice(
                label = "Phone voice",
                description = "Android speech engine",
                selected = (preferences?.preferredTtsProvider ?: TtsProvider.LOCAL_PIPER) ==
                    TtsProvider.LOCAL_ANDROID,
                onClick = { viewModel.updatePreferredTtsProvider(TtsProvider.LOCAL_ANDROID) },
            )
            VoiceChoice(
                label = "Neural voice",
                description = "Piper, on device",
                selected = (preferences?.preferredTtsProvider ?: TtsProvider.LOCAL_PIPER) ==
                    TtsProvider.LOCAL_PIPER,
                onClick = { viewModel.updatePreferredTtsProvider(TtsProvider.LOCAL_PIPER) },
            )
        }
        Text(
            text = "The neural voice is a small AI model inside the app - it stays on " +
                "the phone and never needs an internet connection.",
            style = BookTypography.bodySmall,
            color = BookTheme.bookColors.inkLight,
        )

        Box(modifier = Modifier.height(8.dp))
        ToggleRow(
            label = "Follow along automatically",
            checked = preferences?.autoScroll ?: true,
            onCheckedChange = viewModel::updateAutoScroll,
        )
        ToggleRow(
            label = "Keep narrating in the background",
            checked = preferences?.backgroundPlayback ?: true,
            onCheckedChange = viewModel::updateBackgroundPlayback,
        )
        ToggleRow(
            label = "Lock screen controls",
            checked = preferences?.lockScreenControls ?: true,
            onCheckedChange = viewModel::updateLockScreenControls,
        )
        ToggleRow(
            label = "Two page layout",
            checked = preferences?.twoPageMode ?: false,
            onCheckedChange = viewModel::updateTwoPageMode,
        )

        Box(modifier = Modifier.height(8.dp))
        Text(
            text = "Sleep timer",
            style = BookTypography.labelMedium,
            color = BookTheme.bookColors.inkLight,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 15, 30, 60).forEach { minutes ->
                val selected = (preferences?.sleepTimerMinutes ?: 0) == minutes
                Surface(
                    modifier = Modifier.clickable { viewModel.updateSleepTimer(minutes) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) {
                        BookTheme.bookColors.gold
                    } else {
                        BookTheme.bookColors.paper
                    },
                ) {
                    Text(
                        text = if (minutes == 0) "Off" else "$minutes m",
                        style = BookTypography.labelMedium,
                        color = BookTheme.bookColors.ink,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSettings() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Golpo Bol",
            style = BookTypography.bookTitle,
            color = BookTheme.bookColors.ink,
        )
        Text(
            text = "Version 1.0.0",
            style = BookTypography.bodySmall,
            color = BookTheme.bookColors.inkLight,
        )
        Text(
            text = "Every book is stored on this device and read aloud by the phone's own " +
                "speech engine — nothing is uploaded.",
            style = BookTypography.bodySmall,
            color = BookTheme.bookColors.inkLight,
        )
    }
}

/** One of the two narration voices. */
@Composable
private fun VoiceChoice(
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BookTheme.bookColors.gold else BookTheme.bookColors.paper,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = BookTypography.labelMedium,
                color = BookTheme.bookColors.ink,
            )
            Text(
                text = description,
                style = BookTypography.bodySmall,
                color = BookTheme.bookColors.inkLight,
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = BookTypography.bodyMedium,
                color = BookTheme.bookColors.ink,
            )
            Text(
                text = valueLabel,
                style = BookTypography.labelMedium,
                color = BookTheme.bookColors.gold,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = BookTypography.bodyMedium,
            color = BookTheme.bookColors.ink,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Box(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
