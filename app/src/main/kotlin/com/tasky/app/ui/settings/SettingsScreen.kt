package com.tasky.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasky.app.data.prefs.ThemeMode
import com.tasky.app.update.UpdateChecker

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val update by viewModel.update.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // --- Appearance ---
            SectionHeader("Appearance")
            ThemeMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                        )
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = prefs.themeMode == mode, onClick = null)
                    Text(
                        text = mode.label(),
                        modifier = Modifier.padding(start = 12.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingSwitch(
                    title = "Dynamic color",
                    subtitle = "Match the app colors to your wallpaper.",
                    checked = prefs.dynamicColor,
                    onCheckedChange = { viewModel.setDynamicColor(it) },
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // --- Notifications ---
            SectionHeader("Notifications")
            Text(
                text = "Default reminder lead time",
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "Pre-fills how early a new task's reminder fires before it's due.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LeadTimeOptions.forEach { (label, minutes) ->
                    FilterChip(
                        selected = prefs.defaultReminderLeadMinutes == minutes,
                        onClick = { viewModel.setDefaultReminderLead(minutes) },
                        label = { Text(label) },
                    )
                }
            }
            SettingRow(
                title = "System notification settings",
                subtitle = "Sound, importance and per-channel controls.",
                onClick = {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    context.startActivity(intent)
                },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // --- About ---
            SectionHeader("About")
            SettingRow(
                title = "Tasky",
                subtitle = "Version ${viewModel.appVersion}",
                onClick = null,
            )
            SettingRow(
                title = "Source code",
                subtitle = "github.com/${UpdateChecker.REPO_OWNER}/${UpdateChecker.REPO_NAME}",
                trailingIcon = Icons.Outlined.OpenInNew,
                onClick = {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.REPO_RELEASES_URL)),
                    )
                },
            )

            UpdateSection(
                state = update,
                onCheck = { viewModel.checkForUpdates() },
                onDownload = { viewModel.downloadAndInstall(it) },
                onOpenRelease = { url ->
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                },
                onGrantPermission = {
                    context.startActivity(viewModel.installPermissionIntent())
                },
            )
        }
    }
}

private val LeadTimeOptions = listOf(
    "Off" to 0,
    "5m" to 5,
    "10m" to 10,
    "30m" to 30,
    "1h" to 60,
    "1d" to 1_440,
)

private fun ThemeMode.label() = when (this) {
    ThemeMode.SYSTEM -> "Follow system"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

@Composable
private fun UpdateSection(
    state: UpdateUiState,
    onCheck: () -> Unit,
    onDownload: (com.tasky.app.update.UpdateInfo) -> Unit,
    onOpenRelease: (String) -> Unit,
    onGrantPermission: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        when (state) {
            UpdateUiState.Idle -> {
                OutlinedButton(onClick = onCheck) { Text("Check for updates") }
            }
            UpdateUiState.Checking -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 12.dp).size(24.dp))
                    Text("Checking…")
                }
            }
            UpdateUiState.UpToDate -> {
                Text("You're on the latest version.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onCheck, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Check again")
                }
            }
            is UpdateUiState.Available -> {
                Text(
                    text = "Update available: ${state.info.versionName}",
                    fontWeight = FontWeight.SemiBold,
                )
                if (state.info.notes.isNotBlank()) {
                    Text(
                        text = state.info.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.info.apkUrl != null) {
                        Button(onClick = { onDownload(state.info) }) { Text("Download & install") }
                    }
                    OutlinedButton(onClick = { onOpenRelease(state.info.releaseUrl) }) {
                        Text("View release")
                    }
                }
            }
            UpdateUiState.Downloading -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 12.dp).size(24.dp))
                    Text("Downloading…")
                }
            }
            is UpdateUiState.NeedsInstallPermission -> {
                Text("Allow Tasky to install apps to continue.")
                Button(onClick = onGrantPermission, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Open permission settings")
                }
            }
            is UpdateUiState.Error -> {
                Text("Update check failed: ${state.message}", color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = onCheck, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Try again")
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String? = null,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailingIcon != null) {
            Icon(trailingIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
