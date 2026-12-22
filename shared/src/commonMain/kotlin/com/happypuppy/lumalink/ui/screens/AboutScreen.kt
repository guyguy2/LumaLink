package com.happypuppy.lumalink.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.about_license_dialog_body
import com.happypuppy.lumalink.resources.about_license_dialog_title
import com.happypuppy.lumalink.resources.about_licenses
import com.happypuppy.lumalink.resources.about_link_error
import com.happypuppy.lumalink.resources.about_privacy_policy
import com.happypuppy.lumalink.resources.about_rate_app
import com.happypuppy.lumalink.resources.about_title
import com.happypuppy.lumalink.resources.about_trust_badge
import com.happypuppy.lumalink.resources.action_close
import com.happypuppy.lumalink.resources.app_name
import com.happypuppy.lumalink.resources.app_tagline
import com.happypuppy.lumalink.resources.copyright_notice
import com.happypuppy.lumalink.resources.happy_puppy_logo_badge
import com.happypuppy.lumalink.resources.luma_link_emblem
import com.happypuppy.lumalink.resources.nav_back
import com.happypuppy.lumalink.resources.publisher_name
import com.happypuppy.lumalink.resources.version_badge_format
import com.happypuppy.lumalink.ui.shared.AppTopBar
import com.happypuppy.lumalink.ui.shared.SettingsActionRow
import com.happypuppy.lumalink.ui.shared.SettingsDivider
import com.happypuppy.lumalink.ui.shared.SettingsSection
import com.happypuppy.lumalink.ui.theme.AppSpacing
import com.happypuppy.lumalink.ui.theme.tabular
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

const val PRIVACY_POLICY_URL = "https://guyguy2.github.io/LumaLink/privacy.html"

@Composable
fun AboutScreen(
    fullVersionInfo: String,
    onOpenPrivacyPolicy: () -> Boolean,
    onRateApp: () -> Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }
    val linkErrorMessage = stringResource(Res.string.about_link_error)

    fun notifyLinkError() {
        scope.launch { snackbarHostState.showSnackbar(linkErrorMessage) }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = stringResource(Res.string.about_title),
                onNavigateBack = onNavigateBack,
                backContentDescription = stringResource(Res.string.nav_back),
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(AppSpacing.sm))

                Image(
                    painter = painterResource(Res.drawable.luma_link_emblem),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                )

                Spacer(modifier = Modifier.height(AppSpacing.lg))

                Text(
                    text = stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(AppSpacing.sm))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = stringResource(Res.string.version_badge_format, fullVersionInfo),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.md))

                Text(
                    text = stringResource(Res.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = AppSpacing.lg),
                )

                Spacer(modifier = Modifier.height(AppSpacing.md))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.about_trust_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AppSpacing.xl))

                SettingsSection {
                    SettingsActionRow(
                        title = stringResource(Res.string.about_privacy_policy),
                        icon = Icons.Outlined.Policy,
                        isExternalLink = true,
                        onClick = { if (!onOpenPrivacyPolicy()) notifyLinkError() },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        title = stringResource(Res.string.about_rate_app),
                        icon = Icons.Outlined.StarOutline,
                        onClick = { if (!onRateApp()) notifyLinkError() },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        title = stringResource(Res.string.about_licenses),
                        icon = Icons.Outlined.Code,
                        onClick = { showLicensesDialog = true },
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.xl))

                Image(
                    painter = painterResource(Res.drawable.happy_puppy_logo_badge),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                )
                Spacer(modifier = Modifier.height(AppSpacing.sm))

                Text(
                    text = stringResource(Res.string.publisher_name),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(AppSpacing.xs))
                Text(
                    text = stringResource(Res.string.copyright_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(AppSpacing.xxl))
            }
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = stringResource(Res.string.about_license_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.about_license_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text(text = stringResource(Res.string.action_close))
                }
            },
        )
    }
}
