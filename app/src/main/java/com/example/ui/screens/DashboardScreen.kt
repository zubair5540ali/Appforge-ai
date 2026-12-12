package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NotificationEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.UserEntity
import com.example.data.repository.AppTemplate
import com.example.data.repository.TemplateCatalog
import com.example.ui.components.AiNoticeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldBadge
import com.example.ui.components.MetricTile
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.ElectricVioletBright
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppForgeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    user: UserEntity?,
    projects: List<ProjectEntity>,
    notifications: List<NotificationEntity>,
    onCreateApp: () -> Unit,
    onCreateWebsite: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenBuildCenter: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    onSelectTemplate: (AppTemplate) -> Unit,
    onMarkNotificationsRead: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val extras = LocalAppForgeExtras.current
    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val androidCount = remember(projects) { projects.count { it.platform == "ANDROID" } }
    val websiteCount = remember(projects) { projects.count { it.platform == "WEBSITE" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.welcomeBack},",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = user?.fullName ?: "Creator",
                        style = MaterialTheme.typography.headlineLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSupport,
                        modifier = Modifier.testTag("dashboard_support_button"),
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = strings.supportCenter)
                    }
                    IconButton(
                        onClick = {
                            showNotificationsSheet = true
                            onMarkNotificationsRead()
                        },
                        modifier = Modifier.testTag("dashboard_notifications_button"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge { Text(unreadCount.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = strings.notifications)
                        }
                    }
                }
            }
        }

        // Hero Banner + AI Credits
        item {
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_forge),
                        contentDescription = "APPFORGE AI studio hero",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x6607060D),
                                        Color(0xE60D091D),
                                    )
                                )
                            )
                            .padding(18.dp),
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.BottomStart),
                        ) {
                            GoldBadge("APPFORGE AI PRO STUDIO")
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Spacer(Modifier.height(10.dp))
                            val credits = user?.aiCredits ?: 250
                            val maxCredits = (user?.maxCredits ?: 250).coerceAtLeast(1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = strings.aiCredits,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFDCD6F7),
                                )
                                Text(
                                    text = "$credits / $maxCredits",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.goldAccent,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { credits.toFloat() / maxCredits.toFloat() },
                                color = extras.goldAccent,
                                trackColor = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                }
            }
        }

        // Sample AI Notice
        item {
            AiNoticeBanner()
        }

        // Stats Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = strings.totalProjects,
                    value = projects.size.toString(),
                    icon = Icons.Default.FolderCopy,
                    accentColor = ElectricVioletBright,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = strings.androidApps,
                    value = androidCount.toString(),
                    icon = Icons.Default.Android,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = strings.websites,
                    value = websiteCount.toString(),
                    icon = Icons.Default.Language,
                    accentColor = CyanInfo,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Primary Creation Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassCard(
                    onClick = onCreateApp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_create_app_card"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(extras.primaryGradient),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Android, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(strings.createNewApp, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Kotlin / Java APK & AAB",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                GlassCard(
                    onClick = onCreateWebsite,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_create_website_card"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(extras.goldGradient),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = Color(0xFF140D24))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(strings.createNewWebsite, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "HTML, CSS, JS & React",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Quick Shortcuts: Templates + Build Center
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassCard(
                    onClick = onOpenTemplates,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_templates_button"),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storefront, null, tint = extras.goldAccent)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.templates, style = MaterialTheme.typography.titleMedium)
                    }
                }
                GlassCard(
                    onClick = onOpenBuildCenter,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_build_center_button"),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Build, null, tint = ElectricVioletBright)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.buildCenter, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        // Featured Templates Carousel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.templates, style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onOpenTemplates) {
                    Text("Explore All")
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(TemplateCatalog.templates.take(5), key = { it.id }) { tpl ->
                    GlassCard(
                        onClick = { onSelectTemplate(tpl) },
                        modifier = Modifier.width(230.dp),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Image(
                            painter = painterResource(
                                id = if (tpl.isMobileArtwork) R.drawable.img_template_mobile else R.drawable.img_template_web
                            ),
                            contentDescription = tpl.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(105.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tpl.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.goldAccent,
                        )
                        Text(
                            text = tpl.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Recent Projects
        item {
            Text(strings.recentProjects, style = MaterialTheme.typography.titleLarge)
        }

        if (projects.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = extras.goldAccent,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("No projects forged yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap 'Create New App', 'Create New Website', or clone a template above to get started.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            items(projects.take(5), key = { it.id }) { project ->
                GlassCard(
                    onClick = { onOpenProject(project) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (project.platform == "ANDROID") EmeraldSuccess.copy(alpha = 0.16f)
                                    else CyanInfo.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (project.platform == "ANDROID") Icons.Default.Android else Icons.Default.Language,
                                contentDescription = project.platform,
                                tint = if (project.platform == "ANDROID") EmeraldSuccess else CyanInfo,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${project.technology} • ${project.category}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open project",
                            tint = extras.goldAccent,
                        )
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(strings.notifications, style = MaterialTheme.typography.headlineMedium)
                if (notifications.isEmpty()) {
                    Text(
                        "You're all caught up. No notifications yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    notifications.take(10).forEach { notif ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                            Text(notif.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                notif.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
