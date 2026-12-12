# Security Summary

**APPFORGE AI** operates as an offline-capable Android Jetpack Compose studio (with Room SQLite and DataStore persistence); cloud Firebase/Firestore services and external Linux Gradle workers are not provisioned in this workspace. Security hardening was applied across authentication, local cryptographic storage, WebView sandboxing, code generation, file/ZIP handling, network configuration, and release obfuscation. These controls reduce common attack vectors and prepare the application for independent review.

## Reviewed Files

- `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/network_security_config.xml`, `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml`, `app/src/main/res/xml/file_paths.xml`
- `app/build.gradle.kts`, `app/proguard-rules.pro`
- `app/src/main/java/com/example/data/security/KeystoreCrypto.kt`, `PasswordHasher.kt`, `InputSanitizer.kt`
- `app/src/main/java/com/example/data/local/Entities.kt`, `AppForgeDao.kt`, `AppForgeDatabase.kt`, `PreferencesManager.kt`
- `app/src/main/java/com/example/data/repository/AuthRepository.kt`, `ProjectRepository.kt`
- `app/src/main/java/com/example/data/ai/AiRepository.kt`
- `app/src/main/java/com/example/ui/viewmodel/AuthViewModel.kt`, `MainViewModel.kt`
- `app/src/main/java/com/example/ui/screens/AuthScreens.kt`, `ProjectWorkspaceScreen.kt`, `BuildCenterScreen.kt`, `ProfileSettingsSupportScreen.kt`, `MainActivity.kt`

## Issues Resolved

| Risk Area | Severity | Root Cause | Resolution Implemented |
| :--- | :--- | :--- | :--- |
| Plaintext Backup & Cleartext Network | High | `allowBackup="true"` with empty backup exclusions and no cleartext traffic block | Set `android:allowBackup="false"`, excluded `database`/`sharedpref`/`datastore` in backup & extraction rules, and added `network_security_config.xml` (`cleartextTrafficPermitted="false"`). |
| Unsafe WebView Live Preview | High | WebView enabled JavaScript and DOM storage without disabling file access or restricting navigation/subresources | Disabled `domStorageEnabled`, `allowFileAccess`, `allowContentAccess`, file-URL access, and multi-window popups; enforced strict CSP meta tag, blocked external URL loading (`shouldOverrideUrlLoading`), and intercepted non-`data:`/`about:` subresources. |
| HTML/JS/XML/Kotlin Code Injection | High | User-supplied app names, descriptions, and screen instructions were interpolated raw into generated templates and fallback preview HTML | Escaped HTML, JS string literals, XML attributes/strings, and Kotlin string literals via `InputSanitizer` and `SampleAiRepository`, and sanitized prompt directives. |
| Path Traversal / Zip Slip Risk | High | Project file creation, snapshot restore, and ZIP export accepted arbitrary paths without traversal or extension checks | Enforced `InputSanitizer.sanitizeRelativeFilePath` across creation, restore, and ZIP export; blocked `..`, `.`, `/`, `\`, null/control bytes, and unsafe extensions; enforced 512 KB file size and 50 files/project caps. |
| Privilege Escalation on Signup | Critical | `AuthRepository.signUp` auto-assigned `ADMIN` based on a hardcoded email address | Removed hardcoded admin email auto-elevation; all signups start as `CREATOR`, and added a password-verified first-run admin claim only when zero admins exist. |
| Weak Auth, OTPs & Unencrypted Sessions | High | Plaintext 6-digit verification codes in DB, no login rate-limit/lockout, plaintext session UID in DataStore without expiry or revocation | Stored salted SHA-256 OTP hashes with 10-minute expiry and 5-attempt cap; added 5-attempt brute-force lockout (5 minutes) and suspicious-login alerts; upgraded PBKDF2 to 100,000 iterations; encrypted 24h session tokens (`uid|version|expiresAt`) in `AndroidKeyStore` AES-GCM; added 2FA challenge and session revocation. |
| Unvalidated Build Worker URLs | Medium | Remote Gradle worker URL accepted `http://`, `localhost`, and private/metadata IP ranges | Validated worker URLs with `InputSanitizer.validateWorkerUrl` (HTTPS-only; blocks localhost, `.local`/`.internal`, RFC 1918, loopback, and `169.254.169.254`) and encrypted stored URL via `KeystoreCrypto`. |
| Unobfuscated Release & Missing Audit Trail | Medium | Release builds disabled R8 shrinking/obfuscation; security actions had no persistent log | Enabled `isMinifyEnabled = true` and `isShrinkResources = true` with ProGuard log stripping, redacted token patterns from build logs, and added `SecurityAuditLogEntity` telemetry. |

