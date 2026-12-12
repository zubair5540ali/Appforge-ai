package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.AiNoticeBanner
import com.example.ui.components.FilterPill
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.viewmodel.GeneratorDraft

private val ANDROID_CATEGORIES = listOf(
    "Education",
    "Islamic Applications",
    "Business",
    "Shopping",
    "Social Applications",
    "Utility Tools",
    "Productivity",
    "Entertainment",
    "Games",
)

private val WEBSITE_CATEGORIES = listOf(
    "Business",
    "Portfolio",
    "E-commerce",
    "Educational",
    "Landing Pages",
    "Blogs",
    "Custom Websites",
)

private val DESIGN_PRESETS = listOf(
    "Obsidian Purple",
    "Royal Gold",
    "Minimalist Light",
    "Emerald Modern",
)

private val FEATURE_OPTIONS = listOf(
    "Authentication UI",
    "Cloud Sync Ready",
    "Dark Mode",
    "Search & Filters",
    "Push Alerts",
    "Analytics Charts",
    "Offline Cache",
    "SEO & Meta",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateGeneratorScreen(
    draft: GeneratorDraft,
    isGenerating: Boolean,
    aiFeedback: String?,
    onSetPlatform: (String) -> Unit,
    onUpdateDraft: ((GeneratorDraft) -> GeneratorDraft) -> Unit,
    onGenerate: () -> Unit,
    onOpenTemplates: () -> Unit,
) {
    val categories = if (draft.platform == "WEBSITE") WEBSITE_CATEGORIES else ANDROID_CATEGORIES
    val techOptions = if (draft.platform == "WEBSITE") {
        listOf("HTML/CSS/JS", "React JSX")
    } else {
        listOf("Kotlin Compose", "Java XML")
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
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Studio Generator", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Describe your app or website and synthesize a full project",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = onOpenTemplates) {
                    Icon(Icons.Default.Storefront, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Templates")
                }
            }
        }

        item {
            AiNoticeBanner()
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = draft.platform == "ANDROID",
                    onClick = { onSetPlatform("ANDROID") },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Default.Android, null) },
                ) {
                    Text("Android App")
                }
                SegmentedButton(
                    selected = draft.platform == "WEBSITE",
                    onClick = { onSetPlatform("WEBSITE") },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Default.Language, null) },
                ) {
                    Text("Website")
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Project Identity", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { value -> onUpdateDraft { it.copy(name = value) } },
                    label = { Text(if (draft.platform == "WEBSITE") "Website Name" else "Application Name") },
                    placeholder = { Text(if (draft.platform == "WEBSITE") "e.g., NovaSaaS" else "e.g., Quran Companion") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generator_name_input"),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft.packageName,
                    onValueChange = { value -> onUpdateDraft { it.copy(packageName = value) } },
                    label = { Text(if (draft.platform == "WEBSITE") "Domain / Project Slug" else "Android Package Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft.description,
                    onValueChange = { value -> onUpdateDraft { it.copy(description = value) } },
                    label = { Text("Natural-Language Prompt & Description") },
                    placeholder = {
                        Text("Describe screens, workflows, target audience, and visual style...")
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generator_prompt_input"),
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Category", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { cat ->
                        FilterPill(
                            label = cat,
                            selected = draft.category == cat,
                            onClick = { onUpdateDraft { it.copy(category = cat) } },
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("Programming Technology", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    techOptions.forEach { tech ->
                        FilterPill(
                            label = tech,
                            selected = draft.technology == tech,
                            onClick = { onUpdateDraft { it.copy(technology = tech) } },
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("Preferred Design Style", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DESIGN_PRESETS.forEach { style ->
                        FilterPill(
                            label = style,
                            selected = draft.designTheme == style,
                            onClick = { onUpdateDraft { it.copy(designTheme = style) } },
                        )
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Required Features", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FEATURE_OPTIONS.forEach { feat ->
                        val selected = feat in draft.features
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdateDraft { d ->
                                    val next = if (selected) d.features - feat else d.features + feat
                                    d.copy(features = next)
                                }
                            },
                            label = { Text(feat) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Check, null) }
                            } else null,
                        )
                    }
                }
            }
        }

        if (!aiFeedback.isNullOrBlank()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Architecture Result", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(aiFeedback, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            ForgeGradientButton(
                text = if (draft.platform == "WEBSITE") "Generate Website Project" else "Generate Android App",
                icon = Icons.Default.AutoAwesome,
                isLoading = isGenerating,
                onClick = onGenerate,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generator_submit_button"),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
