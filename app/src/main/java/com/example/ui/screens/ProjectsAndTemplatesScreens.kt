package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectSnapshotEntity
import com.example.data.repository.AppTemplate
import com.example.data.repository.TemplateCatalog
import com.example.ui.components.FilterPill
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldBadge
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppForgeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    snapshots: List<ProjectSnapshotEntity>,
    onSelectForHistory: (ProjectEntity) -> Unit,
    onOpenEditor: (ProjectEntity) -> Unit,
    onOpenBuild: (ProjectEntity) -> Unit,
    onRename: (ProjectEntity, String) -> Unit,
    onDuplicate: (ProjectEntity) -> Unit,
    onDelete: (ProjectEntity) -> Unit,
    onExportZip: (ProjectEntity) -> Unit,
    onRestoreSnapshot: (ProjectEntity, ProjectSnapshotEntity) -> Unit,
    onCreateNew: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var platformFilter by rememberSaveable { mutableStateOf("ALL") }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var historyTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    val extras = LocalAppForgeExtras.current

    val filtered = remember(projects, query, platformFilter) {
        projects.filter { p ->
            val matchesPlatform = platformFilter == "ALL" || p.platform == platformFilter
            val matchesQuery = query.isBlank() ||
                p.name.contains(query, ignoreCase = true) ||
                p.category.contains(query, ignoreCase = true) ||
                p.packageName.contains(query, ignoreCase = true)
            matchesPlatform && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("My Projects", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${projects.size} private workspace project(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onCreateNew,
                    modifier = Modifier.testTag("projects_new_button"),
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New")
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search projects, packages, categories...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill("All", platformFilter == "ALL", { platformFilter = "ALL" })
                FilterPill("Android", platformFilter == "ANDROID", { platformFilter = "ANDROID" })
                FilterPill("Websites", platformFilter == "WEBSITE", { platformFilter = "WEBSITE" })
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No matching projects", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Create a new app or website using AI, or adjust your filters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { project ->
                var menuExpanded by remember { mutableStateOf(false) }
                GlassCard(
                    onClick = { onOpenEditor(project) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (project.platform == "ANDROID") EmeraldSuccess.copy(alpha = 0.16f)
                                    else CyanInfo.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (project.platform == "ANDROID") Icons.Default.Android else Icons.Default.Language,
                                contentDescription = project.platform,
                                tint = if (project.platform == "ANDROID") EmeraldSuccess else CyanInfo,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                project.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${project.packageName} • v${project.versionName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.goldAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${project.platform} • ${project.technology} • ${project.category}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Project actions")
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Default.Edit, null) },
                                    onClick = {
                                        menuExpanded = false
                                        renameTarget = project
                                        renameText = project.name
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Duplicate") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onDuplicate(project)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Version History") },
                                    leadingIcon = { Icon(Icons.Default.History, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onSelectForHistory(project)
                                        historyTarget = project
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Export ZIP") },
                                    leadingIcon = { Icon(Icons.Default.Download, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onExportZip(project)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    leadingIcon = { Icon(Icons.Default.Delete, null) },
                                    onClick = {
                                        menuExpanded = false
                                        deleteTarget = project
                                    },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onOpenEditor(project) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Code, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Editor & Preview", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (project.platform == "ANDROID") onOpenBuild(project)
                                else onExportZip(project)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                if (project.platform == "ANDROID") Icons.Default.Build else Icons.Default.Download,
                                null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (project.platform == "ANDROID") "Build" else "Export ZIP", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Project Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(target, renameText)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete '${target.name}'?") },
            text = { Text("This permanently deletes all project files and version snapshots.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target)
                    deleteTarget = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
    }

    historyTarget?.let { target ->
        ModalBottomSheet(onDismissRequest = { historyTarget = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Version History: ${target.name}", style = MaterialTheme.typography.headlineMedium)
                if (snapshots.isEmpty()) {
                    Text("No snapshots recorded yet.")
                } else {
                    snapshots.forEach { snap ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(snap.versionLabel, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        snap.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = {
                                    onRestoreSnapshot(target, snap)
                                    historyTarget = null
                                }) {
                                    Icon(Icons.Default.Restore, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplateMarketplaceScreen(
    onBack: () -> Unit,
    onPreviewTemplate: (AppTemplate) -> Unit,
    onUseTemplate: (AppTemplate) -> Unit,
    onCustomizeTemplate: (AppTemplate) -> Unit,
) {
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val extras = LocalAppForgeExtras.current

    val itemsList = remember(selectedCategory) {
        if (selectedCategory == "All") TemplateCatalog.templates
        else TemplateCatalog.templates.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("Template Marketplace", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${TemplateCatalog.templates.size} production-ready starter architectures",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(TemplateCatalog.categories) { cat ->
                FilterPill(cat, selectedCategory == cat, { selectedCategory = cat })
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(itemsList, key = { it.id }) { tpl ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(
                            id = if (tpl.isMobileArtwork) R.drawable.img_template_mobile else R.drawable.img_template_web
                        ),
                        contentDescription = tpl.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GoldBadge(tpl.category, icon = null)
                        Text(
                            "${tpl.platform} • ${tpl.technology}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(tpl.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tpl.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        tpl.features.forEach { feat ->
                            AssistChip(
                                onClick = {},
                                label = { Text(feat, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onPreviewTemplate(tpl) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Visibility, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Preview", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onCustomizeTemplate(tpl) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Customize", maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ForgeGradientButton(
                        text = "Use Template",
                        icon = Icons.Default.PlayArrow,
                        onClick = { onUseTemplate(tpl) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
