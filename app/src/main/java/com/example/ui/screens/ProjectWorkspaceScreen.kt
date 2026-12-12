package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ai.CodeDiagnosticResult
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.repository.AppTemplate
import com.example.ui.components.AiNoticeBanner
import com.example.ui.components.FilterPill
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldBadge
import com.example.ui.components.highlightSyntax
import com.example.ui.theme.ElectricVioletBright
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppForgeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectWorkspaceScreen(
    project: ProjectEntity,
    files: List<ProjectFileEntity>,
    codeExplanation: String?,
    diagnosticResult: CodeDiagnosticResult?,
    isGenerating: Boolean,
    onBack: () -> Unit,
    onSaveFile: (ProjectFileEntity, String) -> Unit,
    onAddFile: (String, String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onExplainCode: (ProjectFileEntity) -> Unit,
    onScanAndFix: (ProjectFileEntity, Boolean) -> Unit,
    onRegenerateScreen: (String, String) -> Unit,
    onUpdateConfig: (String, Int, String) -> Unit,
    onExportZip: () -> Unit,
    onShareZip: () -> Unit,
    onClearAiOverlays: () -> Unit,
) {
    BackHandler { onBack() }

    var activeMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Editor, 1 = Live Preview, 2 = Settings/Config
    var selectedFileId by rememberSaveable(project.id) { mutableStateOf<String?>(null) }
    var fileSearch by remember { mutableStateOf("") }
    var showAddFileDialog by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }

    val filteredFiles = remember(files, fileSearch) {
        if (fileSearch.isBlank()) files
        else files.filter { it.path.contains(fileSearch, ignoreCase = true) }
    }
    val selectedFile = remember(files, selectedFileId) {
        files.firstOrNull { it.id == selectedFileId } ?: files.firstOrNull()
    }
    var editorText by remember(selectedFile?.id, selectedFile?.content) {
        mutableStateOf(selectedFile?.content.orEmpty())
    }
    val hasUnsavedChanges = selectedFile != null && editorText != selectedFile.content

    Column(modifier = Modifier.fillMaxSize()) {
        // Workspace Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${project.platform} • ${files.size} files",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onShareZip) {
                Icon(Icons.Default.Share, contentDescription = "Share ZIP")
            }
            IconButton(onClick = onExportZip) {
                Icon(Icons.Default.Download, contentDescription = "Export ZIP")
            }
        }

        // Mode Switcher
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            SegmentedButton(
                selected = activeMode == 0,
                onClick = { activeMode = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                icon = { Icon(Icons.Default.Code, null, modifier = Modifier.size(16.dp)) },
            ) { Text("Editor") }
            SegmentedButton(
                selected = activeMode == 1,
                onClick = { activeMode = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                icon = { Icon(Icons.Default.Visibility, null, modifier = Modifier.size(16.dp)) },
            ) { Text("Preview") }
            SegmentedButton(
                selected = activeMode == 2,
                onClick = { activeMode = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                icon = { Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp)) },
            ) { Text("Config") }
        }

        Spacer(Modifier.height(10.dp))

        when (activeMode) {
            0 -> {
                // File Search & Actions Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = fileSearch,
                        onValueChange = { fileSearch = it },
                        placeholder = { Text("Filter files...") },
                        leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showAddFileDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add file")
                    }
                    IconButton(onClick = { showAiSheet = true }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI Assistant", tint = LocalAppForgeExtras.current.goldAccent)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // File Explorer Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    filteredFiles.forEach { file ->
                        val shortName = file.path.substringAfterLast('/')
                        FilterPill(
                            label = shortName,
                            selected = selectedFile?.id == file.id,
                            onClick = { selectedFileId = file.id },
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (selectedFile != null) {
                    // Editor Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = selectedFile.path,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    // Simple code formatter: trim trailing spaces & normalize blank lines
                                    editorText = editorText.lines()
                                        .joinToString("\n") { it.trimEnd() }
                                        .replace(Regex("\n{3,}"), "\n\n")
                                }
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = "Format code", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onScanAndFix(selectedFile, false) }) {
                                Icon(Icons.Default.BugReport, contentDescription = "Scan errors", modifier = Modifier.size(18.dp))
                            }
                            if (files.size > 1) {
                                IconButton(onClick = { onDeleteFile(selectedFile.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete file", modifier = Modifier.size(18.dp))
                                }
                            }
                            Button(
                                onClick = { onSaveFile(selectedFile, editorText) },
                                enabled = hasUnsavedChanges,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (hasUnsavedChanges) "Save" else "Saved")
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Syntax-highlighted Code Editor Pane
                    val extras = LocalAppForgeExtras.current
                    val syntaxTransformation = remember(selectedFile.language) {
                        VisualTransformation { text ->
                            TransformedText(
                                highlightSyntax(text.text, selectedFile.language),
                                OffsetMapping.Identity,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(extras.codeBackground)
                            .border(1.dp, extras.glassBorder, RoundedCornerShape(16.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    ) {
                        val lineCount = remember(editorText) { editorText.lines().size.coerceAtLeast(1) }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(end = 12.dp),
                                horizontalAlignment = Alignment.End,
                            ) {
                                for (line in 1..lineCount) {
                                    Text(
                                        text = line.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 19.sp,
                                        color = Color(0xFF6B6588),
                                    )
                                }
                            }
                            BasicTextField(
                                value = editorText,
                                onValueChange = { editorText = it },
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp,
                                    color = Color(0xFFEAE6FF),
                                ),
                                cursorBrush = SolidColor(extras.goldAccent),
                                visualTransformation = syntaxTransformation,
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                            )
                        }
                    }
                }
            }

            1 -> {
                LivePreviewPane(
                    platform = project.platform,
                    projectName = project.name,
                    category = project.category,
                    description = project.description,
                    featuresCsv = project.featuresCsv,
                    files = files,
                    modifier = Modifier.weight(1f),
                )
            }

            2 -> {
                ProjectConfigPane(
                    project = project,
                    onUpdateConfig = onUpdateConfig,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showAddFileDialog) {
        var newPath by remember { mutableStateOf("") }
        var lang by remember { mutableStateOf(if (project.platform == "WEBSITE") "html" else "kotlin") }
        AlertDialog(
            onDismissRequest = { showAddFileDialog = false },
            title = { Text("Create New File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPath,
                        onValueChange = { newPath = it },
                        label = { Text("Relative File Path") },
                        placeholder = {
                            Text(if (project.platform == "WEBSITE") "about.html" else "app/src/main/java/DetailScreen.kt")
                        },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("kotlin", "xml", "html", "css", "js").forEach { l ->
                            FilterPill(l, lang == l, { lang = l })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPath.isNotBlank()) {
                        onAddFile(newPath, lang)
                    }
                    showAddFileDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddFileDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showAiSheet && selectedFile != null) {
        var screenName by remember { mutableStateOf("Analytics") }
        var screenPrompt by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = {
            showAiSheet = false
            onClearAiOverlays()
        }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("AI Code Assistant", style = MaterialTheme.typography.headlineMedium)
                AiNoticeBanner()

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onExplainCode(selectedFile) },
                        modifier = Modifier.weight(1f),
                    ) { Text("Explain Code") }
                    OutlinedButton(
                        onClick = { onScanAndFix(selectedFile, true) },
                        modifier = Modifier.weight(1f),
                    ) { Text("Auto-Fix Errors") }
                }

                if (!codeExplanation.isNullOrBlank()) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        Text(codeExplanation, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                diagnosticResult?.let { diag ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        Text(diag.summary, style = MaterialTheme.typography.titleMedium)
                        diag.issuesFound.forEach { issue ->
                            Text("• $issue", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Text("Regenerate / Add Screen", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = screenName,
                    onValueChange = { screenName = it },
                    label = { Text("Screen or Section Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = screenPrompt,
                    onValueChange = { screenPrompt = it },
                    label = { Text("Instructions") },
                    placeholder = { Text("e.g., Add interactive analytics cards and CTA button") },
                    modifier = Modifier.fillMaxWidth(),
                )
                ForgeGradientButton(
                    text = "Regenerate Screen",
                    icon = Icons.Default.Refresh,
                    isLoading = isGenerating,
                    onClick = {
                        onRegenerateScreen(screenName, screenPrompt)
                        showAiSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LivePreviewPane(
    platform: String,
    projectName: String,
    category: String,
    description: String,
    featuresCsv: String,
    files: List<ProjectFileEntity>,
    modifier: Modifier = Modifier,
) {
    var viewportMode by rememberSaveable { mutableStateOf("MOBILE") } // DESKTOP | TABLET | MOBILE
    val extras = LocalAppForgeExtras.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (platform == "WEBSITE") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                FilterPill("Desktop", viewportMode == "DESKTOP", { viewportMode = "DESKTOP" })
                Spacer(Modifier.width(8.dp))
                FilterPill("Tablet", viewportMode == "TABLET", { viewportMode = "TABLET" })
                Spacer(Modifier.width(8.dp))
                FilterPill("Mobile", viewportMode == "MOBILE", { viewportMode = "MOBILE" })
            }
            Spacer(Modifier.height(10.dp))

            val htmlContent = remember(files, projectName, description) {
                val safeTitle = com.example.data.security.InputSanitizer.escapeHtml(projectName)
                val safeDesc = com.example.data.security.InputSanitizer.escapeHtml(description)
                val html = files.firstOrNull { it.path.endsWith(".html") }?.content
                    ?: "<html><head></head><body><h2>$safeTitle</h2><p>$safeDesc</p></body></html>"
                val css = files.firstOrNull { it.path.endsWith(".css") }?.content.orEmpty()
                val js = files.firstOrNull { it.path.endsWith(".js") }?.content.orEmpty()
                val cspMeta = "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; img-src data:;\">"
                val merged = html
                    .replace("<link rel=\"stylesheet\" href=\"styles.css\">", "<style>$css</style>")
                    .replace("<script src=\"app.js\"></script>", "<script>$js</script>")
                if (merged.contains("<head>", ignoreCase = true) && !merged.contains("Content-Security-Policy", ignoreCase = true)) {
                    merged.replaceFirst("<head>", "<head>\n  $cspMeta", ignoreCase = true)
                } else {
                    merged
                }
            }

            val widthFraction = when (viewportMode) {
                "MOBILE" -> 0.72f
                "TABLET" -> 0.88f
                else -> 1f
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(widthFraction)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.dp, extras.glassBorder, RoundedCornerShape(18.dp)),
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    // Block all external URL navigations from sandboxed local preview
                                    return true
                                }

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): WebResourceResponse? {
                                    val scheme = request?.url?.scheme?.lowercase()
                                    if (scheme != null && scheme != "data" && scheme != "about") {
                                        return WebResourceResponse(
                                            "text/plain",
                                            "utf-8",
                                            ByteArrayInputStream(ByteArray(0)),
                                        )
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = false
                                allowFileAccess = false
                                allowContentAccess = false
                                @Suppress("DEPRECATION")
                                allowFileAccessFromFileURLs = false
                                @Suppress("DEPRECATION")
                                allowUniversalAccessFromFileURLs = false
                                javaScriptCanOpenWindowsAutomatically = false
                                setSupportMultipleWindows(false)
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                databaseEnabled = false
                            }
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL("about:blank", htmlContent, "text/html", "UTF-8", null)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            // Interactive Android Mobile Simulator Preview
            val features = remember(featuresCsv) {
                featuresCsv.split(",").filter { it.isNotBlank() }.ifEmpty { listOf("Dashboard", "Activity", "Settings") }
            }
            var simTab by rememberSaveable { mutableIntStateOf(0) }

            GoldBadge("Interactive Android Screen Preview", icon = Icons.Default.PhoneAndroid)
            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .width(310.dp)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xFF0E0B1A))
                    .border(3.dp, extras.goldAccent.copy(alpha = 0.55f), RoundedCornerShape(30.dp)),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Simulated status notch bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1A1333))
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f)),
                        )
                    }

                    // Simulated App Content
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = projectName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "$category • Screen ${simTab + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.goldAccent,
                        )
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFC5BFE0),
                        )

                        when (simTab) {
                            0 -> {
                                features.forEach { feat ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF211742))
                                            .padding(14.dp),
                                    ) {
                                        Text(feat, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                            1 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF211742))
                                        .padding(16.dp),
                                ) {
                                    Column {
                                        Text("Generated Source Files", color = extras.goldAccent, style = MaterialTheme.typography.labelMedium)
                                        Spacer(Modifier.height(6.dp))
                                        files.forEach { f ->
                                            Text("• ${f.path}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(EmeraldSuccess.copy(alpha = 0.18f))
                                        .padding(16.dp),
                                ) {
                                    Text(
                                        "Navigation testing active. Tap tabs below to verify screen transitions.",
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }

                    // Simulated Bottom Nav
                    NavigationBar(containerColor = Color(0xFF17112B)) {
                        listOf("Home", "Modules", "More").forEachIndexed { idx, label ->
                            NavigationBarItem(
                                selected = simTab == idx,
                                onClick = { simTab = idx },
                                icon = { Icon(Icons.Default.PhoneAndroid, null, modifier = Modifier.size(18.dp)) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectConfigPane(
    project: ProjectEntity,
    onUpdateConfig: (String, Int, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var packageName by remember(project.id) { mutableStateOf(project.packageName) }
    var versionCode by remember(project.id) { mutableStateOf(project.versionCode.toString()) }
    var versionName by remember(project.id) { mutableStateOf(project.versionName) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (project.platform == "WEBSITE") "Website SEO & Hosting Config" else "Android Manifest & Gradle Config",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = packageName,
                onValueChange = { packageName = it },
                label = { Text(if (project.platform == "WEBSITE") "Domain / Slug" else "Application Package ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = versionCode,
                    onValueChange = { versionCode = it.filter(Char::isDigit) },
                    label = { Text("Version Code") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = versionName,
                    onValueChange = { versionName = it },
                    label = { Text("Version Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(16.dp))
            ForgeGradientButton(
                text = "Save Configuration",
                onClick = {
                    onUpdateConfig(packageName, versionCode.toIntOrNull() ?: 1, versionName)
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun TemplatePreviewDialog(
    template: AppTemplate,
    files: List<ProjectFileEntity>,
    onDismiss: () -> Unit,
    onUseTemplate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Preview: ${template.title}") },
        text = {
            Box(modifier = Modifier.height(420.dp)) {
                LivePreviewPane(
                    platform = template.platform,
                    projectName = template.title,
                    category = template.category,
                    description = template.description,
                    featuresCsv = template.features.joinToString(","),
                    files = files,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onUseTemplate) { Text("Use Template") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
