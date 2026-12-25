package com.happypuppy.lumalink.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.happypuppy.lumalink.domain.model.GameSettings
import com.happypuppy.lumalink.domain.model.ThemeMode
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.action_cancel
import com.happypuppy.lumalink.resources.action_reset
import com.happypuppy.lumalink.resources.nav_back
import com.happypuppy.lumalink.resources.settings_about_title
import com.happypuppy.lumalink.resources.settings_choose_pack_subtitle
import com.happypuppy.lumalink.resources.settings_choose_pack_title
import com.happypuppy.lumalink.resources.settings_colorblind_subtitle
import com.happypuppy.lumalink.resources.settings_colorblind_title
import com.happypuppy.lumalink.resources.settings_haptics_subtitle
import com.happypuppy.lumalink.resources.settings_haptics_title
import com.happypuppy.lumalink.resources.settings_progress_reset_snackbar
import com.happypuppy.lumalink.resources.settings_rate_title
import com.happypuppy.lumalink.resources.settings_reduced_motion_subtitle
import com.happypuppy.lumalink.resources.settings_reduced_motion_title
import com.happypuppy.lumalink.resources.settings_reset_dialog_message
import com.happypuppy.lumalink.resources.settings_reset_dialog_title
import com.happypuppy.lumalink.resources.settings_reset_progress_subtitle
import com.happypuppy.lumalink.resources.settings_reset_progress_title
import com.happypuppy.lumalink.resources.settings_section_accessibility
import com.happypuppy.lumalink.resources.settings_section_appearance
import com.happypuppy.lumalink.resources.settings_section_audio
import com.happypuppy.lumalink.resources.settings_section_data
import com.happypuppy.lumalink.resources.settings_section_support
import com.happypuppy.lumalink.resources.settings_sound_subtitle
import com.happypuppy.lumalink.resources.settings_sound_title
import com.happypuppy.lumalink.resources.settings_theme_amoled
import com.happypuppy.lumalink.resources.settings_theme_dark
import com.happypuppy.lumalink.resources.settings_theme_light
import com.happypuppy.lumalink.resources.settings_theme_system
import com.happypuppy.lumalink.resources.settings_theme_title
import com.happypuppy.lumalink.resources.settings_title
import com.happypuppy.lumalink.resources.version_badge_format
import com.happypuppy.lumalink.ui.shared.AppConfirmationDialog
import com.happypuppy.lumalink.ui.shared.SettingsActionRow
import com.happypuppy.lumalink.ui.shared.SettingsChoiceOption
import com.happypuppy.lumalink.ui.shared.SettingsChoiceRow
import com.happypuppy.lumalink.ui.shared.SettingsDivider
import com.happypuppy.lumalink.ui.shared.SettingsScaffold
import com.happypuppy.lumalink.ui.shared.SettingsSection
import com.happypuppy.lumalink.ui.shared.SettingsSwitchRow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(
    settings: GameSettings,
    fullVersionInfo: String,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOpenPacks: () -> Unit,
    onColorBlindModeChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onSoundEnabledChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onRateApp: () -> Unit,
    onOpenAbout: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    val clearedMessage = stringResource(Res.string.settings_progress_reset_snackbar)

    val themeOptions = listOf(
        SettingsChoiceOption(ThemeMode.SYSTEM, stringResource(Res.string.settings_theme_system)),
        SettingsChoiceOption(ThemeMode.LIGHT, stringResource(Res.string.settings_theme_light)),
        SettingsChoiceOption(ThemeMode.DARK, stringResource(Res.string.settings_theme_dark)),
        SettingsChoiceOption(ThemeMode.AMOLED, stringResource(Res.string.settings_theme_amoled)),
    )

    SettingsScaffold(
        title = stringResource(Res.string.settings_title),
        onNavigateBack = onNavigateBack,
        backContentDescription = stringResource(Res.string.nav_back),
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    ) {
        // 1. Appearance
        SettingsSection(title = stringResource(Res.string.settings_section_appearance)) {
            SettingsChoiceRow(
                title = stringResource(Res.string.settings_theme_title),
                options = themeOptions,
                selected = settings.themeMode,
                onSelect = onThemeModeChange,
            )
        }

        // 2. Gameplay & Accessibility
        SettingsSection(title = stringResource(Res.string.settings_section_accessibility)) {
            SettingsActionRow(
                title = stringResource(Res.string.settings_choose_pack_title),
                subtitle = stringResource(Res.string.settings_choose_pack_subtitle),
                icon = Icons.Outlined.GridView,
                onClick = onOpenPacks,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_colorblind_title),
                subtitle = stringResource(Res.string.settings_colorblind_subtitle),
                icon = Icons.Outlined.Visibility,
                checked = settings.colorBlindMode,
                onCheckedChange = onColorBlindModeChange,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_reduced_motion_title),
                subtitle = stringResource(Res.string.settings_reduced_motion_subtitle),
                icon = Icons.Outlined.Animation,
                checked = settings.reducedMotionEnabled,
                onCheckedChange = onReducedMotionChange,
            )
        }

        // 3. Audio & Haptics
        SettingsSection(title = stringResource(Res.string.settings_section_audio)) {
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_sound_title),
                subtitle = stringResource(Res.string.settings_sound_subtitle),
                icon = if (settings.soundEnabled) {
                    Icons.AutoMirrored.Outlined.VolumeUp
                } else {
                    Icons.AutoMirrored.Outlined.VolumeOff
                },
                checked = settings.soundEnabled,
                onCheckedChange = onSoundEnabledChange,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_haptics_title),
                subtitle = stringResource(Res.string.settings_haptics_subtitle),
                icon = Icons.Outlined.Vibration,
                checked = settings.hapticsEnabled,
                onCheckedChange = onHapticsEnabledChange,
            )
        }

        // 4. Data
        SettingsSection(title = stringResource(Res.string.settings_section_data)) {
            SettingsActionRow(
                title = stringResource(Res.string.settings_reset_progress_title),
                subtitle = stringResource(Res.string.settings_reset_progress_subtitle),
                icon = Icons.Outlined.DeleteOutline,
                isDestructive = true,
                onClick = { showResetDialog = true },
            )
        }

        // 5. Support & About
        SettingsSection(title = stringResource(Res.string.settings_section_support)) {
            SettingsActionRow(
                title = stringResource(Res.string.settings_rate_title),
                icon = Icons.Outlined.StarOutline,
                onClick = onRateApp,
            )
            SettingsDivider()
            SettingsActionRow(
                title = stringResource(Res.string.settings_about_title),
                subtitle = stringResource(Res.string.version_badge_format, fullVersionInfo),
                icon = Icons.Outlined.Info,
                onClick = onOpenAbout,
            )
        }
    }

    if (showResetDialog) {
        AppConfirmationDialog(
            title = stringResource(Res.string.settings_reset_dialog_title),
            message = stringResource(Res.string.settings_reset_dialog_message),
            confirmLabel = stringResource(Res.string.action_reset),
            dismissLabel = stringResource(Res.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                showResetDialog = false
                onResetProgress()
                scope.launch {
                    snackbarHostState.showSnackbar(clearedMessage)
                }
            },
            onDismiss = { showResetDialog = false },
        )
    }
}
