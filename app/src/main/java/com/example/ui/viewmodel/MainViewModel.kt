package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiGenerationRequest
import com.example.data.ai.AiRepository
import com.example.data.ai.CodeDiagnosticResult
import com.example.data.ai.SampleAiRepository
import com.example.data.local.BuildJobEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectSnapshotEntity
import com.example.data.local.SecurityAuditLogEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.UserEntity
import com.example.data.repository.AppTemplate
import com.example.data.repository.AuthRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.TemplateCatalog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GeneratorDraft(
    val platform: String = "ANDROID", // ANDROID | WEBSITE
    val name: String = "",
    val description: String = "",
    val packageName: String = "com.appforge.mydreamapp",
    val category: String = "Business",
    val technology: String = "Kotlin Compose",
    val designTheme: String = "Obsidian Purple",
    val features: Set<String> = setOf("Dark Mode", "Dashboard"),
)

data class WorkspaceUiState(
    val isGenerating: Boolean = false,
    val isBuilding: Boolean = false,
    val aiFeedback: String? = null,
    val codeExplanation: String? = null,
    val diagnosticResult: CodeDiagnosticResult? = null,
    val snackbarMessage: String? = null,
    val activeProjectId: String? = null,
    val previewTemplate: AppTemplate? = null,
    val previewTemplateFiles: List<ProjectFileEntity> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val currentUserId: String,
    private val authRepository: AuthRepository,
    private val projectRepository: ProjectRepository,
    private val aiRepository: AiRepository,
    private val prefs: PreferencesManager,
) : ViewModel() {

    val user: StateFlow<UserEntity?> = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val projects: StateFlow<List<ProjectEntity>> = projectRepository.observeProjects(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val buildJobs: StateFlow<List<BuildJobEntity>> = projectRepository.observeBuildJobs(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = projectRepository.observeNotifications(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tickets: StateFlow<List<SupportTicketEntity>> = projectRepository.observeTickets(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<SecurityAuditLogEntity>> = authRepository.observeAuditLogs(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val darkMode: StateFlow<Boolean> = prefs.darkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val languageCode: StateFlow<String> = prefs.languageCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "en")

    val workerEndpointUrl: StateFlow<String> = prefs.workerEndpointUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    // Admin streams
    val allUsersAdmin: StateFlow<List<UserEntity>> = authRepository.allUsersAdmin
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val hasAnyAdmin: StateFlow<Boolean> = authRepository.allUsersAdmin
        .map { users -> users.any { it.role == "ADMIN" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val allProjectsAdmin: StateFlow<List<ProjectEntity>> = projectRepository.observeAllProjectsAdmin()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allBuildsAdmin: StateFlow<List<BuildJobEntity>> = projectRepository.observeAllBuildJobsAdmin()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allTicketsAdmin: StateFlow<List<SupportTicketEntity>> = projectRepository.observeAllTicketsAdmin()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allAuditLogsAdmin: StateFlow<List<SecurityAuditLogEntity>> = authRepository.allAuditLogsAdmin
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _workspaceState = MutableStateFlow(WorkspaceUiState())
    val workspaceState: StateFlow<WorkspaceUiState> = _workspaceState.asStateFlow()

    private val _generatorDraft = MutableStateFlow(GeneratorDraft())
    val generatorDraft: StateFlow<GeneratorDraft> = _generatorDraft.asStateFlow()

    private val activeProjectIdFlow = MutableStateFlow<String?>(null)

    val activeProjectFiles: StateFlow<List<ProjectFileEntity>> = activeProjectIdFlow
        .flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList())
            else projectRepository.observeProjectFiles(pid, currentUserId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProjectSnapshots: StateFlow<List<ProjectSnapshotEntity>> = activeProjectIdFlow
        .flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList())
            else projectRepository.observeSnapshots(pid, currentUserId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectProject(projectId: String?) {
        activeProjectIdFlow.value = projectId
        _workspaceState.value = _workspaceState.value.copy(
            activeProjectId = projectId,
            codeExplanation = null,
            diagnosticResult = null,
        )
    }

    fun updateDraft(transform: (GeneratorDraft) -> GeneratorDraft) {
        _generatorDraft.value = transform(_generatorDraft.value)
    }

    fun setPlatformDraft(platform: String) {
        val defaultTech = if (platform == "WEBSITE") "HTML/CSS/JS" else "Kotlin Compose"
        val defaultCategory = if (platform == "WEBSITE") "Landing Pages" else "Business"
        val defaultPkg = if (platform == "WEBSITE") "my-dream-site.web" else "com.appforge.mydreamapp"
        _generatorDraft.value = _generatorDraft.value.copy(
            platform = platform,
            technology = defaultTech,
            category = defaultCategory,
            packageName = defaultPkg,
        )
    }

    fun generateProjectFromDraft(onCreated: (ProjectEntity) -> Unit) {
        val currentCredits = user.value?.aiCredits ?: 0
        if (currentCredits < 10) {
            showMessage("AI credit quota reached (10 credits required per project generation).")
            return
        }
        val draft = _generatorDraft.value
        val name = draft.name.trim().ifBlank {
            if (draft.platform == "WEBSITE") "My Forge Website" else "My Forge App"
        }
        viewModelScope.launch {
            _workspaceState.value = _workspaceState.value.copy(isGenerating = true, aiFeedback = null)
            val result = aiRepository.generateProject(
                AiGenerationRequest(
                    name = name,
                    description = draft.description,
                    packageName = draft.packageName,
                    platform = draft.platform,
                    technology = draft.technology,
                    category = draft.category,
                    designTheme = draft.designTheme,
                    features = draft.features.toList(),
                )
            )
            val created = projectRepository.createProjectWithFiles(
                userId = currentUserId,
                name = name,
                description = draft.description.ifBlank { "${draft.category} built with APPFORGE AI" },
                packageName = draft.packageName,
                platform = draft.platform,
                technology = draft.technology,
                category = draft.category,
                designTheme = draft.designTheme,
                features = draft.features.toList(),
                generatedFiles = result.files,
            )
            authRepository.deductAiCredit(currentUserId, amount = 10)
            activeProjectIdFlow.value = created.id
            _workspaceState.value = _workspaceState.value.copy(
                isGenerating = false,
                activeProjectId = created.id,
                aiFeedback = result.architectureSummary,
                snackbarMessage = "Created '${created.name}' (${result.files.size} files)",
            )
            onCreated(created)
        }
    }

    fun useTemplate(template: AppTemplate, onCreated: (ProjectEntity) -> Unit) {
        viewModelScope.launch {
            _workspaceState.value = _workspaceState.value.copy(isGenerating = true)
            val sampleRepo = aiRepository as? SampleAiRepository ?: SampleAiRepository()
            val files = TemplateCatalog.buildTemplateFiles(template, sampleRepo)
            val created = projectRepository.createProjectWithFiles(
                userId = currentUserId,
                name = template.title,
                description = template.description,
                packageName = template.packageName,
                platform = template.platform,
                technology = template.technology,
                category = template.category,
                designTheme = template.designTheme,
                features = template.features,
                generatedFiles = files,
            )
            activeProjectIdFlow.value = created.id
            _workspaceState.value = _workspaceState.value.copy(
                isGenerating = false,
                activeProjectId = created.id,
                snackbarMessage = "Cloned template '${template.title}'",
            )
            onCreated(created)
        }
    }

    fun customizeTemplateWithAi(template: AppTemplate) {
        _generatorDraft.value = GeneratorDraft(
            platform = template.platform,
            name = "${template.title} Custom",
            description = template.description,
            packageName = template.packageName,
            category = template.category,
            technology = template.technology,
            designTheme = template.designTheme,
            features = template.features.toSet(),
        )
    }

    fun previewTemplate(template: AppTemplate) {
        viewModelScope.launch {
            val sampleRepo = aiRepository as? SampleAiRepository ?: SampleAiRepository()
            val files = TemplateCatalog.buildTemplateFiles(template, sampleRepo).mapIndexed { idx, f ->
                ProjectFileEntity(
                    id = "preview_$idx",
                    projectId = template.id,
                    userId = currentUserId,
                    path = f.path,
                    content = f.content,
                    language = f.language,
                )
            }
            _workspaceState.value = _workspaceState.value.copy(
                previewTemplate = template,
                previewTemplateFiles = files,
            )
        }
    }

    fun closeTemplatePreview() {
        _workspaceState.value = _workspaceState.value.copy(
            previewTemplate = null,
            previewTemplateFiles = emptyList(),
        )
    }

    fun renameProject(project: ProjectEntity, newName: String) {
        viewModelScope.launch {
            projectRepository.renameProject(project, newName)
            showMessage("Renamed to $newName")
        }
    }

    fun duplicateProject(project: ProjectEntity) {
        viewModelScope.launch {
            val copy = projectRepository.duplicateProject(project, currentUserId)
            showMessage("Duplicated '${copy.name}'")
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            if (activeProjectIdFlow.value == projectId) {
                activeProjectIdFlow.value = null
            }
            projectRepository.deleteProject(projectId, currentUserId)
            showMessage("Project deleted")
        }
    }

    fun updateProjectConfig(project: ProjectEntity, pkg: String, vCode: Int, vName: String) {
        viewModelScope.launch {
            projectRepository.updateProjectConfig(project, pkg, vCode, vName)
                .onSuccess { showMessage("Updated Android project config") }
                .onFailure { showMessage(it.message ?: "Invalid configuration") }
        }
    }

    fun saveCodeFile(project: ProjectEntity, file: ProjectFileEntity, content: String) {
        viewModelScope.launch {
            projectRepository.saveFile(project, file, content, createSnapshot = true)
                .onSuccess { showMessage("Saved ${file.path} + snapshot") }
                .onFailure { showMessage(it.message ?: "Failed to save file") }
        }
    }

    fun addCodeFile(project: ProjectEntity, path: String, language: String) {
        viewModelScope.launch {
            val starter = when (language) {
                "kotlin" -> "package ${project.packageName}\n\n// New Kotlin module\n"
                "html" -> "<!DOCTYPE html>\n<html><body><h2>New Page</h2></body></html>\n"
                "css" -> "/* Custom stylesheet */\n"
                else -> "// New file: $path\n"
            }
            projectRepository.addNewFile(project, path, starter, language)
                .onSuccess { showMessage("Added $path") }
                .onFailure { showMessage(it.message ?: "Blocked unsafe file path") }
        }
    }

    fun deleteCodeFile(fileId: String) {
        viewModelScope.launch {
            projectRepository.deleteFile(fileId, currentUserId)
            showMessage("File removed")
        }
    }

    fun restoreSnapshot(project: ProjectEntity, snapshot: ProjectSnapshotEntity) {
        viewModelScope.launch {
            projectRepository.restoreSnapshot(project, snapshot)
            showMessage("Restored ${snapshot.versionLabel}")
        }
    }

    fun explainCode(file: ProjectFileEntity) {
        val currentCredits = user.value?.aiCredits ?: 0
        if (currentCredits < 2) {
            showMessage("Insufficient AI credits (2 required).")
            return
        }
        viewModelScope.launch {
            val explanation = aiRepository.explainCode(file.path, file.content)
            authRepository.deductAiCredit(currentUserId, amount = 2)
            _workspaceState.value = _workspaceState.value.copy(codeExplanation = explanation)
        }
    }

    fun scanAndFixCode(project: ProjectEntity, file: ProjectFileEntity, applyFix: Boolean) {
        viewModelScope.launch {
            val res = aiRepository.detectAndFixErrors(file.path, file.content, file.language)
            if (applyFix && res.fixedContent != file.content) {
                projectRepository.saveFile(project, file, res.fixedContent, createSnapshot = true)
            }
            _workspaceState.value = _workspaceState.value.copy(
                diagnosticResult = res,
                snackbarMessage = if (applyFix && res.issuesFound.isNotEmpty()) "Applied fixes to ${file.path}" else res.summary,
            )
        }
    }

    fun regenerateScreen(project: ProjectEntity, screenName: String, instructions: String) {
        val currentCredits = user.value?.aiCredits ?: 0
        if (currentCredits < 5) {
            showMessage("Insufficient AI credits (5 required).")
            return
        }
        viewModelScope.launch {
            _workspaceState.value = _workspaceState.value.copy(isGenerating = true)
            val existing = projectRepository.getFilesOnce(project.id, currentUserId)
            val updated = aiRepository.regenerateScreen(project, existing, screenName, instructions)
            updated.forEach { gen ->
                val match = existing.firstOrNull { it.path == gen.path }
                if (match != null) {
                    projectRepository.saveFile(project, match, gen.content, createSnapshot = true)
                } else {
                    projectRepository.addNewFile(project, gen.path, gen.content, gen.language)
                }
            }
            authRepository.deductAiCredit(currentUserId, amount = 5)
            _workspaceState.value = _workspaceState.value.copy(
                isGenerating = false,
                snackbarMessage = "Regenerated '$screenName' screen module",
            )
        }
    }

    fun clearAiOverlays() {
        _workspaceState.value = _workspaceState.value.copy(codeExplanation = null, diagnosticResult = null)
    }

    fun exportProjectZipToUri(context: Context, uri: Uri, project: ProjectEntity) {
        viewModelScope.launch {
            projectRepository.exportProjectZipToUri(context, uri, project, currentUserId)
                .onSuccess { bytes -> showMessage("Exported real ZIP archive (${bytes / 1024} KB)") }
                .onFailure { err -> showMessage("Export failed: ${err.message}") }
        }
    }

    fun shareProjectZip(context: Context, project: ProjectEntity, onReady: (java.io.File) -> Unit) {
        viewModelScope.launch {
            projectRepository.exportProjectZipToCache(context, project, currentUserId)
                .onSuccess(onReady)
                .onFailure { err -> showMessage("Export failed: ${err.message}") }
        }
    }

    fun runBuildVerification(
        project: ProjectEntity,
        buildType: String,
        signingAlias: String,
    ) {
        viewModelScope.launch {
            _workspaceState.value = _workspaceState.value.copy(isBuilding = true)
            val workerUrl = workerEndpointUrl.value
            val job = projectRepository.runPreFlightAndRecordBuild(
                project = project,
                userId = currentUserId,
                buildType = buildType,
                signingAlias = signingAlias,
                workerUrl = workerUrl,
            )
            _workspaceState.value = _workspaceState.value.copy(
                isBuilding = false,
                snackbarMessage = when (job.status) {
                    "FAILED" -> "Build verification failed — inspect logs"
                    else -> "Pre-flight verified ($buildType). Connect HTTPS worker or export Gradle ZIP."
                },
            )
        }
    }

    fun saveWorkerEndpoint(url: String) {
        viewModelScope.launch {
            prefs.setWorkerEndpointUrl(url)
                .onSuccess { clean ->
                    showMessage(if (clean.isBlank()) "Cleared build worker URL" else "Saved verified HTTPS worker endpoint")
                }
                .onFailure { err ->
                    showMessage(err.message ?: "Blocked unsafe worker endpoint")
                }
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch { projectRepository.markNotificationsRead(currentUserId) }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { prefs.setLanguageCode(code) }
    }

    fun updateProfile(
        fullName: String,
        bio: String,
        avatarPreset: Int,
        avatarUri: String?,
        notificationsEnabled: Boolean,
        buildAlertsEnabled: Boolean,
    ) {
        viewModelScope.launch {
            authRepository.updateProfile(
                uid = currentUserId,
                fullName = fullName,
                bio = bio,
                avatarPreset = avatarPreset,
                avatarUri = avatarUri,
                notificationsEnabled = notificationsEnabled,
                buildAlertsEnabled = buildAlertsEnabled,
            ).onSuccess { showMessage("Profile & preferences saved") }
        }
    }

    fun changePassword(current: String, next: String, confirm: String) {
        if (next != confirm) {
            showMessage("New passwords do not match")
            return
        }
        viewModelScope.launch {
            authRepository.changePassword(currentUserId, current, next)
                .onSuccess { showMessage("Password rotated & prior sessions revoked") }
                .onFailure { showMessage(it.message ?: "Password change failed") }
        }
    }

    fun setMfaEnabled(enabled: Boolean) {
        viewModelScope.launch {
            authRepository.setMfaEnabled(currentUserId, enabled)
                .onSuccess { showMessage(if (enabled) "Two-factor login enabled" else "Two-factor login disabled") }
                .onFailure { showMessage(it.message ?: "Failed to update MFA setting") }
        }
    }

    fun revokeAllSessions() {
        viewModelScope.launch {
            authRepository.revokeAllSessions(currentUserId)
        }
    }

    fun claimInitialAdmin(password: String) {
        viewModelScope.launch {
            authRepository.claimInitialAdmin(currentUserId, password)
                .onSuccess { showMessage("Workspace Admin role enabled for this account") }
                .onFailure { showMessage(it.message ?: "Unable to claim Admin role") }
        }
    }

    fun submitTicket(subject: String, category: String, description: String) {
        viewModelScope.launch {
            projectRepository.submitTicket(currentUserId, subject, category, description)
                .onSuccess { showMessage("Support ticket submitted") }
                .onFailure { showMessage(it.message ?: "Unable to submit ticket") }
        }
    }

    fun resolveTicketAdmin(ticketId: String, status: String) {
        if (user.value?.role != "ADMIN") {
            showMessage("Admin role required.")
            return
        }
        viewModelScope.launch {
            projectRepository.updateTicketStatusAdmin(ticketId, status)
            showMessage("Ticket marked $status")
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }

    fun deleteAccount() {
        viewModelScope.launch { authRepository.deleteAccount(currentUserId) }
    }

    fun showMessage(msg: String) {
        _workspaceState.value = _workspaceState.value.copy(snackbarMessage = msg)
    }

    fun clearSnackbar() {
        _workspaceState.value = _workspaceState.value.copy(snackbarMessage = null)
    }
}
