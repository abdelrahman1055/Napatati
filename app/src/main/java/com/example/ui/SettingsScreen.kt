package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.i18n.AppLanguage
import com.example.i18n.AppThemeMode
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmClearAllDialog

private enum class ClearTarget {
    NONE,
    DIAGNOSIS,
    IDENTIFICATION,
    CARE_LOGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: HomeUiState,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onToggleDailyReminder: (Boolean) -> Unit,
    onToggleWeeklyCalendarReminder: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onOpenDiagnosisHistory: () -> Unit,
    onOpenIdentificationHistory: () -> Unit,
    onClearDiagnosisHistory: () -> Unit,
    onClearIdentificationHistory: () -> Unit,
    onClearAllCareLogs: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var pendingClearTarget by remember { mutableStateOf(ClearTarget.NONE) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                ),
                title = {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1) Prominent Developer Info Section at top
                item(key = "developer_info") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        ),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("developer_info_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Code,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(8.dp).size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = strings.developerSectionTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.developerNameLine,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Text(
                                text = strings.developerEmail,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )

                            Button(
                                onClick = {
                                    val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:${strings.developerEmail}")
                                        putExtra(Intent.EXTRA_SUBJECT, strings.emailSubject)
                                    }
                                    runCatching {
                                        context.startActivity(emailIntent)
                                    }.onFailure {
                                        onShowMessage(strings.noEmailAppMessage)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("contact_developer_button")
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.contactDeveloper, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 2) Language Selection (instant switch)
                item(key = "language_section") {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Language,
                        title = strings.settingsLanguageSection
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = uiState.appLanguage == lang
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectLanguage(lang) }
                                        .padding(vertical = 6.dp)
                                        .testTag("language_option_${lang.name}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onSelectLanguage(lang) }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                // 3) Theme Selection
                item(key = "theme_section") {
                    SettingsSectionCard(
                        icon = Icons.Rounded.DarkMode,
                        title = strings.settingsThemeSection
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    AppThemeMode.SYSTEM -> strings.themeSystem
                                    AppThemeMode.LIGHT -> strings.themeLight
                                    AppThemeMode.DARK -> strings.themeDark
                                }
                                FilterChip(
                                    selected = uiState.appThemeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_chip_${mode.name}"),
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                // 4) Notifications Management
                item(key = "notifications_section") {
                    SettingsSectionCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = strings.settingsNotificationsSection
                    ) {
                        if (!hasNotificationPermission) {
                            OutlinedButton(
                                onClick = onRequestNotificationPermission,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_enable_notifications")
                            ) {
                                Text(strings.enableNotifications)
                            }
                            Spacer(Modifier.height(6.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.reminderEnabledLabel, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = strings.reminderTimeDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.reminderEnabled,
                                onCheckedChange = onToggleDailyReminder,
                                modifier = Modifier.testTag("settings_daily_reminder_switch")
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.weeklyCalendarReminderLabel, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = strings.weeklyCalendarReminderDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.weeklyCalendarReminderEnabled,
                                onCheckedChange = onToggleWeeklyCalendarReminder,
                                modifier = Modifier.testTag("settings_weekly_reminder_switch")
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = onTestNotification,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(strings.testNotificationButton)
                        }
                    }
                }

                // 5) Histories & Clear Logs
                item(key = "history_section") {
                    SettingsSectionCard(
                        icon = Icons.Rounded.History,
                        title = strings.settingsHistorySection
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenIdentificationHistory,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_open_identification_history")
                            ) {
                                Text("${strings.identificationHistoryTitle} (${uiState.identificationHistory.size})")
                            }

                            OutlinedButton(
                                onClick = onOpenDiagnosisHistory,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_open_diagnosis_history")
                            ) {
                                Text("${strings.diagnosisHistoryTitle} (${uiState.diagnosisHistory.size})")
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            ClearActionRow(
                                label = strings.clearDiagnosisHistoryBtn,
                                onClick = { pendingClearTarget = ClearTarget.DIAGNOSIS },
                                tag = "settings_clear_diagnosis"
                            )
                            ClearActionRow(
                                label = strings.clearIdentificationHistoryBtn,
                                onClick = { pendingClearTarget = ClearTarget.IDENTIFICATION },
                                tag = "settings_clear_identification"
                            )
                            ClearActionRow(
                                label = strings.clearAllLogsBtn,
                                onClick = { pendingClearTarget = ClearTarget.CARE_LOGS },
                                tag = "settings_clear_care_logs"
                            )
                        }
                    }
                }

                // 6) About App
                item(key = "about_section") {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Info,
                        title = strings.settingsAboutSection
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.aboutAppBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = strings.versionLabel(BuildConfig.VERSION_NAME),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    when (pendingClearTarget) {
        ClearTarget.NONE -> Unit
        ClearTarget.DIAGNOSIS -> ConfirmClearAllDialog(
            title = strings.confirmClearAllTitle,
            message = strings.confirmClearDiagnosisMessage,
            confirmText = strings.clearAll,
            cancelText = strings.cancel,
            onConfirm = onClearDiagnosisHistory,
            onDismiss = { pendingClearTarget = ClearTarget.NONE }
        )
        ClearTarget.IDENTIFICATION -> ConfirmClearAllDialog(
            title = strings.confirmClearAllTitle,
            message = strings.confirmClearIdentificationMessage,
            confirmText = strings.clearAll,
            cancelText = strings.cancel,
            onConfirm = onClearIdentificationHistory,
            onDismiss = { pendingClearTarget = ClearTarget.NONE }
        )
        ClearTarget.CARE_LOGS -> ConfirmClearAllDialog(
            title = strings.confirmClearAllTitle,
            message = strings.confirmClearLogsMessage,
            confirmText = strings.clearAll,
            cancelText = strings.cancel,
            onConfirm = onClearAllCareLogs,
            onDismiss = { pendingClearTarget = ClearTarget.NONE }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun ClearActionRow(
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.DeleteSweep,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error
        )
    }
}
