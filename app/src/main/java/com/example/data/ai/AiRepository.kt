package com.example.data.ai

import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.security.InputSanitizer
import kotlinx.coroutines.delay

data class AiGenerationRequest(
    val name: String,
    val description: String,
    val packageName: String,
    val platform: String, // ANDROID | WEBSITE
    val technology: String, // Kotlin Compose | Java XML | HTML/CSS/JS | React JSX
    val category: String,
    val designTheme: String,
    val features: List<String>,
)

data class GeneratedFile(
    val path: String,
    val content: String,
    val language: String,
)

data class GeneratedProjectResult(
    val files: List<GeneratedFile>,
    val architectureSummary: String,
    val isSampleMode: Boolean = true,
    val notice: String = SAMPLE_AI_NOTICE,
)

data class CodeDiagnosticResult(
    val issuesFound: List<String>,
    val fixedContent: String,
    val summary: String,
    val isSampleMode: Boolean = true,
)

const val SAMPLE_AI_NOTICE =
    "Sample AI Studio Mode — Firebase AI Logic is not enabled. Responses are locally synthesized architectural samples."

interface AiRepository {
    suspend fun generateProject(request: AiGenerationRequest): GeneratedProjectResult
    suspend fun regenerateScreen(
        project: ProjectEntity,
        existingFiles: List<ProjectFileEntity>,
        screenName: String,
        instructions: String,
    ): List<GeneratedFile>

    suspend fun explainCode(filePath: String, content: String): String
    suspend fun detectAndFixErrors(
        filePath: String,
        content: String,
        language: String,
    ): CodeDiagnosticResult
}

class SampleAiRepository : AiRepository {

    override suspend fun generateProject(request: AiGenerationRequest): GeneratedProjectResult {
        delay(650)
        val namePrompt = InputSanitizer.sanitizePromptInput(request.name, maxLength = 80)
        val descPrompt = InputSanitizer.sanitizePromptInput(request.description, maxLength = 1000)
        val catPrompt = InputSanitizer.sanitizePromptInput(request.category, maxLength = 60)

        val safeName = namePrompt.text.ifBlank { "ForgeApp" }
        val candidatePkg = request.packageName.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "")
        val safePkg = if (InputSanitizer.validateAndroidPackageName(candidatePkg)) {
            candidatePkg
        } else {
            "com.appforge.generated"
        }
        val safeCat = catPrompt.text.ifBlank { "Utility" }
        val safeDesc = descPrompt.text.ifBlank {
            "A modern $safeCat experience built with APPFORGE AI."
        }
        val safeFeatures = request.features
            .take(12)
            .mapNotNull { f -> InputSanitizer.sanitizePromptInput(f, maxLength = 50).text.takeIf { it.isNotBlank() } }

        val themeColors = resolvePalette(request.designTheme)

        val rawFiles = if (request.platform == "WEBSITE") {
            buildWebsiteFiles(safeName, safeDesc, request.technology, safeCat, safeFeatures, themeColors)
        } else {
            buildAndroidFiles(safeName, safeDesc, safePkg, request.technology, safeCat, safeFeatures, themeColors)
        }
        val files = rawFiles.filter { InputSanitizer.sanitizeRelativeFilePath(it.path).isSuccess }

        val guardNote = if (namePrompt.injectionSignalsDetected || descPrompt.injectionSignalsDetected) {
            " (prompt directive patterns sanitized)"
        } else {
            ""
        }
        val summary = "[Sample AI Architecture] Generated ${files.size} files for $safeName " +
            "(${request.platform} • ${request.technology}) in $safeCat with " +
            "${safeFeatures.ifEmpty { listOf("Core UI") }.joinToString(", ")}$guardNote."

