package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import com.example.data.network.PopupGuard
import com.example.ui.components.rememberIsAndroidTv
import com.example.ui.components.tvFocusHighlight

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSavePortalUrl: (String) -> Unit,
    onPopupShieldChange: (Boolean) -> Unit,
    onStrictDomainLockChange: (Boolean) -> Unit,
    onAutoLandscapeChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var urlInput by rememberSaveable { mutableStateOf(settings.portalUrl) }
    var urlError by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(settings.portalUrl) {
        urlInput = settings.portalUrl
    }

    val isTv = rememberIsAndroidTv()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(
                horizontal = if (isTv) 28.dp else 16.dp,
                vertical = if (isTv) 22.dp else 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        item(key = "header") {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // Source Portal URL Card
        item(key = "source_card") {
            SettingsCard(
                title = stringResource(R.string.settings_source_section),
                icon = Icons.Filled.Link,
            ) {
                Text(
                    text = stringResource(R.string.settings_portal_url_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = {
                            urlInput = it
                            urlError = false
                        },
                        label = { Text(stringResource(R.string.settings_portal_url_label)) },
                        isError = urlError,
                        supportingText = if (urlError) {
                            { Text(stringResource(R.string.invalid_url_error)) }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_portal_url_input"),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val trimmed = urlInput.trim()
                            if (PopupGuard.isAllowedScheme(trimmed) && trimmed.length > 10) {
                                onSavePortalUrl(trimmed)
                            } else {
                                urlError = true
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedBorderWidth = 2.dp, focusedScale = 1.03f)
                            .testTag("settings_save_url_btn"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_save_url))
                    }
                    TextButton(
                        onClick = {
                            urlInput = AppSettings.DEFAULT_PORTAL_URL
                            urlError = false
                            onSavePortalUrl(AppSettings.DEFAULT_PORTAL_URL)
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedBorderWidth = 2.dp, focusedScale = 1.03f)
                            .testTag("settings_reset_url_btn"),
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.settings_reset_url))
                    }
                }
            }
        }

        // Player & Shield Toggles
        item(key = "player_card") {
            SettingsCard(
                title = stringResource(R.string.settings_player_section),
                icon = Icons.Filled.Shield,
            ) {
                ToggleRow(
                    icon = Icons.Filled.Shield,
                    title = stringResource(R.string.settings_popup_shield_title),
                    subtitle = stringResource(R.string.settings_popup_shield_desc),
                    checked = settings.popupShieldEnabled,
                    onCheckedChange = onPopupShieldChange,
                    testTag = "switch_popup_shield",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    icon = Icons.Filled.Lock,
                    title = stringResource(R.string.settings_strict_mode_title),
                    subtitle = stringResource(R.string.settings_strict_mode_desc),
                    checked = settings.strictDomainLock,
                    onCheckedChange = onStrictDomainLockChange,
                    testTag = "switch_strict_domain",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    icon = Icons.Filled.ScreenRotation,
                    title = stringResource(R.string.settings_auto_landscape_title),
                    subtitle = stringResource(R.string.settings_auto_landscape_desc),
                    checked = settings.autoLandscape,
                    onCheckedChange = onAutoLandscapeChange,
                    testTag = "switch_auto_landscape",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    icon = Icons.Filled.WbSunny,
                    title = stringResource(R.string.settings_keep_screen_on_title),
                    subtitle = stringResource(R.string.settings_keep_screen_on_desc),
                    checked = settings.keepScreenOn,
                    onCheckedChange = onKeepScreenOnChange,
                    testTag = "switch_keep_screen_on",
                )
            }
        }

        // Theme & Data Card
        item(key = "appearance_card") {
            SettingsCard(
                title = stringResource(R.string.settings_appearance_section),
                icon = Icons.Filled.BrightnessAuto,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val modes = listOf(
                        ThemeMode.DARK to R.string.settings_theme_dark,
                        ThemeMode.LIGHT to R.string.settings_theme_light,
                        ThemeMode.SYSTEM to R.string.settings_theme_system,
                    )
                    modes.forEach { (mode, labelRes) ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedBorderWidth = 2.dp, focusedScale = 1.04f)
                                .testTag("theme_chip_${mode.id}"),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onClearCache,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedBorderWidth = 2.dp, focusedScale = 1.03f)
                            .testTag("settings_clear_cache_btn"),
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_clear_cache),
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onClearHistory,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedBorderWidth = 2.dp, focusedScale = 1.03f)
                            .testTag("settings_clear_history_btn"),
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_clear_history),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // About Card
        item(key = "about_card") {
            SettingsCard(
                title = stringResource(R.string.settings_about_section),
                icon = Icons.Filled.Info,
            ) {
                Text(
                    text = stringResource(R.string.settings_about_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
