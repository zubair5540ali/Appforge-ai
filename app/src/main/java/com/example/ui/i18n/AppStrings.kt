package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.LayoutDirection

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val layoutDirection: LayoutDirection,
) {
    ENGLISH("en", "English", "English", LayoutDirection.Ltr),
    URDU("ur", "Urdu", "اردو", LayoutDirection.Rtl),
    ARABIC("ar", "Arabic", "العربية", LayoutDirection.Rtl),
    ;

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

@Immutable
data class LocalizedStrings(
    val navHome: String,
    val navProjects: String,
    val navCreate: String,
    val navBuild: String,
    val navProfile: String,
    val tagline: String,
    val welcomeBack: String,
    val totalProjects: String,
    val androidApps: String,
    val websites: String,
    val aiCredits: String,
    val createNewApp: String,
    val createNewWebsite: String,
    val templates: String,
    val buildCenter: String,
    val recentProjects: String,
    val notifications: String,
    val supportCenter: String,
    val settings: String,
    val darkMode: String,
    val language: String,
    val signOut: String,
    val sampleAiNotice: String,
)

fun stringsFor(language: AppLanguage): LocalizedStrings = when (language) {
    AppLanguage.ENGLISH -> LocalizedStrings(
        navHome = "Home",
        navProjects = "Projects",
        navCreate = "Create",
        navBuild = "Build",
        navProfile = "Profile",
        tagline = "Build Your Dream App with AI",
        welcomeBack = "Welcome back",
        totalProjects = "Total",
        androidApps = "Android",
        websites = "Websites",
        aiCredits = "AI Credits",
        createNewApp = "Create New App",
        createNewWebsite = "Create New Website",
        templates = "Templates",
        buildCenter = "Build Center",
        recentProjects = "Recent Projects",
        notifications = "Notifications",
        supportCenter = "Help & Support",
        settings = "Settings",
        darkMode = "Dark Mode",
        language = "Language",
        signOut = "Sign Out",
        sampleAiNotice = "Sample AI Studio Mode — Enable Firebase AI Logic to connect live Gemini generation.",
    )
    AppLanguage.URDU -> LocalizedStrings(
        navHome = "ہوم",
        navProjects = "پروجیکٹس",
        navCreate = "بنائیں",
        navBuild = "بلڈ",
        navProfile = "پروفائل",
        tagline = "اے آئی کے ساتھ اپنا خوابیدہ ایپ بنائیں",
        welcomeBack = "خوش آمدید",
        totalProjects = "کل",
        androidApps = "اینڈرائیڈ",
        websites = "ویب سائٹس",
        aiCredits = "اے آئی کریڈٹس",
        createNewApp = "نئی ایپ بنائیں",
        createNewWebsite = "نئی ویب سائٹ بنائیں",
        templates = "ٹیمپلیٹس",
        buildCenter = "بلڈ سینٹر",
        recentProjects = "حالیہ پروجیکٹس",
        notifications = "اطلاعات",
        supportCenter = "مدد اور سپورٹ",
        settings = "ترتیبات",
        darkMode = "ڈارک موڈ",
        language = "زبان",
        signOut = "لاگ آؤٹ",
        sampleAiNotice = "سیمپل اے آئی موڈ — لائیو جیمینی جنریشن کے لیے فائربیس اے آئی لاجک فعال کریں۔",
    )
    AppLanguage.ARABIC -> LocalizedStrings(
        navHome = "الرئيسية",
        navProjects = "المشاريع",
        navCreate = "إنشاء",
        navBuild = "البناء",
        navProfile = "الملف",
        tagline = "ابنِ تطبيق أحلامك بالذكاء الاصطناعي",
        welcomeBack = "مرحباً بعودتك",
        totalProjects = "الإجمالي",
        androidApps = "أندرويد",
        websites = "المواقع",
        aiCredits = "رصيد الذكاء",
        createNewApp = "إنشاء تطبيق جديد",
        createNewWebsite = "إنشاء موقع جديد",
        templates = "القوالب",
        buildCenter = "مركز البناء",
        recentProjects = "المشاريع الأخيرة",
        notifications = "الإشعارات",
        supportCenter = "المساعدة والدعم",
        settings = "الإعدادات",
        darkMode = "الوضع الداكن",
        language = "اللغة",
        signOut = "تسجيل الخروج",
        sampleAiNotice = "وضع الذكاء الاصطناعي التجريبي — فعّل Firebase AI Logic للاتصال المباشر بنموذج Gemini.",
    )
}

val LocalAppStrings = staticCompositionLocalOf { stringsFor(AppLanguage.ENGLISH) }