        return GeneratedProjectResult(
            files = files,
            architectureSummary = summary,
            isSampleMode = true,
            notice = SAMPLE_AI_NOTICE,
        )
    }

    override suspend fun regenerateScreen(
        project: ProjectEntity,
        existingFiles: List<ProjectFileEntity>,
        screenName: String,
        instructions: String,
    ): List<GeneratedFile> {
        delay(450)
        val cleanTitle = InputSanitizer.sanitizePromptInput(screenName, maxLength = 60).text
            .replace(Regex("[^A-Za-z0-9]"), "")
            .ifBlank { "FeatureScreen" }
            .replaceFirstChar { it.uppercase() }
        val cleanInstructions = InputSanitizer.sanitizePromptInput(instructions, maxLength = 600).text

        return if (project.platform == "WEBSITE") {
            val htmlFile = existingFiles.firstOrNull { it.path.endsWith(".html") }
            val htmlTitle = InputSanitizer.escapeHtml(cleanTitle)
            val htmlDesc = InputSanitizer.escapeHtml(
                cleanInstructions.ifBlank { "Custom interactive section tailored for ${project.name}." }
            )
            val jsTitle = InputSanitizer.escapeJsString(cleanTitle)
            val updatedHtml = if (htmlFile != null) {
                val section = """
                    <section id="${cleanTitle.lowercase()}" class="card glass" style="margin-top:24px;">
                      <span class="badge">Regenerated Module</span>
                      <h2>$htmlTitle</h2>
                      <p>$htmlDesc</p>
                      <button class="cta" onclick="alert('$jsTitle ready!')">Launch $htmlTitle</button>
                    </section>
                """.trimIndent()
                if (htmlFile.content.contains("</main>")) {
                    htmlFile.content.replace("</main>", "$section\n  </main>")
                } else {
                    htmlFile.content + "\n$section"
                }
            } else {
                "<!-- Regenerated $htmlTitle -->\n<section><h2>$htmlTitle</h2><p>$htmlDesc</p></section>"
            }
            val safeTargetPath = htmlFile?.path?.takeIf {
                InputSanitizer.sanitizeRelativeFilePath(it).isSuccess
            } ?: "index.html"
            listOf(GeneratedFile(safeTargetPath, updatedHtml, "html"))
        } else {
            val rawPkg = project.packageName.trim().lowercase()
            val pkg = if (InputSanitizer.validateAndroidPackageName(rawPkg)) rawPkg else "com.appforge.generated"
            val pkgPath = pkg.replace('.', '/')
            val ktDesc = escapeKotlinString(
                cleanInstructions.ifBlank { "Generated screen module for ${project.name}." }
            )
            val ktComment = cleanInstructions.replace("*/", "").replace("\n", " ")
            val code = """
                package $pkg.ui.screens

                import androidx.compose.foundation.layout.*
                import androidx.compose.material3.*
                import androidx.compose.runtime.*
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.unit.dp

                // Sample AI Regenerated Screen: $cleanTitle
                // Prompt: ${ktComment.ifBlank { "Modern M3 layout" }}
                @Composable
                fun ${cleanTitle}Screen(
                    onAction: () -> Unit = {}
                ) {
                    var statusText by remember { mutableStateOf("Ready") }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "$cleanTitle",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "$ktDesc",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Status: ${'$'}statusText", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = {
                                    statusText = "Active"
                                    onAction()
                                }) {
                                    Text("Run $cleanTitle")
                                }
                            }
                        }
                    }
                }
            """.trimIndent()
            val path = "app/src/main/java/$pkgPath/ui/screens/${cleanTitle}Screen.kt"
            if (InputSanitizer.sanitizeRelativeFilePath(path).isSuccess) {
                listOf(GeneratedFile(path = path, content = code, language = "kotlin"))
            } else {
                emptyList()
            }
        }
    }

    override suspend fun explainCode(filePath: String, content: String): String {
        delay(350)
        val safePath = InputSanitizer.sanitizePromptInput(filePath, 180).text
        val lines = content.lines().size
        val functions = Regex("(?:fun|function)\\s+([A-Za-z0-9_]+)").findAll(content)
            .map { it.groupValues[1] }
            .distinct()
            .take(6)
            .toList()
        val imports = content.lines().count { it.trimStart().startsWith("import ") }
        return buildString {
            appendLine("[Sample AI Code Explanation]")
            appendLine("File: $safePath ($lines lines, $imports imports)")
            appendLine()
            if (functions.isNotEmpty()) {
                appendLine("Key Symbols Detected:")
                functions.forEach { fn -> appendLine("• $fn()") }
                appendLine()
            }
            appendLine("Overview:")
            appendLine(
                when {
                    safePath.endsWith(".kt") -> "Kotlin Jetpack Compose module defining declarative UI state, Material 3 layout structure, and user event callbacks."
                    safePath.endsWith(".java") -> "Android Java component handling activity lifecycle inflation and view bindings."
                    safePath.endsWith("AndroidManifest.xml") -> "Android application manifest declaring package identity, launcher intent-filter, and runtime permissions."
                    safePath.endsWith(".gradle.kts") -> "Gradle Kotlin DSL build configuration specifying compileSdk, applicationId, dependencies, and Compose build features."
                    safePath.endsWith(".html") -> "Semantic HTML5 document entrypoint linking responsive styles, viewport metadata, and interactive client logic."
                    safePath.endsWith(".css") -> "Responsive CSS3 stylesheet using custom theme variables, glassmorphism cards, and grid breakpoints."
                    safePath.endsWith(".jsx") -> "React functional component managing interactive UI state with hooks."
                    else -> "Project configuration and source module."
                }
            )
            appendLine()
            append("Note: $SAMPLE_AI_NOTICE")
        }
    }

    override suspend fun detectAndFixErrors(
        filePath: String,
        content: String,
        language: String,
    ): CodeDiagnosticResult {
        delay(350)
        val issues = mutableListOf<String>()
        var fixed = content

        val openBraces = fixed.count { it == '{' }
        val closeBraces = fixed.count { it == '}' }
        if (openBraces > closeBraces) {
            val missing = openBraces - closeBraces
            issues += "Missing $missing closing '}' brace(s)."
            fixed += "\n" + "}".repeat(missing)
        } else if (closeBraces > openBraces) {
            issues += "Found ${closeBraces - openBraces} extra closing '}' brace(s)."
        }

        val openParens = fixed.count { it == '(' }
        val closeParens = fixed.count { it == ')' }
        if (openParens != closeParens) {
            issues += "Unbalanced parentheses: $openParens '(' vs $closeParens ')'."
        }

        if (language == "html" && !fixed.contains("viewport", ignoreCase = true)) {
            issues += "Missing responsive <meta name=\"viewport\"> tag."
            if (fixed.contains("<head>", ignoreCase = true)) {
                fixed = fixed.replace(
                    "<head>",
                    "<head>\n  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">",
                    ignoreCase = true
                )
            }
        }

        if (filePath.endsWith("AndroidManifest.xml")) {
            if (!fixed.contains("<application")) {
                issues += "AndroidManifest.xml is missing an <application> declaration."
            }
            if (fixed.contains("android:allowBackup=\"true\"")) {
                issues += "Security: android:allowBackup=\"true\" exposes app data to cloud/USB backups."
                fixed = fixed.replace("android:allowBackup=\"true\"", "android:allowBackup=\"false\"")
            }
        }

        if (language == "kotlin" && !fixed.trimStart().startsWith("package ") && !filePath.endsWith(".gradle.kts")) {
            issues += "Missing package declaration at top of Kotlin file."
            fixed = "package com.appforge.generated\n\n$fixed"
        }

        val summary = if (issues.isEmpty()) {
            "No syntax or structural issues detected in $filePath."
        } else {
            "Detected ${issues.size} issue(s) and applied safe structural fixes where applicable."
        }

        return CodeDiagnosticResult(
            issuesFound = issues,
            fixedContent = fixed,
            summary = summary,
            isSampleMode = true,
        )
    }

    private fun escapeKotlinString(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '$' -> append("\\$")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(ch)
            }
        }
    }

    private data class ThemeColors(
        val primaryHex: String,
        val secondaryHex: String,
        val bgHex: String,
        val surfaceHex: String,
        val textHex: String,
    )

    private fun resolvePalette(designTheme: String): ThemeColors = when {
        designTheme.contains("Gold", ignoreCase = true) -> ThemeColors("#7C3AED", "#F5D061", "#07060D", "#151026", "#F8F7FF")
        designTheme.contains("Light", ignoreCase = true) -> ThemeColors("#5B21B6", "#D97706", "#F7F5FC", "#FFFFFF", "#120D26")
        designTheme.contains("Emerald", ignoreCase = true) -> ThemeColors("#059669", "#F5D061", "#06120E", "#0F241D", "#ECFDF5")
        else -> ThemeColors("#7C3AED", "#A855F7", "#07060D", "#141026", "#F8F7FF")
    }

    private fun buildWebsiteFiles(
        name: String,
        description: String,
        technology: String,
        category: String,
        features: List<String>,
        palette: ThemeColors,
    ): List<GeneratedFile> {
        val htmlName = InputSanitizer.escapeHtml(name)
        val htmlDesc = InputSanitizer.escapeHtml(description)
        val htmlCat = InputSanitizer.escapeHtml(category)
        val jsName = InputSanitizer.escapeJsString(name)

        val featureCardsHtml = features.ifEmpty { listOf("Responsive Grid", "Dark Aesthetic", "Fast Performance") }
            .joinToString("\n") { feat ->
                val htmlFeat = InputSanitizer.escapeHtml(feat)
                """        <article class="card glass">
          <div class="chip">$htmlCat</div>
          <h3>$htmlFeat</h3>
          <p>Engineered for $htmlName with adaptive spacing, semantic landmarks, and smooth micro-interactions.</p>
        </article>"""
            }

        val indexHtml = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <meta http-equiv="Content-Security-Policy" content="default-src 'self'; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; img-src 'self' data:;">
  <title>$htmlName — $htmlCat</title>
  <meta name="description" content="$htmlDesc">
  <link rel="stylesheet" href="styles.css">
</head>
<body>
  <header class="navbar glass">
    <div class="brand"><span class="dot"></span> $htmlName</div>
    <nav class="nav-links">
      <a href="#overview">Overview</a>
      <a href="#features">Features</a>
      <a href="#contact">Contact</a>
    </nav>
    <button class="cta" onclick="handleGetStarted()">Get Started</button>
  </header>

  <main class="container">
    <section id="overview" class="hero">
      <span class="pill">$htmlCat • Powered by APPFORGE AI</span>
      <h1>$htmlName</h1>
      <p class="subtitle">$htmlDesc</p>
      <div class="hero-actions">
        <button class="cta" onclick="handleGetStarted()">Launch Experience</button>
        <button class="ghost" onclick="toggleAccent()">Switch Accent</button>
      </div>
      <p id="status-banner" class="status-banner"></p>
    </section>

    <section id="features" class="grid">
$featureCardsHtml
    </section>

    <section id="contact" class="card glass footer-cta">
      <h2>Ready to deploy $htmlName?</h2>
      <p>Export source code or preview across Desktop, Tablet, and Mobile viewports.</p>
      <form onsubmit="submitInquiry(event)" class="inline-form">
        <input id="emailInput" type="email" placeholder="you@company.com" required />
        <button type="submit" class="cta">Notify Me</button>
      </form>
    </section>
  </main>

  <script src="app.js"></script>
</body>
</html>
        """.trimIndent()

        val stylesCss = """
:root {
  --bg: ${palette.bgHex};
  --surface: ${palette.surfaceHex};
  --primary: ${palette.primaryHex};
  --accent: ${palette.secondaryHex};
  --text: ${palette.textHex};
}
* { box-sizing: border-box; margin: 0; padding: 0; }
body {
  font-family: system-ui, -apple-system, 'Segoe UI', sans-serif;
  background: radial-gradient(circle at top right, rgba(124, 58, 237, 0.28), var(--bg) 55%);
  color: var(--text);
  min-height: 100vh;
  padding: 16px;
}
.glass {
  background: color-mix(in srgb, var(--surface) 84%, transparent);
  border: 1px solid rgba(168, 85, 247, 0.28);
  border-radius: 18px;
  backdrop-filter: blur(14px);
}
.navbar {
  max-width: 1080px;
  margin: 0 auto 28px;
  padding: 14px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
.brand { font-weight: 700; font-size: 1.05rem; display: flex; align-items: center; gap: 8px; }
.dot { width: 10px; height: 10px; border-radius: 50%; background: var(--accent); display: inline-block; }
.nav-links { display: flex; gap: 18px; }
.nav-links a { color: var(--text); opacity: 0.85; text-decoration: none; font-size: 0.9rem; }
.container { max-width: 1080px; margin: 0 auto; }
.hero { padding: 32px 12px; text-align: center; }
.pill {
  display: inline-block;
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 0.78rem;
  border: 1px solid rgba(245, 208, 97, 0.45);
  color: var(--accent);
  margin-bottom: 16px;
}
.hero h1 { font-size: clamp(1.9rem, 4vw, 3.1rem); margin-bottom: 12px; }
.subtitle { max-width: 640px; margin: 0 auto 24px; opacity: 0.82; line-height: 1.55; }
.hero-actions { display: flex; justify-content: center; gap: 12px; flex-wrap: wrap; }
.cta {
  background: linear-gradient(135deg, var(--primary), #A855F7);
  color: #fff;
  border: none;
  border-radius: 12px;
  padding: 11px 20px;
  font-weight: 600;
  cursor: pointer;
}
.ghost {
  background: transparent;
  color: var(--text);
  border: 1px solid rgba(168, 85, 247, 0.4);
  border-radius: 12px;
  padding: 11px 20px;
  cursor: pointer;
}
.status-banner { margin-top: 14px; color: var(--accent); font-size: 0.9rem; min-height: 20px; }
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 16px;
  margin-top: 20px;
}
.card { padding: 20px; }
.card h3 { margin: 10px 0 8px; }
.card p { opacity: 0.8; line-height: 1.5; font-size: 0.92rem; }
.chip {
  display: inline-block;
  font-size: 0.72rem;
  padding: 4px 10px;
  border-radius: 8px;
  background: rgba(124, 58, 237, 0.25);
  color: var(--accent);
}
.footer-cta { margin-top: 24px; text-align: center; }
.inline-form { display: flex; gap: 10px; justify-content: center; margin-top: 16px; flex-wrap: wrap; }
.inline-form input {
  padding: 11px 14px;
  border-radius: 12px;
  border: 1px solid rgba(168, 85, 247, 0.35);
  background: rgba(0, 0, 0, 0.25);
  color: var(--text);
  min-width: 220px;
}
        """.trimIndent()

        val appJs = """
function handleGetStarted() {
  const el = document.getElementById('status-banner');
  if (el) el.textContent = '$jsName initialized successfully in live preview.';
}

function toggleAccent() {
  const root = document.documentElement;
  const current = getComputedStyle(root).getPropertyValue('--accent').trim();
  root.style.setProperty('--accent', current === '#F5D061' ? '#38BDF8' : '#F5D061');
}

function submitInquiry(event) {
  event.preventDefault();
  const input = document.getElementById('emailInput');
  const el = document.getElementById('status-banner');
  if (el && input) {
    el.textContent = 'Subscribed ' + input.value + ' for $jsName updates.';
    input.value = '';
  }
}
        """.trimIndent()

        val files = mutableListOf(
            GeneratedFile("index.html", indexHtml, "html"),
            GeneratedFile("styles.css", stylesCss, "css"),
            GeneratedFile("app.js", appJs, "js"),
        )

        if (technology.contains("React", ignoreCase = true)) {
            val safeJsonPkg = name.lowercase().replace(Regex("[^a-z0-9-]"), "-").ifBlank { "appforge-web" }
            files += GeneratedFile(
                "package.json",
                """
                {
                  "name": "$safeJsonPkg",
                  "version": "1.0.0",
                  "private": true,
                  "scripts": {
                    "dev": "vite",
                    "build": "vite build"
                  },
                  "dependencies": {
                    "react": "^19.0.0",
                    "react-dom": "^19.0.0"
                  }
                }
                """.trimIndent(),
                "json",
            )
            files += GeneratedFile(
                "src/App.jsx",
                """
                import React, { useState } from 'react';

                export default function App() {
                  const [activeTab, setActiveTab] = useState('Overview');
                  return (
                    <div className="container">
                      <h1>$htmlName</h1>
                      <p>$htmlDesc</p>
                      <div>Active View: {activeTab}</div>
                    </div>
                  );
                }
                """.trimIndent(),
                "jsx",
            )
        }
        return files
    }

    private fun buildAndroidFiles(
        name: String,
        description: String,
        packageName: String,
        technology: String,
        category: String,
        features: List<String>,
        palette: ThemeColors,
    ): List<GeneratedFile> {
        val pkgPath = packageName.replace('.', '/')
        val xmlName = InputSanitizer.escapeXml(name)
        val xmlDesc = InputSanitizer.escapeXml(description)
        val ktName = escapeKotlinString(name)
        val ktDesc = escapeKotlinString(description)
        val ktCategory = escapeKotlinString(category)

        val featureListCode = features.ifEmpty { listOf("Dashboard", "Quick Actions", "Settings") }
            .joinToString(", ") { "\"${escapeKotlinString(it)}\"" }

        val manifest = """
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />

    <application
        android:allowBackup="false"
        android:usesCleartextTraffic="false"
        android:icon="@mipmap/ic_launcher"
        android:label="$xmlName"
        android:supportsRtl="true"
        android:theme="@style/Theme.Material3.DayNight.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
        """.trimIndent()

        val buildGradle = """
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "$packageName"
    compileSdk = 35

    defaultConfig {
        applicationId = "$packageName"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = ${!technology.contains("Java", ignoreCase = true)}
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
}
        """.trimIndent()

        val stringsXml = """
<resources>
    <string name="app_name">$xmlName</string>
    <string name="app_tagline">$xmlDesc</string>
</resources>
        """.trimIndent()

        val mainSource = if (technology.contains("Java", ignoreCase = true)) {
            GeneratedFile(
                path = "app/src/main/java/$pkgPath/MainActivity.java",
                language = "java",
                content = """
package $packageName;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView title = new TextView(this);
        title.setText("$ktName — $ktCategory");
        setContentView(title);
    }
}
                """.trimIndent(),
            )
        } else {
            GeneratedFile(
                path = "app/src/main/java/$pkgPath/MainActivity.kt",
                language = "kotlin",
                content = """
