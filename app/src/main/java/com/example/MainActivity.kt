package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.SampleAiRepository
import com.example.data.local.AppForgeDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.ProjectEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.ProjectRepository
import com.example.ui.components.ForgeBackground
import com.example.ui.components.GoldBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AuthFlowHost
import com.example.ui.screens.BuildCenterScreen
import com.example.ui.screens.CreateGeneratorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileSettingsSupportScreen
import com.example.ui.screens.ProjectWorkspaceScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.TemplateMarketplaceScreen
import com.example.ui.screens.TemplatePreviewDialog
import com.example.ui.theme.AppForgeTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefs = remember(context) { PreferencesManager(context.applicationContext) }
            val darkMode by prefs.darkMode.collectAsStateWithLifecycle(initialValue = true)
            val langCode by prefs.languageCode.collectAsStateWithLifecycle(initialValue = "en")
            val language = remember(langCode) { AppLanguage.fromCode(langCode) }
            val strings = remember(language) { stringsFor(language) }

            CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalLayoutDirection provides language.layoutDirection,
            ) {
                AppForgeTheme(darkTheme = darkMode) {
                    AppForgeRoot(prefs = prefs)
                }
            }
        }
    }
}

@Composable
private fun AppForgeRoot(prefs: PreferencesManager) {
    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = AppForgeDatabase.getInstance(app).appForgeDao()
                AuthViewModel(AuthRepository(dao, prefs), prefs)
            }
        }
    )

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(900)
        showSplash = false
    }

    val onboardingDone by authViewModel.onboardingDone.collectAsStateWithLifecycle()
    val sessionUid by authViewModel.sessionUid.collectAsStateWithLifecycle()
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            showSplash -> SplashScreen()
            !onboardingDone -> OnboardingScreen(onFinish = authViewModel::completeOnboarding)
            sessionUid.isNullOrBlank() || currentUser == null -> AuthFlowHost(
                viewModel = authViewModel,
                uiState = authUiState,
            )
            else -> {
                val uid = sessionUid!!
                key(uid) {
                    AuthenticatedStudioShell(currentUserId = uid, prefs = prefs)
                }
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_art),
                    contentDescription = "APPFORGE AI Logo",
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(26.dp)),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "APPFORGE AI",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                GoldBadge("Build Your Dream App with AI")
            }
        }
    }
}

