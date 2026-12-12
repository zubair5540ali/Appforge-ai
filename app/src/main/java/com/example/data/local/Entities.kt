package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val uid: String,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String = "CREATOR", // CREATOR | ADMIN
    val isEmailVerified: Boolean = false,
    val verificationCodeHash: String = "",
    val verificationExpiresAt: Long = 0L,
    val verificationAttempts: Int = 0,
    val failedLoginAttempts: Int = 0,
    val lockoutUntil: Long = 0L,
    val lastLoginAt: Long = 0L,
    val sessionVersion: Long = 1L,
    val mfaEnabled: Boolean = false,
    val aiCredits: Int = 250,
    val maxCredits: Int = 250,
    val avatarPreset: Int = 0,
    val avatarUri: String? = null,
    val bio: String = "App & Web Creator",
    val notificationsEnabled: Boolean = true,
    val buildAlertsEnabled: Boolean = true,
    val privacyConsentAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "projects",
    indices = [Index(value = ["userId"])]
)
data class ProjectEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val description: String,
    val packageName: String,
    val platform: String, // ANDROID | WEBSITE
    val technology: String,
    val category: String,
    val designTheme: String,
    val featuresCsv: String,
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val status: String = "READY",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "project_files",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"]), Index(value = ["userId"])]
)
data class ProjectFileEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val userId: String,
    val path: String,
    val content: String,
    val language: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "project_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"]), Index(value = ["userId"])]
)
data class ProjectSnapshotEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val userId: String,
    val versionLabel: String,
    val summary: String,
    val filesPayload: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "build_jobs",
    indices = [Index(value = ["userId"]), Index(value = ["projectId"])]
)
data class BuildJobEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val projectName: String,
    val userId: String,
    val buildType: String,
    val status: String,
    val logs: String,
    val packageName: String,
    val versionLabel: String,
    val signingAlias: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["userId"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val category: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "support_tickets",
    indices = [Index(value = ["userId"])]
)
data class SupportTicketEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val subject: String,
    val category: String,
    val description: String,
    val status: String = "OPEN",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "security_audit_logs",
    indices = [Index(value = ["userId"]), Index(value = ["createdAt"])]
)
data class SecurityAuditLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val eventType: String, // LOGIN_FAIL | LOCKOUT | MFA_CHALLENGE | SESSION_REVOKE | PATH_BLOCKED | PASSWORD_CHANGE | ACCOUNT_CREATED | ROLE_CLAIM
    val severity: String,  // INFO | WARN | HIGH
    val summary: String,
    val createdAt: Long = System.currentTimeMillis(),
)
