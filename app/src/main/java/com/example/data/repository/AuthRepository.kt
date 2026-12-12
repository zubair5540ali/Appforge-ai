package com.example.data.repository

import com.example.data.local.AppForgeDao
import com.example.data.local.NotificationEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.SecurityAuditLogEntity
import com.example.data.local.UserEntity
import com.example.data.security.InputSanitizer
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

sealed interface AuthResult {
    data class Success(val user: UserEntity) : AuthResult
    data class VerificationRequired(val user: UserEntity, val code: String) : AuthResult
    data class MfaRequired(val user: UserEntity, val code: String) : AuthResult
    data class Error(val message: String) : AuthResult
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepository(
    private val dao: AppForgeDao,
    private val prefs: PreferencesManager,
) {
    val currentUser: Flow<UserEntity?> = prefs.sessionToken.flatMapLatest { token ->
        if (token == null || System.currentTimeMillis() > token.expiresAt) {
            flowOf(null)
        } else {
            dao.observeUser(token.uid).map { user ->
                if (user != null && user.sessionVersion == token.sessionVersion) user else null
            }
        }
    }

    val allUsersAdmin: Flow<List<UserEntity>> = dao.observeAllUsers()
    val allAuditLogsAdmin: Flow<List<SecurityAuditLogEntity>> = dao.observeAllAuditLogsAdmin()

    fun observeAuditLogs(uid: String): Flow<List<SecurityAuditLogEntity>> = dao.observeAuditLogs(uid)

    suspend fun hasAnyAdmin(): Boolean = dao.countAdmins() > 0

    suspend fun signUp(fullName: String, email: String, password: String): AuthResult {
        val cleanName = InputSanitizer.sanitizePromptInput(fullName, maxLength = 80).text
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return AuthResult.Error("Please enter your full name (2–80 characters).")
        if (!EMAIL_REGEX.matches(cleanEmail)) {
            return AuthResult.Error("Please enter a valid email address.")
        }
        InputSanitizer.validatePasswordStrength(password)?.let { policyError ->
            return AuthResult.Error(policyError)
        }
        val existing = dao.getUserByEmail(cleanEmail)
        if (existing != null) {
            return AuthResult.Error("An account with this email already exists.")
        }

        val now = System.currentTimeMillis()
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val code = PasswordHasher.generateVerificationCode()
        val codeHash = PasswordHasher.hashVerificationCode(code, salt)
        val uid = "usr_${UUID.randomUUID().toString().take(12)}"

        val user = UserEntity(
            uid = uid,
            fullName = cleanName,
            email = cleanEmail,
            passwordHash = hash,
            passwordSalt = salt,
            role = "CREATOR", // Least privilege: never auto-elevate on registration
            isEmailVerified = false,
            verificationCodeHash = codeHash,
            verificationExpiresAt = now + VERIFICATION_TTL_MS,
            verificationAttempts = 0,
            aiCredits = 250,
            maxCredits = 250,
            privacyConsentAt = now,
            createdAt = now,
        )
        dao.insertUser(user)
        logAudit(
            userId = uid,
            eventType = "ACCOUNT_CREATED",
            severity = "INFO",
            summary = "Account registered for $cleanEmail with PBKDF2-SHA256.",
        )
        dao.insertNotification(
            NotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(10)}",
                userId = uid,
                title = "Welcome to APPFORGE AI",
                message = "Your local workspace is ready. Complete email verification to unlock full studio access.",
                category = "ACCOUNT",
            )
        )
        return AuthResult.VerificationRequired(user, code)
    }

    suspend fun verifyEmail(email: String, code: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        val user = dao.getUserByEmail(cleanEmail)
            ?: return AuthResult.Error("Account not found.")
        val now = System.currentTimeMillis()
        if (user.verificationCodeHash.isBlank() || now > user.verificationExpiresAt) {
            return AuthResult.Error("Verification code expired. Generate a new code.")
        }
        if (user.verificationAttempts >= MAX_OTP_ATTEMPTS) {
            dao.updateUser(user.copy(verificationCodeHash = "", verificationExpiresAt = 0L))
            logAudit(user.uid, "OTP_LOCKED", "WARN", "Email verification code invalidated after $MAX_OTP_ATTEMPTS invalid attempts.")
            return AuthResult.Error("Too many invalid codes. Request a fresh verification code.")
        }
        if (!PasswordHasher.verifyCodeHash(code, user.passwordSalt, user.verificationCodeHash)) {
            val attempts = user.verificationAttempts + 1
            val clearedHash = if (attempts >= MAX_OTP_ATTEMPTS) "" else user.verificationCodeHash
            dao.updateUser(user.copy(verificationAttempts = attempts, verificationCodeHash = clearedHash))
            return AuthResult.Error("Invalid verification code (${MAX_OTP_ATTEMPTS - attempts} attempts remaining).")
        }
        val updated = user.copy(
            isEmailVerified = true,
            verificationCodeHash = "",
            verificationExpiresAt = 0L,
            verificationAttempts = 0,
        )
        dao.updateUser(updated)
        logAudit(user.uid, "EMAIL_VERIFIED", "INFO", "Email verified for $cleanEmail.")
        return AuthResult.Success(updated)
    }

    suspend fun resendVerificationCode(email: String): Result<String> {
        val user = dao.getUserByEmail(email.trim().lowercase())
            ?: return Result.failure(IllegalArgumentException("No account found for that email."))
        val now = System.currentTimeMillis()
        val newCode = PasswordHasher.generateVerificationCode()
        val codeHash = PasswordHasher.hashVerificationCode(newCode, user.passwordSalt)
        dao.updateUser(
            user.copy(
                verificationCodeHash = codeHash,
                verificationExpiresAt = now + VERIFICATION_TTL_MS,
                verificationAttempts = 0,
            )
        )
        return Result.success(newCode)
    }

    suspend fun login(email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        val user = dao.getUserByEmail(cleanEmail)
            ?: return AuthResult.Error("Invalid email or password.")
        val now = System.currentTimeMillis()

        if (user.lockoutUntil > now) {
            val remainingSec = ((user.lockoutUntil - now) / 1000L).coerceAtLeast(1L)
            return AuthResult.Error("Account temporarily locked due to failed attempts. Retry in ${remainingSec}s.")
        }

        val valid = PasswordHasher.verifyPassword(password, user.passwordSalt, user.passwordHash)
        if (!valid) {
            val nextFailures = user.failedLoginAttempts + 1
            if (nextFailures >= MAX_LOGIN_ATTEMPTS) {
                val lockUntil = now + LOCKOUT_DURATION_MS
                dao.updateUser(user.copy(failedLoginAttempts = 0, lockoutUntil = lockUntil))
                logAudit(
                    userId = user.uid,
                    eventType = "LOCKOUT",
                    severity = "HIGH",
                    summary = "Account locked for 5 minutes after $MAX_LOGIN_ATTEMPTS failed sign-in attempts.",
                )
                dao.insertNotification(
                    NotificationEntity(
                        id = "notif_${UUID.randomUUID().toString().take(10)}",
                        userId = user.uid,
                        title = "Security Alert: Temporary Lockout",
                        message = "$MAX_LOGIN_ATTEMPTS consecutive failed login attempts triggered a 5-minute lock.",
                        category = "SECURITY",
                    )
                )
                return AuthResult.Error("Too many failed attempts. Account locked for 5 minutes.")
            } else {
                dao.updateUser(user.copy(failedLoginAttempts = nextFailures))
                logAudit(
                    userId = user.uid,
                    eventType = "LOGIN_FAIL",
                    severity = "WARN",
                    summary = "Failed password attempt ($nextFailures/$MAX_LOGIN_ATTEMPTS) for $cleanEmail.",
                )
                return AuthResult.Error("Invalid email or password (${MAX_LOGIN_ATTEMPTS - nextFailures} attempts remaining).")
            }
        }

        if (user.failedLoginAttempts > 0 || user.lockoutUntil > 0L) {
            logAudit(
                userId = user.uid,
                eventType = "SUSPICIOUS_LOGIN",
                severity = "WARN",
                summary = "Successful sign-in immediately following failed password attempts.",
            )
            dao.insertNotification(
                NotificationEntity(
                    id = "notif_${UUID.randomUUID().toString().take(10)}",
                    userId = user.uid,
                    title = "Suspicious Sign-In Detected",
                    message = "There were failed login attempts prior to this sign-in. Review your Security Audit Log.",
                    category = "SECURITY",
                )
            )
        }

        val resetFailuresUser = user.copy(
            failedLoginAttempts = 0,
            lockoutUntil = 0L,
            lastLoginAt = now,
        )

        if (!resetFailuresUser.isEmailVerified) {
            val code = PasswordHasher.generateVerificationCode()
            val codeHash = PasswordHasher.hashVerificationCode(code, resetFailuresUser.passwordSalt)
            val updated = resetFailuresUser.copy(
                verificationCodeHash = codeHash,
                verificationExpiresAt = now + VERIFICATION_TTL_MS,
                verificationAttempts = 0,
            )
            dao.updateUser(updated)
            return AuthResult.VerificationRequired(updated, code)
        }

        if (resetFailuresUser.mfaEnabled) {
            val mfaCode = PasswordHasher.generateVerificationCode()
            val mfaHash = PasswordHasher.hashVerificationCode(mfaCode, resetFailuresUser.passwordSalt)
            val updated = resetFailuresUser.copy(
                verificationCodeHash = mfaHash,
                verificationExpiresAt = now + MFA_TTL_MS,
                verificationAttempts = 0,
            )
            dao.updateUser(updated)
            logAudit(user.uid, "MFA_CHALLENGE", "INFO", "Two-factor verification challenge issued.")
            return AuthResult.MfaRequired(updated, mfaCode)
        }

        dao.updateUser(resetFailuresUser)
        prefs.setSession(resetFailuresUser.uid, resetFailuresUser.sessionVersion)
        logAudit(user.uid, "LOGIN_SUCCESS", "INFO", "Signed in to studio workspace.")
        return AuthResult.Success(resetFailuresUser)
    }

    suspend fun verifyMfaLogin(email: String, code: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        val user = dao.getUserByEmail(cleanEmail) ?: return AuthResult.Error("Account not found.")
        val now = System.currentTimeMillis()
        if (user.verificationCodeHash.isBlank() || now > user.verificationExpiresAt) {
            return AuthResult.Error("MFA challenge expired. Sign in again.")
        }
        if (user.verificationAttempts >= MAX_OTP_ATTEMPTS) {
            dao.updateUser(user.copy(verificationCodeHash = "", verificationExpiresAt = 0L))
            logAudit(user.uid, "MFA_LOCKED", "HIGH", "MFA challenge invalidated after $MAX_OTP_ATTEMPTS failed codes.")
            return AuthResult.Error("Too many invalid MFA attempts. Sign in again.")
        }
        if (!PasswordHasher.verifyCodeHash(code, user.passwordSalt, user.verificationCodeHash)) {
            val attempts = user.verificationAttempts + 1
            val clearedHash = if (attempts >= MAX_OTP_ATTEMPTS) "" else user.verificationCodeHash
            dao.updateUser(user.copy(verificationAttempts = attempts, verificationCodeHash = clearedHash))
            logAudit(user.uid, "MFA_FAIL", "WARN", "Invalid MFA code attempt ($attempts/$MAX_OTP_ATTEMPTS).")
            return AuthResult.Error("Invalid MFA code (${MAX_OTP_ATTEMPTS - attempts} attempts left).")
        }
        val updated = user.copy(
            verificationCodeHash = "",
            verificationExpiresAt = 0L,
            verificationAttempts = 0,
            lastLoginAt = now,
        )
        dao.updateUser(updated)
        prefs.setSession(updated.uid, updated.sessionVersion)
        logAudit(user.uid, "MFA_VERIFIED", "INFO", "Two-factor login completed.")
        return AuthResult.Success(updated)
    }

    suspend fun requestPasswordReset(email: String): Result<String> {
        val user = dao.getUserByEmail(email.trim().lowercase())
            ?: return Result.failure(IllegalArgumentException("No account registered with that email."))
        val now = System.currentTimeMillis()
        val resetCode = PasswordHasher.generateVerificationCode()
        val codeHash = PasswordHasher.hashVerificationCode(resetCode, user.passwordSalt)
        dao.updateUser(
            user.copy(
                verificationCodeHash = codeHash,
                verificationExpiresAt = now + VERIFICATION_TTL_MS,
                verificationAttempts = 0,
            )
        )
        logAudit(user.uid, "RESET_REQUESTED", "INFO", "Password reset code generated.")
        return Result.success(resetCode)
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> {
        InputSanitizer.validatePasswordStrength(newPassword)?.let { policyError ->
            return Result.failure(IllegalArgumentException(policyError))
        }
        val user = dao.getUserByEmail(email.trim().lowercase())
            ?: return Result.failure(IllegalArgumentException("Account not found."))
        val now = System.currentTimeMillis()
        if (user.verificationCodeHash.isBlank() || now > user.verificationExpiresAt) {
            return Result.failure(IllegalArgumentException("Reset code expired or missing. Request a new code."))
        }
        if (user.verificationAttempts >= MAX_OTP_ATTEMPTS) {
            dao.updateUser(user.copy(verificationCodeHash = "", verificationExpiresAt = 0L))
            return Result.failure(IllegalArgumentException("Too many invalid reset attempts. Request a new code."))
        }
        if (!PasswordHasher.verifyCodeHash(code, user.passwordSalt, user.verificationCodeHash)) {
            val attempts = user.verificationAttempts + 1
            val clearedHash = if (attempts >= MAX_OTP_ATTEMPTS) "" else user.verificationCodeHash
            dao.updateUser(user.copy(verificationAttempts = attempts, verificationCodeHash = clearedHash))
            return Result.failure(IllegalArgumentException("Invalid reset code."))
        }
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        dao.updateUser(
            user.copy(
                passwordSalt = newSalt,
                passwordHash = newHash,
                verificationCodeHash = "",
                verificationExpiresAt = 0L,
                verificationAttempts = 0,
                failedLoginAttempts = 0,
                lockoutUntil = 0L,
                sessionVersion = user.sessionVersion + 1L,
                isEmailVerified = true,
            )
        )
        logAudit(user.uid, "PASSWORD_RESET", "INFO", "Password updated and prior sessions invalidated.")
        return Result.success(Unit)
    }

    suspend fun changePassword(uid: String, currentPassword: String, newPassword: String): Result<Unit> {
        InputSanitizer.validatePasswordStrength(newPassword)?.let { policyError ->
            return Result.failure(IllegalArgumentException(policyError))
        }
        val user = dao.getUserById(uid)
            ?: return Result.failure(IllegalStateException("User session not found."))
        if (!PasswordHasher.verifyPassword(currentPassword, user.passwordSalt, user.passwordHash)) {
            logAudit(uid, "PASSWORD_CHANGE_FAIL", "WARN", "Incorrect current password during password change.")
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(newPassword, salt)
        val nextSessionVersion = user.sessionVersion + 1L
        dao.updateUser(
            user.copy(
                passwordSalt = salt,
                passwordHash = hash,
                sessionVersion = nextSessionVersion,
            )
        )
        prefs.setSession(uid, nextSessionVersion)
        logAudit(uid, "PASSWORD_CHANGE", "INFO", "Password rotated with PBKDF2-SHA256; older sessions revoked.")
        return Result.success(Unit)
    }

    suspend fun setMfaEnabled(uid: String, enabled: Boolean): Result<Unit> {
        val user = dao.getUserById(uid)
            ?: return Result.failure(IllegalStateException("User session not found."))
        dao.updateUser(user.copy(mfaEnabled = enabled))
        logAudit(uid, "MFA_TOGGLED", "INFO", if (enabled) "Two-factor login enabled." else "Two-factor login disabled.")
        return Result.success(Unit)
    }

    suspend fun revokeAllSessions(uid: String) {
        val user = dao.getUserById(uid)
        if (user != null) {
            dao.updateUser(user.copy(sessionVersion = user.sessionVersion + 1L))
            logAudit(uid, "SESSION_REVOKE", "HIGH", "All active sessions revoked by account owner.")
        }
        prefs.clearSession()
    }

    suspend fun claimInitialAdmin(uid: String, currentPassword: String): Result<Unit> {
        if (dao.countAdmins() > 0) {
            return Result.failure(IllegalStateException("An administrator already exists for this workspace."))
        }
        val user = dao.getUserById(uid)
            ?: return Result.failure(IllegalStateException("User session not found."))
        if (!PasswordHasher.verifyPassword(currentPassword, user.passwordSalt, user.passwordHash)) {
            logAudit(uid, "ROLE_CLAIM_FAIL", "HIGH", "Failed password verification on initial admin claim.")
            return Result.failure(IllegalArgumentException("Password verification failed."))
        }
        dao.updateUser(user.copy(role = "ADMIN"))
        logAudit(uid, "ROLE_CLAIM", "HIGH", "First-run local workspace administrator claimed after password verification.")
        return Result.success(Unit)
    }

    suspend fun updateProfile(
        uid: String,
        fullName: String,
        bio: String,
        avatarPreset: Int,
        avatarUri: String?,
        notificationsEnabled: Boolean,
        buildAlertsEnabled: Boolean,
    ): Result<Unit> {
        val user = dao.getUserById(uid)
            ?: return Result.failure(IllegalStateException("User not found."))
        val safeName = InputSanitizer.sanitizePromptInput(fullName, maxLength = 80).text.ifBlank { user.fullName }
        val safeBio = InputSanitizer.sanitizePromptInput(bio, maxLength = 160).text
        dao.updateUser(
            user.copy(
                fullName = safeName,
                bio = safeBio,
                avatarPreset = avatarPreset,
                avatarUri = avatarUri,
                notificationsEnabled = notificationsEnabled,
                buildAlertsEnabled = buildAlertsEnabled,
            )
        )
        return Result.success(Unit)
    }

    suspend fun deductAiCredit(uid: String, amount: Int = 5) {
        val user = dao.getUserById(uid) ?: return
        val next = (user.aiCredits - amount).coerceAtLeast(0)
        dao.updateUser(user.copy(aiCredits = next))
    }

    suspend fun logout() {
        prefs.clearSession()
    }

    suspend fun deleteAccount(uid: String) {
        dao.deleteProjectsByUser(uid)
        dao.deleteBuildJobsByUser(uid)
        dao.deleteNotificationsByUser(uid)
        dao.deleteTicketsByUser(uid)
        dao.deleteAuditLogsByUser(uid)
        dao.deleteUserById(uid)
        prefs.clearSession()
    }

    private suspend fun logAudit(userId: String, eventType: String, severity: String, summary: String) {
        dao.insertAuditLog(
            SecurityAuditLogEntity(
                id = "aud_${UUID.randomUUID().toString().take(12)}",
                userId = userId,
                eventType = eventType,
                severity = severity,
                summary = summary,
            )
        )
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        private const val MAX_LOGIN_ATTEMPTS = 5
        private const val MAX_OTP_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 5L * 60L * 1000L
        private const val VERIFICATION_TTL_MS = 10L * 60L * 1000L
        private const val MFA_TTL_MS = 5L * 60L * 1000L
    }
}
