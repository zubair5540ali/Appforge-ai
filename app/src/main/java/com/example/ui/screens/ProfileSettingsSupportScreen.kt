package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.BuildJobEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SecurityAuditLogEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.UserEntity
import com.example.ui.components.FilterPill
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppForgeExtras

private val FAQ_ITEMS = listOf(
    "How do I export my app or website source code?" to "Open any project in My Projects or the Code Editor and tap the Export ZIP icon to save a complete archive with Gradle files and CI workflow.",
    "Why does APK/AAB compilation require a Build Worker?" to "Android devices cannot execute the Linux Gradle/AAPT2 toolchain directly. APPFORGE AI verifies your manifest and code locally and exports a ready-to-build Gradle ZIP.",
    "How do I switch between Dark Mode and Light Mode?" to "Go to Profile -> Settings and toggle Dark Mode. Changes apply immediately across all studio screens.",
    "How do I enable live Gemini AI generation?" to "Accept Firebase setup when prompted to provision Firebase AI Logic so AI calls route directly through Gemini without embedding client API keys.",
    "Are my passwords stored securely?" to "Yes. Local accounts use PBKDF2WithHmacSHA256 with unique random 16-byte salts. Plain-text passwords are never stored.",
)

@Composable
fun ProfileSettingsSupportScreen(
    initialSection: Int = 0, // 0 = Settings, 1 = Support, 2 = Admin
    user: UserEntity?,
    darkMode: Boolean,
    languageCode: String,
    tickets: List<SupportTicketEntity>,
    auditLogs: List<SecurityAuditLogEntity>,
    hasAnyAdmin: Boolean,
    allUsersAdmin: List<UserEntity>,
    allProjectsAdmin: List<ProjectEntity>,
    allBuildsAdmin: List<BuildJobEntity>,
    allTicketsAdmin: List<SupportTicketEntity>,
    allAuditLogsAdmin: List<SecurityAuditLogEntity>,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onUpdateProfile: (String, String, Int, String?, Boolean, Boolean) -> Unit,
    onChangePassword: (String, String, String) -> Unit,
    onToggleMfa: (Boolean) -> Unit,
    onRevokeAllSessions: () -> Unit,
    onClaimAdmin: (String) -> Unit,
    onSubmitTicket: (String, String, String) -> Unit,
    onResolveTicketAdmin: (String, String) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val extras = LocalAppForgeExtras.current
    var section by rememberSaveable(initialSection) { mutableIntStateOf(initialSection) }
    val isAdmin = user?.role == "ADMIN"

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showClaimAdminDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && user != null) {
            onUpdateProfile(
                user.fullName,
                user.bio,
                user.avatarPreset,
                uri.toString(),
                user.notificationsEnabled,
                user.buildAlertsEnabled,
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Profile Header
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(extras.primaryGradient)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!user?.avatarUri.isNullOrBlank()) {
                            AsyncImage(
                                model = user?.avatarUri,
                                contentDescription = "Profile photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = "Select profile photo",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = user?.fullName ?: "Creator",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Spacer(Modifier.width(8.dp))
                            GoldBadge(user?.role ?: "CREATOR", icon = null)
                        }
                        Text(
                            text = user?.email.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Update Photo")
                        }
                    }
                }
            }
        }

        // Section Switcher
        item {
            val count = if (isAdmin) 3 else 2
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = section == 0,
                    onClick = { section = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, count),
                ) { Text(strings.settings) }
                SegmentedButton(
                    selected = section == 1,
                    onClick = { section = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, count),
                ) { Text("Support") }
                if (isAdmin) {
                    SegmentedButton(
                        selected = section == 2,
                        onClick = { section = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, count),
                    ) { Text("Admin") }
                }
            }
        }

        when (section) {
            0 -> {
                // Personal Info Edit
                item {
                    var fullName by remember(user?.uid) { mutableStateOf(user?.fullName.orEmpty()) }
                    var bio by remember(user?.uid) { mutableStateOf(user?.bio.orEmpty()) }
                    var notifEnabled by remember(user?.uid) { mutableStateOf(user?.notificationsEnabled ?: true) }
                    var buildAlerts by remember(user?.uid) { mutableStateOf(user?.buildAlertsEnabled ?: true) }

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Personal Information", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text("Creator Bio") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Notifications, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Studio Notifications")
                            }
                            Switch(checked = notifEnabled, onCheckedChange = { notifEnabled = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Build Status Alerts")
                            Switch(checked = buildAlerts, onCheckedChange = { buildAlerts = it })
                        }
                        Spacer(Modifier.height(12.dp))
                        ForgeGradientButton(
                            text = "Save Profile & Preferences",
                            onClick = {
                                onUpdateProfile(
                                    fullName,
                                    bio,
                                    user?.avatarPreset ?: 0,
                                    user?.avatarUri,
                                    notifEnabled,
                                    buildAlerts,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Appearance & Language
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DarkMode, null, tint = extras.goldAccent)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(strings.darkMode, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (darkMode) "Obsidian & Royal Purple" else "Alabaster Lavender Light",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = darkMode,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("settings_dark_mode_switch"),
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Translate, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(strings.language, style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterPill(
                                    label = lang.nativeLabel,
                                    selected = languageCode == lang.code,
                                    onClick = { onSelectLanguage(lang.code) },
                                )
                            }
                        }
                    }
                }

                // Security & Account
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, null, tint = extras.goldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Security & Account Protection", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.VerifiedUser, null, tint = EmeraldSuccess)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Two-Factor Sign-In (2FA)", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Require 6-digit verification challenge on sign-in",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = user?.mfaEnabled == true,
                                onCheckedChange = onToggleMfa,
                                modifier = Modifier.testTag("settings_mfa_switch"),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.LockReset, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Change Password")
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRevokeAllSessions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("revoke_sessions_button"),
                        ) {
                            Icon(Icons.Default.Security, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Revoke All Active Sessions")
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showPrivacyDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Policy, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Privacy & Data Retention Policy")
                        }
                        if (!isAdmin && !hasAnyAdmin) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { showClaimAdminDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Claim Initial Workspace Admin")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onLogout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("logout_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.signOut)
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { showDeleteAccountDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.DeleteForever, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Delete Account")
                        }
                    }
                }

                // Security Audit Log
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Security Audit Log", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Recent authentication, session revocation, and file-safety events.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        if (auditLogs.isEmpty()) {
                            Text(
                                "No security events recorded yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            auditLogs.take(8).forEach { log ->
                                val badgeColor = when (log.severity) {
                                    "HIGH" -> CrimsonError
                                    "WARN" -> AmberWarning
                                    else -> EmeraldSuccess
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(log.eventType, style = MaterialTheme.typography.labelMedium, color = badgeColor)
                                        Text(
                                            log.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(log.severity, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Help Center & FAQs
                item {
                    Text("Help Articles & FAQs", style = MaterialTheme.typography.titleLarge)
                }
                items(FAQ_ITEMS) { (question, answer) ->
                    var expanded by remember { mutableStateOf(false) }
                    GlassCard(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.HelpOutline, null, tint = extras.goldAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(question, style = MaterialTheme.typography.titleMedium)
                            }
                            Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
                        }
                        if (expanded) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                answer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Contact Support / Bug Report Form
                item {
                    var subject by rememberSaveable { mutableStateOf("") }
                    var category by rememberSaveable { mutableStateOf("Bug Report") }
                    var description by rememberSaveable { mutableStateOf("") }

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Submit Support Ticket", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Bug Report", "Build Error", "Account", "Feedback").forEach { cat ->
                                FilterPill(cat, category == cat, { category = cat })
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Describe the issue or feedback") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))
                        ForgeGradientButton(
                            text = "Submit Ticket",
                            onClick = {
                                onSubmitTicket(subject, category, description)
                                subject = ""
                                description = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item {
                    Text("Ticket History", style = MaterialTheme.typography.titleLarge)
                }
                if (tickets.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No support tickets submitted yet.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    items(tickets, key = { it.id }) { ticket ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(ticket.subject, style = MaterialTheme.typography.titleMedium)
                                GoldBadge(ticket.status, icon = null)
                            }
                            Text(
                                ticket.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.goldAccent,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                ticket.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            2 -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, null, tint = extras.goldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Platform Administration Console", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Registered Accounts: ${allUsersAdmin.size}", style = MaterialTheme.typography.bodyLarge)
                        Text("Total Projects: ${allProjectsAdmin.size}", style = MaterialTheme.typography.bodyLarge)
                        Text("Build Jobs Logged: ${allBuildsAdmin.size}", style = MaterialTheme.typography.bodyLarge)
                        Text("Service Health: Encrypted Keystore Sessions + PBKDF2-100k Active", color = EmeraldSuccess)
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Security Telemetry (${allAuditLogsAdmin.size})", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        allAuditLogsAdmin.take(10).forEach { entry ->
                            Text(
                                "[${entry.severity}] ${entry.eventType}: ${entry.summary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                }
                item {
                    Text("Support Ticket Triage", style = MaterialTheme.typography.titleLarge)
                }
                items(allTicketsAdmin, key = { it.id }) { t ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("${t.subject} (${t.status})", style = MaterialTheme.typography.titleMedium)
                        Text(t.description, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onResolveTicketAdmin(t.id, "IN_REVIEW") }) {
                                Text("In Review")
                            }
                            Button(onClick = { onResolveTicketAdmin(t.id, "RESOLVED") }) {
                                Text("Mark Resolved")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChangePasswordDialog) {
        var current by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text("Change Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = current,
                        onValueChange = { current = it },
                        label = { Text("Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = next,
                        onValueChange = { next = it },
                        label = { Text("New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it },
                        label = { Text("Confirm New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChangePassword(current, next, confirm)
                    showChangePasswordDialog = false
                }) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account?") },
            text = { Text("This permanently deletes your profile, projects, build history, and tickets.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteAccountDialog = false
                    onDeleteAccount()
                }) { Text("Delete Forever", color = CrimsonError) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Data Retention") },
            text = {
                Text(
                    "APPFORGE AI stores project files, security audit logs, and credentials locally with PBKDF2-SHA256 (100,000 iterations) and AndroidKeyStore AES-GCM encrypted session tokens expiring after 24 hours. Cloud backup and device-to-device database transfer are disabled. Deleting your account immediately erases all projects, build logs, tickets, and audit entries.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            },
        )
    }

    if (showClaimAdminDialog) {
        var adminPassword by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showClaimAdminDialog = false },
            title = { Text("Claim Workspace Admin") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "No administrator exists yet for this device workspace. Re-enter your password to claim the single initial Admin role.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = adminPassword,
                        onValueChange = { adminPassword = it },
                        label = { Text("Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onClaimAdmin(adminPassword)
                    showClaimAdminDialog = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showClaimAdminDialog = false }) { Text("Cancel") }
            },
        )
    }
}
