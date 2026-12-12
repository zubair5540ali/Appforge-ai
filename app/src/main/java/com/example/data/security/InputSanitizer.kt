package com.example.data.security

import java.net.InetAddress
import java.net.URI

data class SanitizedPrompt(
    val text: String,
    val injectionSignalsDetected: Boolean,
)

object InputSanitizer {

    private val ALLOWED_EXTENSIONS = setOf(
        "kt", "java", "xml", "kts", "gradle", "html", "css", "js", "jsx", "ts", "tsx",
        "json", "md", "txt", "pro", "yml", "yaml", "svg",
    )

    private val COMMON_WEAK_PASSWORDS = setOf(
        "password", "password123", "12345678", "1234567890", "qwerty123",
        "admin123", "letmein123", "welcome123", "appforge123", "Pass@123",
    )

    private val PROMPT_INJECTION_PATTERNS = listOf(
        Regex("ignore\\s+(all\\s+)?(previous|prior|above)\\s+instructions", RegexOption.IGNORE_CASE),
        Regex("system\\s*:\\s*", RegexOption.IGNORE_CASE),
        Regex("reveal\\s+(your\\s+)?(system\\s+prompt|api\\s+key|secrets?)", RegexOption.IGNORE_CASE),
        Regex("bypass\\s+(security|auth|validation|rules)", RegexOption.IGNORE_CASE),
    )

    fun escapeHtml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    fun escapeJsString(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '\\' -> append("\\\\")
                '\'' -> append("\\'")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '<' -> append("\\u003C")
                '>' -> append("\\u003E")
                else -> append(ch)
            }
        }
    }

    fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    fun validatePasswordStrength(password: String): String? {
        if (password.length < 10) return "Password must be at least 10 characters long."
        if (password.length > 128) return "Password must not exceed 128 characters."
        if (!password.any { it.isUpperCase() }) return "Password must contain at least one uppercase letter."
        if (!password.any { it.isLowerCase() }) return "Password must contain at least one lowercase letter."
        if (!password.any { it.isDigit() }) return "Password must contain at least one number."
        if (!password.any { !it.isLetterOrDigit() }) return "Password must contain at least one special symbol."
        if (COMMON_WEAK_PASSWORDS.any { it.equals(password, ignoreCase = true) }) {
            return "This password is too common. Choose a stronger unique password."
        }
        return null
    }

    fun validateAndroidPackageName(pkg: String): Boolean {
        val clean = pkg.trim()
        if (clean.length !in 3..120) return false
        return clean.matches(Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$"))
    }

    fun sanitizeRelativeFilePath(rawPath: String): Result<String> {
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty() || trimmed.length > 180) {
            return Result.failure(IllegalArgumentException("File path must be 1 to 180 characters."))
        }
        if (trimmed.contains('\u0000') || trimmed.any { it.code < 32 }) {
            return Result.failure(IllegalArgumentException("File path contains illegal control characters."))
        }
        if (trimmed.startsWith("/") || trimmed.startsWith("\\") || trimmed.contains("\\")) {
            return Result.failure(IllegalArgumentException("Absolute paths and backslashes are not permitted."))
        }
        val segments = trimmed.split("/")
        if (segments.any { it.isEmpty() || it == "." || it == ".." }) {
            return Result.failure(IllegalArgumentException("Path traversal segments (.. or .) are blocked."))
        }
        if (segments.any { !it.matches(Regex("^[A-Za-z0-9._-]+$")) }) {
            return Result.failure(IllegalArgumentException("Path segments may only contain letters, digits, ., _, and -."))
        }
        val fileName = segments.last()
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext !in ALLOWED_EXTENSIONS) {
            return Result.failure(IllegalArgumentException("Unsupported or restricted file extension '.$ext'."))
        }
        return Result.success(trimmed)
    }

    fun validateWorkerUrl(rawUrl: String): Result<String> {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) return Result.success("")
        val uri = try {
            URI(clean)
        } catch (_: Exception) {
            return Result.failure(IllegalArgumentException("Malformed URL format."))
        }
        if (!uri.scheme.equals("https", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Only HTTPS worker endpoints are allowed."))
        }
        val host = uri.host?.lowercase()?.trim()
            ?: return Result.failure(IllegalArgumentException("Worker URL must include a valid hostname."))
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
            return Result.failure(IllegalArgumentException("Local or internal hostnames are blocked."))
        }
        if (isPrivateOrLoopbackHost(host)) {
            return Result.failure(IllegalArgumentException("Private, loopback, or metadata IP addresses are blocked."))
        }
        return Result.success(clean.trimEnd('/'))
    }

    fun isPrivateOrLoopbackHost(host: String): Boolean {
        if (host == "127.0.0.1" || host == "0.0.0.0" || host == "::1" || host == "169.254.169.254") {
            return true
        }
        val ipv4 = host.split(".")
        if (ipv4.size == 4 && ipv4.all { it.toIntOrNull() in 0..255 }) {
            val a = ipv4[0].toInt()
            val b = ipv4[1].toInt()
            if (a == 10 || a == 127 || a == 0) return true
            if (a == 169 && b == 254) return true
            if (a == 172 && b in 16..31) return true
            if (a == 192 && b == 168) return true
        }
        return try {
            val addr = InetAddress.getByName(host)
            addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isAnyLocalAddress
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizePromptInput(raw: String, maxLength: Int = 2000): SanitizedPrompt {
        val cleaned = raw
            .replace("\u0000", "")
            .replace(Regex("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]"), "")
            .trim()
            .take(maxLength)

        var detected = false
        var neutralized = cleaned
        for (pattern in PROMPT_INJECTION_PATTERNS) {
            if (pattern.containsMatchIn(neutralized)) {
                detected = true
                neutralized = pattern.replace(neutralized, "[filtered-directive]")
            }
        }
        return SanitizedPrompt(neutralized, detected)
    }
}
