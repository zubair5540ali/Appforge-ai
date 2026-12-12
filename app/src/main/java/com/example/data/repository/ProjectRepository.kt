package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.ai.GeneratedFile
import com.example.data.local.AppForgeDao
import com.example.data.local.BuildJobEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectSnapshotEntity
import com.example.data.local.SecurityAuditLogEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.security.InputSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class PreFlightReport(
    val passed: Boolean,
    val logs: String,
    val errors: List<String>,
)

class ProjectRepository(private val dao: AppForgeDao) {

    fun observeProjects(userId: String): Flow<List<ProjectEntity>> = dao.observeProjects(userId)

    fun observeAllProjectsAdmin(): Flow<List<ProjectEntity>> = dao.observeAllProjectsAdmin()

    fun observeProjectFiles(projectId: String, userId: String): Flow<List<ProjectFileEntity>> =
        dao.observeProjectFiles(projectId, userId)

    fun observeSnapshots(projectId: String, userId: String): Flow<List<ProjectSnapshotEntity>> =
        dao.observeSnapshots(projectId, userId)

    fun observeBuildJobs(userId: String): Flow<List<BuildJobEntity>> = dao.observeBuildJobs(userId)

    fun observeAllBuildJobsAdmin(): Flow<List<BuildJobEntity>> = dao.observeAllBuildJobsAdmin()

    fun observeNotifications(userId: String): Flow<List<NotificationEntity>> =
        dao.observeNotifications(userId)

    fun observeTickets(userId: String): Flow<List<SupportTicketEntity>> = dao.observeTickets(userId)

    fun observeAllTicketsAdmin(): Flow<List<SupportTicketEntity>> = dao.observeAllTicketsAdmin()