## Safeguards Verified

- **Compile Verification**: `compile_applet` succeeded cleanly after all hardening changes.
- **Unit Security Suite**: 12/12 tests in `ExampleUnitTest` (`./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest`) passed.
- **Static Code Scan**: `grep` scan across `app/src/main/` verified zero hardcoded API keys, zero `allowBackup="true"` in app manifest, zero `allowFileAccess = true`, and zero hardcoded admin emails.

## PoC Verification

### 1. HTML/Script Injection in Generated Website & Live Preview

- **Pre-fix behavior**: Entering `<img src=x onerror=alert(1)>` or `<script>bad()</script>` into the generator's app name or description interpolated raw markup into `index.html` and the WebView preview fallback HTML, while WebView allowed DOM storage and external navigation.
- **Verification**: Executed `sampleAiRepository_escapesInjectedPayloadsInWebsiteAndAndroidOutputs` and `inputSanitizer_escapesHtmlJsXmlAndNeutralizesPromptInjection` in `ExampleUnitTest`. Confirmed `<script>` and `<img>` payloads are HTML-encoded (`&lt;script&gt;`), JS strings are backslash-escaped, a `Content-Security-Policy` meta header is emitted, and `ProjectWorkspaceScreen` WebView intercepts non-`data:`/`about:` subresources and cancels navigation.

### 2. Zip Slip Path Traversal & Dangerous File Upload Blocking

- **Pre-fix behavior**: Calling `addNewFile` or restoring/exporting snapshots did not reject `../../etc/passwd`, Windows backslashes, null bytes, or executable extensions like `.exe`/`.dex`/`.sh`.
- **Verification**: Executed `inputSanitizer_blocksZipSlipPathTraversalAndUnsafeExtensions` in `ExampleUnitTest`. Confirmed `../../etc/passwd`, `/abs/MainActivity.kt`, `app\src\Main.kt`, `bin/payload.exe`, `classes.dex`, `script.sh`, and null-byte paths return `Result.failure`, while `ProjectRepository.addNewFile` records a `PATH_BLOCKED` entry in `security_audit_logs` and `buildZipBytes` skips any non-conforming path.

### 3. SSRF & Cleartext Endpoint Blocking in Build Worker Config

- **Pre-fix behavior**: Saving a worker URL allowed `http://`, `localhost`, `127.0.0.1`, `169.254.169.254`, and private LAN IP ranges.
- **Verification**: Executed `inputSanitizer_blocksSsrfAndNonHttpsWorkerUrls` in `ExampleUnitTest`. Confirmed all `http://`, loopback, RFC 1918, `.internal`, and cloud-metadata IPs are rejected, while `https://builds.appforge.example` succeeds and is encrypted at rest via `KeystoreCrypto`.

### 4. Authentication Hardening, Session Expiry, and Least-Privilege Signup

- **Pre-fix behavior**: Registering with a hardcoded email granted `ADMIN`, passwords used weaker checks without lockout or MFA, OTPs were plaintext, and sessions never expired.
- **Verification**: Executed `passwordHasher_usesSaltedPbkdf2AndVerifiesOtp`, `inputSanitizer_enforcesStrongPasswordPolicy`, and `preferencesManager_validatesSessionTokenExpiration` in `ExampleUnitTest`. Verified PBKDF2-100k verification, salted OTP verification, 10+ character complexity rejection of weak/common passwords, and rejection of expired or malformed session tokens.
