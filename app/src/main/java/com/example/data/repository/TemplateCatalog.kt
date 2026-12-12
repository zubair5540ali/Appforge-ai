package com.example.data.repository

import com.example.data.ai.AiGenerationRequest
import com.example.data.ai.GeneratedFile
import com.example.data.ai.SampleAiRepository
import kotlinx.coroutines.runBlocking

data class AppTemplate(
    val id: String,
    val title: String,
    val category: String,
    val platform: String, // ANDROID | WEBSITE
    val technology: String,
    val description: String,
    val features: List<String>,
    val designTheme: String,
    val packageName: String,
    val isMobileArtwork: Boolean,
)

object TemplateCatalog {
    val categories = listOf(
        "All",
        "Business Apps",
        "Quran Apps",
        "Education Apps",
        "Shopping Apps",
        "Games",
        "Utility Apps",
        "Portfolio Websites",
        "Landing Pages",
        "Dashboard Templates",
    )

    val templates: List<AppTemplate> = listOf(
        AppTemplate(
            id = "tpl_quran_noor",
            title = "Noor Al-Quran Companion",
            category = "Quran Apps",
            platform = "ANDROID",
            technology = "Kotlin Compose",
            description = "Surah index, audio recitation controls, daily ayah bookmarks, prayer times, and Qibla compass.",
            features = listOf("Surah Index", "Bookmarks", "Prayer Times", "Dark Gold Theme"),
            designTheme = "Royal Gold",
            packageName = "com.noor.qurancompanion",
            isMobileArtwork = true,
        ),
        AppTemplate(
            id = "tpl_biz_pulse",
            title = "PulseCRM Mobile Suite",
            category = "Business Apps",
            platform = "ANDROID",
            technology = "Kotlin Compose",
            description = "Client pipeline tracker, invoice generator, meeting scheduler, and revenue KPI dashboard.",
            features = listOf("Client Pipeline", "Invoices", "KPI Charts", "Team Alerts"),
            designTheme = "Obsidian Purple",
            packageName = "com.pulse.crmmobile",
            isMobileArtwork = true,
        ),
        AppTemplate(
            id = "tpl_edu_academy",
            title = "ScholarSphere LMS",
            category = "Education Apps",
            platform = "ANDROID",
            technology = "Kotlin Compose",
            description = "Interactive video lessons, spaced-repetition flashcards, quizzes, and certificate progress.",
            features = listOf("Course Modules", "Quizzes", "Flashcards", "Progress Badges"),
            designTheme = "Emerald Modern",
            packageName = "com.scholarsphere.lms",
            isMobileArtwork = true,
        ),
        AppTemplate(
            id = "tpl_shop_velvet",
            title = "VelvetCart Commerce",
            category = "Shopping Apps",
            platform = "ANDROID",
            technology = "Kotlin Compose",
            description = "Luxury storefront with curated collections, smart cart, wishlist sync, and order tracking.",
            features = listOf("Product Catalog", "Smart Cart", "Wishlist", "Order Tracker"),
            designTheme = "Royal Gold",
            packageName = "com.velvetcart.shop",
            isMobileArtwork = true,
        ),
        AppTemplate(
            id = "tpl_game_nebula",
            title = "Nebula Dash Arcade",
            category = "Games",
            platform = "ANDROID",
            technology = "Kotlin Compose",
            description = "Fast-paced neon reflex runner with combo multipliers, level progression, and high scores.",
            features = listOf("Canvas Engine", "Combo Score", "Level Select", "Haptic Feedback"),
            designTheme = "Obsidian Purple",
            packageName = "com.nebula.arcade",
            isMobileArtwork = true,
        ),
        AppTemplate(
            id = "tpl_util_vault",
            title = "OmniTool Pro Utilities",
            category = "Utility Apps",
            platform = "ANDROID",
            technology = "Java XML",
            description = "All-in-one unit converter, Pomodoro focus timer, QR tools, and quick notes.",
            features = listOf("Unit Converter", "Focus Timer", "Quick Notes", "Offline Ready"),
            designTheme = "Minimalist Light",
            packageName = "com.omnitool.pro",
            isMobileArtwork = true,
        ),
        AppTemplate(
            id = "tpl_web_portfolio",
            title = "Aurelia Studio Portfolio",
            category = "Portfolio Websites",
            platform = "WEBSITE",
            technology = "HTML/CSS/JS",
            description = "Editorial case-study showcase with glassmorphic project cards and client inquiry form.",
            features = listOf("Case Studies", "Responsive Grid", "Contact Form", "SEO Meta"),
            designTheme = "Obsidian Purple",
            packageName = "aurelia-studio.web",
            isMobileArtwork = false,
        ),
        AppTemplate(
            id = "tpl_web_landing",
            title = "Vanguard SaaS Launchpad",
            category = "Landing Pages",
            platform = "WEBSITE",
            technology = "React JSX",
            description = "High-converting product landing page with pricing tiers, feature bento grid, and waitlist.",
            features = listOf("Hero CTA", "Pricing Grid", "FAQ Accordion", "Waitlist Form"),
            designTheme = "Royal Gold",
            packageName = "vanguard-saas.web",
            isMobileArtwork = false,
        ),
        AppTemplate(
            id = "tpl_web_dashboard",
            title = "Apex Analytics Console",
            category = "Dashboard Templates",
            platform = "WEBSITE",
            technology = "React JSX",
            description = "Executive web telemetry console with KPI cards, filterable activity table, and theme switch.",
            features = listOf("KPI Cards", "Data Table", "Theme Switch", "Export CSV"),
            designTheme = "Obsidian Purple",
            packageName = "apex-console.web",
            isMobileArtwork = false,
        ),
    )

    suspend fun buildTemplateFiles(template: AppTemplate, aiRepo: SampleAiRepository): List<GeneratedFile> {
        return aiRepo.generateProject(
            AiGenerationRequest(
                name = template.title,
                description = template.description,
                packageName = template.packageName,
                platform = template.platform,
                technology = template.technology,
                category = template.category,
                designTheme = template.designTheme,
                features = template.features,
            )
        ).files
    }
}