private enum class BottomTab(
    val index: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(0, Icons.Filled.Home, Icons.Outlined.Home),
    PROJECTS(1, Icons.Filled.Folder, Icons.Outlined.Folder),
    CREATE(2, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    BUILD(3, Icons.Filled.Build, Icons.Outlined.Build),
    PROFILE(4, Icons.Filled.Person, Icons.Outlined.Person),
}

private sealed interface OverlayDestination {
    data object None : OverlayDestination
    data object Templates : OverlayDestination
    data class Workspace(val projectId: String) : OverlayDestination
}

@Composable
private fun AuthenticatedStudioShell(
    currentUserId: String,
    prefs: PreferencesManager,
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = AppForgeDatabase.getInstance(app).appForgeDao()
                MainViewModel(
                    currentUserId = currentUserId,
                    authRepository = AuthRepository(dao, prefs),
                    projectRepository = ProjectRepository(dao),
                    aiRepository = SampleAiRepository(),
                    prefs = prefs,
                )
            }
        }
    )

    val user by mainViewModel.user.collectAsStateWithLifecycle()
    val projects by mainViewModel.projects.collectAsStateWithLifecycle()
    val buildJobs by mainViewModel.buildJobs.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val tickets by mainViewModel.tickets.collectAsStateWithLifecycle()
    val darkMode by mainViewModel.darkMode.collectAsStateWithLifecycle()
    val langCode by mainViewModel.languageCode.collectAsStateWithLifecycle()
    val workerUrl by mainViewModel.workerEndpointUrl.collectAsStateWithLifecycle()
    val workspaceState by mainViewModel.workspaceState.collectAsStateWithLifecycle()
    val draft by mainViewModel.generatorDraft.collectAsStateWithLifecycle()
    val activeFiles by mainViewModel.activeProjectFiles.collectAsStateWithLifecycle()
    val activeSnapshots by mainViewModel.activeProjectSnapshots.collectAsStateWithLifecycle()

    val allUsersAdmin by mainViewModel.allUsersAdmin.collectAsStateWithLifecycle()
    val hasAnyAdmin by mainViewModel.hasAnyAdmin.collectAsStateWithLifecycle()
    val allProjectsAdmin by mainViewModel.allProjectsAdmin.collectAsStateWithLifecycle()
    val allBuildsAdmin by mainViewModel.allBuildsAdmin.collectAsStateWithLifecycle()
    val allTicketsAdmin by mainViewModel.allTicketsAdmin.collectAsStateWithLifecycle()
    val auditLogs by mainViewModel.auditLogs.collectAsStateWithLifecycle()
    val allAuditLogsAdmin by mainViewModel.allAuditLogsAdmin.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var profileInitialSection by rememberSaveable { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<OverlayDestination>(OverlayDestination.None) }
    var pendingExportProject by remember { mutableStateOf<ProjectEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(workspaceState.snackbarMessage) {
        workspaceState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearSnackbar()
        }
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val project = pendingExportProject
        if (uri != null && project != null) {
            mainViewModel.exportProjectZipToUri(context, uri, project)
        }
        pendingExportProject = null
    }

    fun triggerExportZip(project: ProjectEntity) {
        pendingExportProject = project
        val safeName = project.name.lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        createZipLauncher.launch("${safeName}_appforge.zip")
    }

    fun triggerShareZip(project: ProjectEntity) {
        mainViewModel.shareProjectZip(context, project) { file ->
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Export ${project.name} Source"))
        }
    }

    BackHandler(enabled = overlay !is OverlayDestination.None) {
        overlay = OverlayDestination.None
    }

    val tabLabels = listOf(
        strings.navHome,
        strings.navProjects,
        strings.navCreate,
        strings.navBuild,
        strings.navProfile,
    )

    ForgeBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && overlay is OverlayDestination.None) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            BottomTab.entries.forEach { tab ->
                                val selected = activeTab == tab.index
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab.index == 4) profileInitialSection = 0
                                        activeTab = tab.index
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabels[tab.index],
                                        )
                                    },
                                    label = { Text(tabLabels[tab.index], maxLines = 1) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail && overlay is OverlayDestination.None) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        ) {
                            Spacer(Modifier.height(12.dp))
                            BottomTab.entries.forEach { tab ->
                                val selected = activeTab == tab.index
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab.index == 4) profileInitialSection = 0
                                        activeTab = tab.index
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabels[tab.index],
                                        )
                                    },
                                    label = { Text(tabLabels[tab.index]) },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (val currentOverlay = overlay) {
                            is OverlayDestination.Templates -> {
                                TemplateMarketplaceScreen(
                                    onBack = { overlay = OverlayDestination.None },
                                    onPreviewTemplate = mainViewModel::previewTemplate,
                                    onUseTemplate = { tpl ->
                                        mainViewModel.useTemplate(tpl) { created ->
                                            overlay = OverlayDestination.Workspace(created.id)
                                        }
                                    },
                                    onCustomizeTemplate = { tpl ->
                                        mainViewModel.customizeTemplateWithAi(tpl)
                                        overlay = OverlayDestination.None
                                        activeTab = 2
                                    },
                                )
                            }

                            is OverlayDestination.Workspace -> {
                                val proj = projects.firstOrNull { it.id == currentOverlay.projectId }
                                if (proj != null) {
                                    ProjectWorkspaceScreen(
                                        project = proj,
                                        files = activeFiles,
                                        codeExplanation = workspaceState.codeExplanation,
                                        diagnosticResult = workspaceState.diagnosticResult,
                                        isGenerating = workspaceState.isGenerating,
                                        onBack = { overlay = OverlayDestination.None },
                                        onSaveFile = { file, content -> mainViewModel.saveCodeFile(proj, file, content) },
                                        onAddFile = { path, lang -> mainViewModel.addCodeFile(proj, path, lang) },
                                        onDeleteFile = mainViewModel::deleteCodeFile,
                                        onExplainCode = mainViewModel::explainCode,
                                        onScanAndFix = { file, apply -> mainViewModel.scanAndFixCode(proj, file, apply) },
                                        onRegenerateScreen = { name, inst -> mainViewModel.regenerateScreen(proj, name, inst) },
                                        onUpdateConfig = { pkg, vc, vn -> mainViewModel.updateProjectConfig(proj, pkg, vc, vn) },
                                        onExportZip = { triggerExportZip(proj) },
                                        onShareZip = { triggerShareZip(proj) },
                                        onClearAiOverlays = mainViewModel::clearAiOverlays,
                                    )
                                } else {
                                    overlay = OverlayDestination.None
                                }
                            }

                            OverlayDestination.None -> {
                                when (activeTab) {
                                    0 -> DashboardScreen(
                                        user = user,
                                        projects = projects,
                                        notifications = notifications,
                                        onCreateApp = {
                                            mainViewModel.setPlatformDraft("ANDROID")
                                            activeTab = 2
                                        },
                                        onCreateWebsite = {
                                            mainViewModel.setPlatformDraft("WEBSITE")
                                            activeTab = 2
                                        },
                                        onOpenTemplates = { overlay = OverlayDestination.Templates },
                                        onOpenBuildCenter = { activeTab = 3 },
                                        onOpenSupport = {
                                            profileInitialSection = 1
                                            activeTab = 4
                                        },
                                        onOpenProject = { proj ->
                                            mainViewModel.selectProject(proj.id)
                                            overlay = OverlayDestination.Workspace(proj.id)
                                        },
                                        onSelectTemplate = { tpl ->
                                            mainViewModel.previewTemplate(tpl)
                                        },
                                        onMarkNotificationsRead = mainViewModel::markNotificationsRead,
                                    )

                                    1 -> ProjectsScreen(
                                        projects = projects,
                                        snapshots = activeSnapshots,
                                        onSelectForHistory = { proj -> mainViewModel.selectProject(proj.id) },
                                        onOpenEditor = { proj ->
                                            mainViewModel.selectProject(proj.id)
                                            overlay = OverlayDestination.Workspace(proj.id)
                                        },
                                        onOpenBuild = { activeTab = 3 },
                                        onRename = mainViewModel::renameProject,
                                        onDuplicate = mainViewModel::duplicateProject,
                                        onDelete = { proj -> mainViewModel.deleteProject(proj.id) },
                                        onExportZip = { proj -> triggerExportZip(proj) },
                                        onRestoreSnapshot = mainViewModel::restoreSnapshot,
                                        onCreateNew = { activeTab = 2 },
                                    )

                                    2 -> CreateGeneratorScreen(
                                        draft = draft,
                                        isGenerating = workspaceState.isGenerating,
                                        aiFeedback = workspaceState.aiFeedback,
                                        onSetPlatform = mainViewModel::setPlatformDraft,
                                        onUpdateDraft = mainViewModel::updateDraft,
                                        onGenerate = {
                                            mainViewModel.generateProjectFromDraft { created ->
                                                overlay = OverlayDestination.Workspace(created.id)
                                            }
                                        },
                                        onOpenTemplates = { overlay = OverlayDestination.Templates },
                                    )

                                    3 -> BuildCenterScreen(
                                        projects = projects,
                                        buildJobs = buildJobs,
                                        workerEndpointUrl = workerUrl,
                                        isBuilding = workspaceState.isBuilding,
                                        onRunVerification = mainViewModel::runBuildVerification,
                                        onExportGradleZip = { proj -> triggerExportZip(proj) },
                                        onSaveWorkerUrl = mainViewModel::saveWorkerEndpoint,
                                    )

                                    4 -> ProfileSettingsSupportScreen(
                                        initialSection = profileInitialSection,
                                        user = user,
                                        darkMode = darkMode,
                                        languageCode = langCode,
                                        tickets = tickets,
                                        auditLogs = auditLogs,
                                        hasAnyAdmin = hasAnyAdmin,
                                        allUsersAdmin = allUsersAdmin,
                                        allProjectsAdmin = allProjectsAdmin,
                                        allBuildsAdmin = allBuildsAdmin,
                                        allTicketsAdmin = allTicketsAdmin,
                                        allAuditLogsAdmin = allAuditLogsAdmin,
                                        onToggleDarkMode = mainViewModel::toggleDarkMode,
                                        onSelectLanguage = mainViewModel::setLanguage,
                                        onUpdateProfile = mainViewModel::updateProfile,
                                        onChangePassword = mainViewModel::changePassword,
                                        onToggleMfa = mainViewModel::setMfaEnabled,
                                        onRevokeAllSessions = mainViewModel::revokeAllSessions,
                                        onClaimAdmin = mainViewModel::claimInitialAdmin,
                                        onSubmitTicket = mainViewModel::submitTicket,
                                        onResolveTicketAdmin = mainViewModel::resolveTicketAdmin,
                                        onLogout = mainViewModel::logout,
                                        onDeleteAccount = mainViewModel::deleteAccount,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    workspaceState.previewTemplate?.let { tpl ->
        TemplatePreviewDialog(
            template = tpl,
            files = workspaceState.previewTemplateFiles,
            onDismiss = mainViewModel::closeTemplatePreview,
            onUseTemplate = {
                mainViewModel.closeTemplatePreview()
                mainViewModel.useTemplate(tpl) { created ->
                    overlay = OverlayDestination.Workspace(created.id)
                }
            },
        )
    }
}
