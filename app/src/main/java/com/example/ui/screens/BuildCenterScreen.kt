package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.BuildJobEntity
import com.example.data.local.ProjectEntity
import com.example.ui.components.FilterPill
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppForgeExtras

@Composable
fun BuildCenterScreen(
    projects: List<ProjectEntity>,
    buildJobs: List<BuildJobEntity>,
    workerEndpointUrl: String,
    isBuilding: Boolean,
    onRunVerification: (ProjectEntity, String, String) -> Unit,
    onExportGradleZip: (ProjectEntity) -> Unit,
    onSaveWorkerUrl: (String) -> Unit,
) {
    val androidProjects = remember(projects) { projects.filter { it.platform == "ANDROID" } }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = APK, 1 = AAB, 2 = History
    var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    val activeProject = remember(androidProjects, selectedProjectId) {
        androidProjects.firstOrNull { it.id == selectedProjectId } ?: androidProjects.firstOrNull()
    }
    var signingAlias by rememberSaveable { mutableStateOf("appforge-upload-key") }
    var keystoreNotes by rememberSaveable { mutableStateOf("PKCS12 / Upload Keystore configured via CI Secrets") }
    var workerUrlInput by rememberSaveable(workerEndpointUrl) { mutableStateOf(workerEndpointUrl) }
    val extras = LocalAppForgeExtras.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("APK & AAB Build Center", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Pre-flight Gradle verification, release signing config, and real Gradle project ZIP export",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                ) { Text("APK Builder") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                ) { Text("AAB Builder") }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                ) { Text("History") }
            }
        }

        if (selectedTab == 2) {
            if (buildJobs.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No build jobs yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Run an APK or AAB verification or export a Gradle ZIP to see real build logs here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(buildJobs, key = { it.id }) { job ->
                    BuildLogCard(job = job)
                }
            }
        } else {
            // Honest Cloud Build Worker Notice
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = AmberWarning.copy(alpha = 0.45f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudOff, contentDescription = null, tint = AmberWarning)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Honest Binary Build Notice", style = MaterialTheme.typography.titleMedium, color = AmberWarning)
                            Text(
                                "Compiling signed .apk and .aab binaries requires an external Linux Gradle Build Worker (Android cannot execute Gradle/AAPT2 on-device). Run real pre-flight verification below and export the complete Gradle ZIP (with GitHub Actions CI workflow) to build real APKs/AABs.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            // Project Selector
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Target Android Project", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    if (androidProjects.isEmpty()) {
                        Text(
                            "No Android projects found. Create an Android app in the Create tab first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            androidProjects.forEach { proj ->
                                FilterPill(
                                    label = proj.name,
                                    selected = activeProject?.id == proj.id,
                                    onClick = { selectedProjectId = proj.id },
                                )
                            }
                        }
                        if (activeProject != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Package: ${activeProject.packageName} • v${activeProject.versionName} (${activeProject.versionCode})",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.goldAccent,
                            )
                        }
                    }
                }
            }

            if (selectedTab == 1) {
                // AAB Signing Configuration
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Key, null, tint = extras.goldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Release Bundle Signing Config", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = signingAlias,
                            onValueChange = { signingAlias = it },
                            label = { Text("Upload Key Alias") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = keystoreNotes,
                            onValueChange = { keystoreNotes = it },
                            label = { Text("Keystore Secret Reference (never stored in plain text)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Optional Remote Worker Endpoint
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Remote Gradle Worker (Optional)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = workerUrlInput,
                        onValueChange = { workerUrlInput = it },
                        label = { Text("Worker API Base URL (HTTPS only)") },
                        placeholder = { Text("https://build-worker.yourdomain.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Only public HTTPS endpoints are permitted; http://, localhost, and private IPs are blocked.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { onSaveWorkerUrl(workerUrlInput) }) {
                        Text("Save Worker Endpoint")
                    }
                }
            }

            if (activeProject != null) {
                item {
                    val buildType = if (selectedTab == 0) "APK" else "AAB"
                    ForgeGradientButton(
                        text = if (selectedTab == 0) "Verify & Prepare APK Build" else "Verify & Prepare AAB Bundle",
                        icon = Icons.Default.Build,
                        isLoading = isBuilding,
                        onClick = { onRunVerification(activeProject, buildType, signingAlias) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("build_verify_button"),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onExportGradleZip(activeProject) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("build_export_zip_button"),
                    ) {
                        Icon(Icons.Default.Download, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Export Ready-to-Build Gradle ZIP")
                    }
                }
            }

            val latestJob = buildJobs.firstOrNull()
            if (latestJob != null) {
                item {
                    Text("Latest Build Diagnostic Output", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    BuildLogCard(job = latestJob)
                }
            }
        }
    }
}

@Composable
private fun BuildLogCard(job: BuildJobEntity) {
    val extras = LocalAppForgeExtras.current
    val statusColor = when (job.status) {
        "EXPORTED", "VERIFIED" -> EmeraldSuccess
        "FAILED" -> CrimsonError
        else -> AmberWarning
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (job.status) {
                        "EXPORTED", "VERIFIED" -> Icons.Default.VerifiedUser
                        "FAILED" -> Icons.Default.ErrorOutline
                        else -> Icons.Default.Android
                    },
                    contentDescription = job.status,
                    tint = statusColor,
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("${job.projectName} (${job.buildType})", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${job.packageName} • ${job.versionLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            GoldBadge(job.status, icon = null)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(extras.codeBackground)
                .padding(12.dp),
        ) {
            Text(
                text = job.logs,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE0DCFF),
            )
        }
    }
}
