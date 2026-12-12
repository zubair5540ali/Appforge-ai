package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppForgeDao {
    // --- Users ---
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    suspend fun getUserById(uid: String): UserEntity?

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    fun observeUser(uid: String): Flow<UserEntity?>

    @Query("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'")
    suspend fun countAdmins(): Int

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE uid = :uid")
    suspend fun deleteUserById(uid: String)

    // --- Projects ---
    @Query("SELECT * FROM projects WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeProjects(userId: String): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAllProjectsAdmin(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId AND userId = :userId LIMIT 1")
    suspend fun getProject(projectId: String, userId: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :projectId AND userId = :userId")
    suspend fun deleteProject(projectId: String, userId: String)

    @Query("DELETE FROM projects WHERE userId = :userId")
    suspend fun deleteProjectsByUser(userId: String)

    // --- Project Files ---
    @Query("SELECT * FROM project_files WHERE projectId = :projectId AND userId = :userId ORDER BY path ASC")
    fun observeProjectFiles(projectId: String, userId: String): Flow<List<ProjectFileEntity>>

    @Query("SELECT * FROM project_files WHERE projectId = :projectId AND userId = :userId ORDER BY path ASC")
    suspend fun getProjectFiles(projectId: String, userId: String): List<ProjectFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFiles(files: List<ProjectFileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFile(file: ProjectFileEntity)

    @Query("DELETE FROM project_files WHERE id = :fileId AND userId = :userId")
    suspend fun deleteFile(fileId: String, userId: String)

    @Query("DELETE FROM project_files WHERE projectId = :projectId AND userId = :userId")
    suspend fun deleteFilesForProject(projectId: String, userId: String)

    // --- Snapshots ---
    @Query("SELECT * FROM project_snapshots WHERE projectId = :projectId AND userId = :userId ORDER BY createdAt DESC")
    fun observeSnapshots(projectId: String, userId: String): Flow<List<ProjectSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: ProjectSnapshotEntity)

    // --- Build Jobs ---
    @Query("SELECT * FROM build_jobs WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeBuildJobs(userId: String): Flow<List<BuildJobEntity>>

    @Query("SELECT * FROM build_jobs ORDER BY createdAt DESC")
    fun observeAllBuildJobsAdmin(): Flow<List<BuildJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuildJob(job: BuildJobEntity)

    @Query("DELETE FROM build_jobs WHERE userId = :userId")
    suspend fun deleteBuildJobsByUser(userId: String)

    // --- Notifications ---
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    @Query("DELETE FROM notifications WHERE userId = :userId")
    suspend fun deleteNotificationsByUser(userId: String)

    // --- Support Tickets ---
    @Query("SELECT * FROM support_tickets WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeTickets(userId: String): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets ORDER BY createdAt DESC")
    fun observeAllTicketsAdmin(): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: SupportTicketEntity)

    @Query("UPDATE support_tickets SET status = :status WHERE id = :ticketId")
    suspend fun updateTicketStatus(ticketId: String, status: String)

    @Query("DELETE FROM support_tickets WHERE userId = :userId")
    suspend fun deleteTicketsByUser(userId: String)

    // --- Security Audit Logs ---
    @Query("SELECT * FROM security_audit_logs WHERE userId = :userId ORDER BY createdAt DESC LIMIT 50")
    fun observeAuditLogs(userId: String): Flow<List<SecurityAuditLogEntity>>

    @Query("SELECT * FROM security_audit_logs ORDER BY createdAt DESC LIMIT 100")
    fun observeAllAuditLogsAdmin(): Flow<List<SecurityAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: SecurityAuditLogEntity)

    @Query("DELETE FROM security_audit_logs WHERE userId = :userId")
    suspend fun deleteAuditLogsByUser(userId: String)
}