package $packageName

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import $packageName.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                HomeScreen()
            }
        }
    }
}

@Composable
fun HomeScreen() {
    val modules = remember { listOf($featureListCode) }
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("$ktName") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("$ktCategory", style = MaterialTheme.typography.labelLarge)
            Text("$ktDesc", style = MaterialTheme.typography.bodyMedium)
            modules.forEachIndexed { idx, module ->
                ElevatedCard(
                    onClick = { selectedTab = idx },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = module,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
                """.trimIndent(),
            )
        }

        val themeFile = GeneratedFile(
            path = "app/src/main/java/$pkgPath/ui/theme/Theme.kt",
            language = "kotlin",
            content = """
package $packageName.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BrandScheme = darkColorScheme(
    primary = Color(0xFF${palette.primaryHex.removePrefix("#")}),
    secondary = Color(0xFF${palette.secondaryHex.removePrefix("#")}),
    background = Color(0xFF${palette.bgHex.removePrefix("#")}),
    surface = Color(0xFF${palette.surfaceHex.removePrefix("#")}),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BrandScheme, content = content)
}
            """.trimIndent(),
        )

        return listOf(
            GeneratedFile("app/build.gradle.kts", buildGradle, "gradle"),
            GeneratedFile("app/src/main/AndroidManifest.xml", manifest, "xml"),
            GeneratedFile("app/src/main/res/values/strings.xml", stringsXml, "xml"),
            mainSource,
            themeFile,
        )
    }
}