    suspend fun createProjectWithFiles(
        userId: String,
        name: String,
        description: String,
        packageName: String,
        platform: String,
        technology: String,
        category: String,
        designTheme: String,
        features: List<String>,
        generatedFiles: List<GeneratedFile>,
    ): ProjectEntity {
        val projectId = "prj_${UUID.randomUUID().toString().take(12)}"
        val now = System.currentTimeMillis()
        val safeName = InputSanitizer.sanitizePromptInput(name, 80).text.ifBlank { "ForgeProject" }
        val safeDesc = InputSanitizer.sanitizePromptInput(description, 1000).text
        val project = ProjectEntity(
            id = projectId,
            userId = userId,
            name = safeName,
            description = safeDesc,
            packageName = packageName.trim(),
            platform = platform,
            technology = technology,
            category = category,
            designTheme = designTheme,
            featuresCsv = features.joinToString(","),
            createdAt = now,
            updatedAt = now,
        )
        dao.insertProject(project)
        val fileEntities = generatedFiles.take(MAX_FILES_PER_PROJECT).mapNotNull { f ->
            val cleanPath = InputSanitizer.sanitizeRelativeFilePath(f.path).getOrNull() ?: return@mapNotNull null
            ProjectFileEntity(
                id = "fil_${UUID.randomUUID().toString().take(12)}",
                projectId = projectId,
                userId = userId,
                path = cleanPath,
                content = f.content.take(MAX_FILE_BYTES),
                language = f.language,
                updatedAt = now,
            )
        }
        dao.insertFiles(fileEntities)
        saveSnapshot(
            projectId = projectId,
            userId = userId,
            versionLabel = "v1.0.0-init",
            summary = "Initial generated architecture (${fileEntities.size} files)",
            files = fileEntities,
        )
        dao.insertNotification(
            NotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(10)}",
                userId = userId,
                title = "Project Created: $safeName",
                message = "Generated ${fileEntities.size} files for $platform ($technology).",
                category = "AI",
            )
        )
        return project
    }

    suspend fun renameProject(project: ProjectEntity, newName: String) {
        val clean = InputSanitizer.sanitizePromptInput(newName, 80).text
        if (clean.isNotBlank()) {
            dao.updateProject(project.copy(name = clean, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun updateProjectConfig(
        project: ProjectEntity,
        packageName: String,
        versionCode: Int,
        versionName: String,
    ): Result<Unit> {
        val cleanPkg = packageName.trim()
        if (project.platform == "ANDROID" && !InputSanitizer.validateAndroidPackageName(cleanPkg)) {
            return Result.failure(IllegalArgumentException("Invalid Android package name (expected e.g. com.company.app)."))
        }
        val cleanVersionName = versionName.trim().take(24).ifBlank { project.versionName }
        dao.updateProject(
            project.copy(
                packageName = cleanPkg.ifBlank { project.packageName },
                versionCode = versionCode.coerceIn(1, 999_999),
                versionName = cleanVersionName,
                updatedAt = System.currentTimeMillis(),
            )
        )
        return Result.success(Unit)
    }

    suspend fun duplicateProject(project: ProjectEntity, userId: String): ProjectEntity {
        val existingFiles = dao.getProjectFiles(project.id, userId)
        return createProjectWithFiles(
            userId = userId,
            name = "${project.name} Copy",
            description = project.description,
            packageName = project.packageName,
            platform = project.platform,
            technology = project.technology,
            category = project.category,
            designTheme = project.designTheme,
            features = project.featuresCsv.split(",").filter { it.isNotBlank() },
            generatedFiles = existingFiles.map { GeneratedFile(it.path, it.content, it.language) },
        )
    }

    suspend fun deleteProject(projectId: String, userId: String) {
        dao.deleteProject(projectId, userId)
    }

    suspend fun saveFile(
        project: ProjectEntity,
        file: ProjectFileEntity,
        newContent: String,
        createSnapshot: Boolean = true,
    ): Result<Unit> {
        if (newContent.toByteArray(Charsets.UTF_8).size > MAX_FILE_BYTES) {
            return Result.failure(IllegalArgumentException("File exceeds maximum 512 KB source file size."))
        }
        val now = System.currentTimeMillis()
        dao.upsertFile(file.copy(content = newContent, updatedAt = now))
        dao.updateProject(project.copy(updatedAt = now))
        if (createSnapshot) {
            val allFiles = dao.getProjectFiles(project.id, project.userId)
            saveSnapshot(
                projectId = project.id,
                userId = project.userId,
                versionLabel = "v${project.versionName}-${(now % 10000)}",
                summary = "Edited ${file.path}",
                files = allFiles,
            )
        }
        return Result.success(Unit)
    }

    suspend fun addNewFile(project: ProjectEntity, path: String, content: String, language: String): Result<Unit> {
        val cleanResult = InputSanitizer.sanitizeRelativeFilePath(path)
        val cleanPath = cleanResult.getOrElse { err ->
            dao.insertAuditLog(
                SecurityAuditLogEntity(
                    id = "aud_${UUID.randomUUID().toString().take(12)}",
                    userId = project.userId,
                    eventType = "PATH_BLOCKED",
                    severity = "WARN",
                    summary = "Blocked unsafe project file path '${path.take(64)}': ${err.message}",
                )
            )
            return Result.failure(err)
        }
        val existingCount = dao.getProjectFiles(project.id, project.userId).size
        if (existingCount >= MAX_FILES_PER_PROJECT) {
            return Result.failure(IllegalStateException("Project file limit ($MAX_FILES_PER_PROJECT) reached."))
        }
        if (content.toByteArray(Charsets.UTF_8).size > MAX_FILE_BYTES) {
            return Result.failure(IllegalArgumentException("File content exceeds 512 KB limit."))
        }
        val now = System.currentTimeMillis()
        dao.upsertFile(
            ProjectFileEntity(
                id = "fil_${UUID.randomUUID().toString().take(12)}",
                projectId = project.id,
                userId = project.userId,
                path = cleanPath,
                content = content,
                language = language,
                updatedAt = now,
            )
        )
        dao.updateProject(project.copy(updatedAt = now))
        return Result.success(Unit)
    }

    suspend fun deleteFile(fileId: String, userId: String) {
        dao.deleteFile(fileId, userId)
    }

    private suspend fun saveSnapshot(
        projectId: String,
        userId: String,
        versionLabel: String,
        summary: String,
        files: List<ProjectFileEntity>,
    ) {
        val payload = files.joinToString("\n<<<APPFORGE_FILE_SPLIT>>>\n") {
            "${it.path}\n<<<APPFORGE_META>>>\n${it.language}\n<<<APPFORGE_BODY>>>\n${it.content}"
        }
        dao.insertSnapshot(
            ProjectSnapshotEntity(
                id = "snp_${UUID.randomUUID().toString().take(12)}",
                projectId = projectId,
                userId = userId,
                versionLabel = versionLabel,
                summary = summary,
                filesPayload = payload,
            )
        )
    }

    suspend fun restoreSnapshot(project: ProjectEntity, snapshot: ProjectSnapshotEntity) {
        val entries = snapshot.filesPayload.split("\n<<<APPFORGE_FILE_SPLIT>>>\n")
            .mapNotNull { block ->
                val metaSplit = block.split("\n<<<APPFORGE_META>>>\n", limit = 2)
                if (metaSplit.size != 2) return@mapNotNull null
                val bodySplit = metaSplit[1].split("\n<<<APPFORGE_BODY>>>\n", limit = 2)
                if (bodySplit.size != 2) return@mapNotNull null
                val safePath = InputSanitizer.sanitizeRelativeFilePath(metaSplit[0]).getOrNull() ?: return@mapNotNull null
                Triple(safePath, bodySplit[0], bodySplit[1].take(MAX_FILE_BYTES))
            }
        if (entries.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.deleteFilesForProject(project.id, project.userId)
        val restored = entries.take(MAX_FILES_PER_PROJECT).map { (path, lang, content) ->
            ProjectFileEntity(
                id = "fil_${UUID.randomUUID().toString().take(12)}",
                projectId = project.id,
                userId = project.userId,
                path = path,
                content = content,
                language = lang,
                updatedAt = now,
            )
        }
        dao.insertFiles(restored)
        dao.updateProject(project.copy(updatedAt = now))
    }

    suspend fun getFilesOnce(projectId: String, userId: String): List<ProjectFileEntity> =
        dao.getProjectFiles(projectId, userId)

    suspend fun exportProjectZipToUri(
        context: Context,
        uri: Uri,
        project: ProjectEntity,
        userId: String,
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val files = dao.getProjectFiles(project.id, userId)
            val bytes = buildZipBytes(project, files)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error("Unable to open output stream for selected file.")
            dao.insertBuildJob(
                BuildJobEntity(
                    id = "bld_${UUID.randomUUID().toString().take(10)}",
                    projectId = project.id,
                    projectName = project.name,
                    userId = userId,
                    buildType = "ZIP_EXPORT",
                    status = "EXPORTED",
                    logs = "Exported ${files.size} project source files + CI Gradle workflow (.github/workflows/android-build.yml) to archive (${bytes.size} bytes).",
                    packageName = project.packageName,
                    versionLabel = "${project.versionName} (${project.versionCode})",
                )
            )
            Result.success(bytes.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportProjectZipToCache(
        context: Context,
        project: ProjectEntity,
        userId: String,
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val files = dao.getProjectFiles(project.id, userId)
            val bytes = buildZipBytes(project, files)
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = project.name.lowercase().replace(Regex("[^a-z0-9_-]"), "_").ifBlank { "project" }
            val outFile = File(dir, "${safeName}_source.zip")
            outFile.writeBytes(bytes)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun buildZipBytes(project: ProjectEntity, files: List<ProjectFileEntity>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            val seenPaths = mutableSetOf<String>()
            files.forEach { file ->
                val cleanPath = InputSanitizer.sanitizeRelativeFilePath(file.path).getOrNull() ?: return@forEach
                if (!seenPaths.add(cleanPath)) return@forEach
                zos.putNextEntry(ZipEntry(cleanPath))
                zos.write(file.content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            if (project.platform == "ANDROID") {
                val workflow = """
                    name: Android APK & AAB Build
                    on: [workflow_dispatch]
                    jobs:
                      build:
                        runs-on: ubuntu-latest
                        steps:
                          - uses: actions/checkout@v4
                          - uses: actions/setup-java@v4
                            with:
                              distribution: temurin
                              java-version: 17
                          - run: ./gradlew assembleRelease bundleRelease
                """.trimIndent()
                zos.putNextEntry(ZipEntry(".github/workflows/android-build.yml"))
                zos.write(workflow.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    suspend fun runPreFlightAndRecordBuild(
        project: ProjectEntity,
        userId: String,
        buildType: String, // APK | AAB
        signingAlias: String,
        workerUrl: String,
    ): BuildJobEntity {
        val files = dao.getProjectFiles(project.id, userId)
        val report = verifyAndroidProject(project, files, buildType, signingAlias)
        val validatedWorker = InputSanitizer.validateWorkerUrl(workerUrl)
        val cleanWorkerUrl = validatedWorker.getOrDefault("")
        val status = when {
            !report.passed -> "FAILED"
            else -> "WORKER_REQUIRED"
        }
        val rawLogs = buildString {
            appendLine("=== APPFORGE Pre-Flight Gradle & Manifest Verifier ===")
            appendLine("Project: ${project.name} (${project.packageName})")
            appendLine("Target: $buildType • Version ${project.versionName} (${project.versionCode})")
            if (buildType == "AAB") {
                appendLine("Signing Alias: ${signingAlias.ifBlank { "not-configured" }}")
            }
            appendLine()
            appendLine(report.logs)
            appendLine()
            if (!report.passed) {
                appendLine("RESULT: FAILED — Fix the structural errors above before building.")
            } else if (validatedWorker.isFailure) {
                appendLine("PRE-FLIGHT PASSED (${files.size} files verified).")
                appendLine("WORKER BLOCKED: ${validatedWorker.exceptionOrNull()?.message}")
            } else if (cleanWorkerUrl.isBlank()) {
                appendLine("PRE-FLIGHT PASSED (${files.size} files verified).")
                appendLine("STATUS: Cloud Gradle Build Worker not connected.")
                appendLine("ACTION: Configure an HTTPS Gradle Build Worker URL in Build Center settings, OR use 'Export Gradle ZIP' to compile real .apk/.aab binaries via Android Studio or GitHub Actions.")
            } else {
                appendLine("PRE-FLIGHT PASSED. Verified HTTPS worker endpoint: $cleanWorkerUrl")
                appendLine("NOTE: Remote worker execution requires an active online Linux Gradle worker deployment; export Gradle ZIP to build locally or in CI.")
            }
        }
        val safeLogs = redactSensitiveTokens(rawLogs)
        val job = BuildJobEntity(
            id = "bld_${UUID.randomUUID().toString().take(10)}",
            projectId = project.id,
            projectName = project.name,
            userId = userId,
            buildType = buildType,
            status = status,
            logs = safeLogs,
            packageName = project.packageName,
            versionLabel = "${project.versionName} (${project.versionCode})",
            signingAlias = signingAlias.take(64),
        )
        dao.insertBuildJob(job)
        dao.insertNotification(
            NotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(10)}",
                userId = userId,
                title = "$buildType Pre-Flight: ${if (report.passed) "Passed" else "Failed"}",
                message = if (report.passed) {
                    "${project.name} passed manifest & source checks. Ready for Gradle ZIP export or HTTPS worker."
                } else {
                    "${project.name} reported ${report.errors.size} error(s) during pre-flight verification."
                },
                category = "BUILD",
            )
        )
        return job
    }

    private fun verifyAndroidProject(
        project: ProjectEntity,
        files: List<ProjectFileEntity>,
        buildType: String,
        signingAlias: String,
    ): PreFlightReport {
        val errors = mutableListOf<String>()
        val logs = StringBuilder()
        if (project.platform != "ANDROID") {
            errors += "Selected project is a WEBSITE. Switch to an Android project for APK/AAB builds."
        }
        if (!InputSanitizer.validateAndroidPackageName(project.packageName)) {
            errors += "Invalid Android packageName '${project.packageName}'. Expected reverse-DNS (e.g., com.company.app)."
        } else {
            logs.appendLine("[OK] Package ID validated: ${project.packageName}")
        }
        val manifest = files.firstOrNull { it.path.endsWith("AndroidManifest.xml") }
        if (manifest == null) {
            errors += "Missing app/src/main/AndroidManifest.xml."
        } else {
            if (!manifest.content.contains("<application")) {
                errors += "AndroidManifest.xml missing <application> tag."
            } else {
                logs.appendLine("[OK] AndroidManifest.xml verified")
            }
            if (manifest.content.contains("android:allowBackup=\"true\"")) {
                logs.appendLine("[WARN] AndroidManifest.xml enables allowBackup=\"true\"; recommend allowBackup=\"false\".")
            }
            if (manifest.content.contains("android:usesCleartextTraffic=\"true\"")) {
                errors += "Security check: AndroidManifest.xml allows cleartext HTTP traffic."
            }
        }
        val gradle = files.firstOrNull { it.path.endsWith("build.gradle.kts") || it.path.endsWith("build.gradle") }
        if (gradle == null) {
            errors += "Missing app/build.gradle.kts configuration."
        } else {
            logs.appendLine("[OK] Gradle configuration verified (${gradle.path})")
        }
        files.filter { it.language == "kotlin" || it.language == "java" }.forEach { src ->
            val open = src.content.count { it == '{' }
            val close = src.content.count { it == '}' }
            if (open != close) {
                errors += "Syntax error in ${src.path}: unbalanced braces ($open '{' vs $close '}')."
            } else {
                logs.appendLine("[OK] Brace check passed: ${src.path}")
            }
        }
        if (buildType == "AAB" && signingAlias.isBlank()) {
            errors += "AAB bundleRelease requires a signing Key Alias (configure under Signing Config)."
        } else if (buildType == "AAB") {
            logs.appendLine("[OK] Release signing alias specified: $signingAlias")
        }
        errors.forEach { err -> logs.appendLine("[ERROR] $err") }
        return PreFlightReport(errors.isEmpty(), logs.toString().trim(), errors)
    }

    suspend fun markNotificationsRead(userId: String) = dao.markAllNotificationsRead(userId)

    suspend fun submitTicket(userId: String, subject: String, category: String, description: String): Result<Unit> {
        val cleanSubject = InputSanitizer.sanitizePromptInput(subject, 120).text
        val cleanDesc = InputSanitizer.sanitizePromptInput(description, 1500).text
        if (cleanSubject.length < 3 || cleanDesc.length < 8) {
            return Result.failure(IllegalArgumentException("Please enter a subject and detailed description."))
        }
        dao.insertTicket(
            SupportTicketEntity(
                id = "tkt_${UUID.randomUUID().toString().take(8)}",
                userId = userId,
                subject = cleanSubject,
                category = category,
                description = cleanDesc,
                status = "OPEN",
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateTicketStatusAdmin(ticketId: String, status: String) {
        dao.updateTicketStatus(ticketId, status)
    }

    companion object {
        private const val MAX_FILE_BYTES = 512 * 1024
        private const val MAX_FILES_PER_PROJECT = 50

        internal fun redactSensitiveTokens(text: String): String {
            return text
                .replace(Regex("Bearer\\s+[A-Za-z0-9._-]+", RegexOption.IGNORE_CASE), "Bearer [REDACTED]")
                .replace(Regex("AIza[0-9A-Za-z_-]{16,}"), "[REDACTED_KEY]")
                .replace(Regex("sk-[A-Za-z0-9_-]{16,}"), "[REDACTED_KEY]")
                .replace(Regex("(password|secret|token)\\s*[:=]\\s*\\S+", RegexOption.IGNORE_CASE), "$1=[REDACTED]")
        }
    }
}
