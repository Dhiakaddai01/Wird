package com.wird.ibadah.model

import kotlinx.serialization.Serializable

enum class WirdRoute(
    val id: String,
    val label: String,
    val glyph: String
) {
    HOME("home", "مساحة اليوم", "house"),
    DHIKR("dhikr", "المسبحة", "circle-dot"),
    DUA("dua", "الأدعية", "heart-handshake"),
    CHALLENGES("challenges", "التحديات", "flag-triangle-right"),
    REFLECTIONS("reflections", "التأملات", "sparkles"),
    ACHIEVEMENTS("achievements", "الإنجازات", "award"),
    CALENDAR("calendar", "تقويم الأنشطة", "calendar-days"),
    QURAN_FAVORITES("quran-favorites", "الآيات المفضلة", "heart"),
    DAILY_PLAN("daily-plan", "يومي", "list-check"),
    IDEAS("ideas", "مسودة الأفكار", "notebook-pen"),
    SHARES("shares", "مشاركاتي", "share-2"),
    AI_ASSISTANT("ai-assistant", "مساعد وِرد", "bot"),
    HADITHS("hadiths", "الأحاديث النبوية", "book-open-check"),
    USAGE("usage", "إحصاءات الاستخدام", "chart-column"),
    PRIVATE_WORSHIP("private-worship", "العبادات السرية", "moon-star"),
    PROFILE("profile", "بطاقة المسلم", "id-card"),
    SETTINGS("settings", "الإعدادات", "settings-2");

    companion object {
        fun fromId(id: String): WirdRoute = entries.firstOrNull { it.id == id } ?: HOME
    }
}

@Serializable
data class DhikrCounter(
    val id: String,
    val name: String,
    val goal: Int = 33,
    val count: Int = 0,
    val total: Int = 0,
    val activityDates: List<String> = emptyList(),
    val day: String = "",
    val createdAt: String = "",
    val sourceShareId: String = ""
)

@Serializable
data class DuaItem(
    val id: String,
    val title: String,
    val category: String = "دعاء",
    val text: String,
    val source: String = "",
    val audioUrl: String = "",
    val important: Boolean = false,
    val importantSince: String = "",
    val readCount: Int = 0,
    val lastReadAt: String = "",
    val sourceShareId: String = ""
)

@Serializable
data class DuaReading(
    val duaId: String,
    val day: String,
    val readAt: String
)

@Serializable
data class ChallengeItem(
    val id: String,
    val title: String,
    val duration: Int = 30,
    val frequency: String = "daily",
    val dates: List<String> = emptyList(),
    val paused: Boolean = false
)

@Serializable
data class ReflectionItem(
    val id: String,
    val verse: String,
    val reference: String,
    val text: String = "",
    val ayah: String = "",
    val sourceShareId: String = ""
)

@Serializable
data class CalendarAppointment(
    val id: String,
    val title: String = "",
    val category: String = "",
    val time: String = "",
    val reason: String = ""
)

@Serializable
data class CalendarDay(
    val active: Boolean = false,
    val note: String = "",
    val title: String = "",
    val appointments: List<CalendarAppointment> = emptyList()
)

@Serializable
data class DailyTask(
    val id: String,
    val title: String,
    val period: String = "custom",
    val whenLabel: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val category: String = "personal",
    val weekdays: List<Int> = listOf(0, 1, 2, 3, 4, 5, 6),
    val optional: Boolean = false,
    val details: String = "",
    val createdAt: String = "",
    val alwaysDone: Boolean = false,
    val alwaysDoneSince: String = ""
)

@Serializable
data class DailyDayRecord(
    val statuses: Map<String, String> = emptyMap(),
    val updatedAt: String = ""
)

@Serializable
data class DailyPlan(
    val tasks: List<DailyTask> = emptyList(),
    val days: Map<String, DailyDayRecord> = emptyMap()
)

@Serializable
data class SharedAttachment(
    val id: String,
    val name: String = "",
    val mimeType: String = "",
    val size: Long = 0
)

@Serializable
data class IdeaNote(
    val id: String,
    val title: String = "",
    val body: String = "",
    val pinned: Boolean = false,
    val updatedAt: String = "",
    val attachments: List<SharedAttachment> = emptyList(),
    val sourceShareId: String = ""
)

@Serializable
data class ShareItem(
    val id: String,
    val title: String = "",
    val text: String = "",
    val url: String = "",
    val receivedAt: String = "",
    val savedTo: String = "shares",
    val attachments: List<SharedAttachment> = emptyList()
)

@Serializable
data class QuranVerse(
    val text: String,
    val surah: String,
    val surahNumber: Int = 0,
    val ayah: Int,
    val category: String = ""
)

@Serializable
data class ThematicVerseGroup(
    val category: String,
    val glyph: String,
    val weight: Int,
    val verses: List<QuranVerse>
)

@Serializable
data class QuranFavorite(
    val id: String,
    val surah: String,
    val surahNumber: Int = 0,
    val ayah: Int,
    val text: String,
    val category: String = "",
    val addedAt: String = ""
)

@Serializable
data class NightActivity(
    val id: String,
    val type: String, // "qiyam", "dua", "quran", "dhikr", "other"
    val title: String,
    val elapsedSeconds: Long = 0,
    val timerStartedAt: String = "",
    val notes: String = "",
    val shafPairsGoal: Int = 4,
    val shafPairsDone: Int = 0,
    val witrRakahs: Int = 1,
    val witrDone: Boolean = false,
    val count: Int = 0,
    val targetCount: Int = 1,
    val durationMinutes: Int = 10,
    val text: String = "",
    val startPage: Int = 1,
    val currentPage: Int = 1,
    val targetPages: Int = 2,
    val dhikrName: String = "سبحان الله"
)

@Serializable
data class NightSession(
    val id: String,
    val nightDate: String = "",
    val windowStartAt: String = "",
    val fajrAt: String = "",
    val startedAt: String = "",
    val endedAt: String = "",
    val endReason: String = "",
    val status: String = "active",
    val activities: List<NightActivity> = emptyList()
)

@Serializable
data class PrayerSchedule(
    val date: String,
    val isha: String,
    val fajr: String,
    val hijri: String = ""
)

data class NightWindow(
    val nightDate: String,
    val startAt: String,
    val fajrAt: String,
    val status: String // "open" or "upcoming"
)

@Serializable
data class PrivateDayEntry(
    val id: String,
    val name: String,
    val timerMode: String = "up",
    val targetSeconds: Long = 0,
    val elapsedSeconds: Long = 0,
    val repetitions: Int = 0,
    val startedAt: String? = null,
    val createdAt: String = ""
)

@Serializable
data class PrivateDayRecord(
    val date: String,
    val entries: List<PrivateDayEntry> = emptyList(),
    val archivedAt: String? = null,
    val updatedAt: String = ""
)

data class PrivateWorshipStats(
    val days: Int = 0,
    val activities: Int = 0,
    val repetitions: Int = 0,
    val elapsedSeconds: Long = 0
)

@Serializable
data class UserProfile(
    val name: String = "",
    val title: String = "",
    val city: String = "",
    val country: String = "",
    val zone: String = "",
    val focus: String = "",
    val quranPlan: String = "",
    val favoriteSurah: String = "",
    val preferredDhikr: String = "",
    val favoriteSection: String = "",
    val appGoal: String = "",
    val occupation: String = "",
    val education: String = "",
    val familyRole: String = "",
    val healthFocus: String = "",
    val learningFocus: String = "",
    val lifeGoal: String = "",
    val strengths: String = "",
    val values: String = "",
    val personalProject: String = "",
    val dailyRoutine: String = "",
    val commitment: String = "",
    val silence: String = "",
    val review: String = "",
    val calm: String = "",
    val intention: String = "",
    val gratitude: String = "",
    val motto: String = "",
    val about: String = "",
    val photo: String = ""
)

@Serializable
data class UsageEvent(
    val at: String,
    val route: String,
    val kind: String,
    val value: String = ""
)

@Serializable
data class UsageThemeChange(
    val at: String,
    val value: String
)

@Serializable
data class UsageDay(
    val visits: Int = 0,
    val seconds: Long = 0,
    val routeSeconds: Map<String, Long> = emptyMap(),
    val routeVisits: Map<String, Int> = emptyMap(),
    val actions: Map<String, Int> = emptyMap(),
    val themes: List<UsageThemeChange> = emptyList()
)

@Serializable
data class UsageSession(
    val startedAt: String,
    val endedAt: String = "",
    val seconds: Long = 0,
    val routeSeconds: Map<String, Long> = emptyMap(),
    val routeVisits: Map<String, Int> = emptyMap(),
    val events: List<UsageEvent> = emptyList()
)

@Serializable
data class UsageRecords(
    val version: Int = 1,
    val days: Map<String, UsageDay> = emptyMap(),
    val sessions: List<UsageSession> = emptyList()
)

@Serializable
data class ReminderItem(
    val id: String,
    val kind: String = "general",
    val title: String = "تذكير",
    val body: String = "لديك تذكير جديد.",
    val section: String = "general",
    val itemId: String = "",
    val enabled: Boolean = true,
    val triggerAt: String,
    val createdAt: String = "",
    val repeatMinutes: Int = 0,
    val lastFiredAt: String = ""
)

@Serializable
data class NotificationCategorySetting(
    val enabled: Boolean = false,
    val repeatEnabled: Boolean = false,
    val intervalMinutes: Int = 240,
    val title: String = "",
    val body: String = ""
)

@Serializable
data class NotificationSettings(
    val enabled: Boolean = true,
    val delivery: String = "auto",
    val categories: Map<String, NotificationCategorySetting> = defaultCategories()
) {
    companion object {
        fun defaultCategories(): Map<String, NotificationCategorySetting> = mapOf(
            "dhikr" to NotificationCategorySetting(
                enabled = true,
                repeatEnabled = false,
                intervalMinutes = 240,
                title = "تذكير الأذكار",
                body = "حان وقت وردك من الذكر."
            ),
            "dua" to NotificationCategorySetting(
                enabled = true,
                repeatEnabled = false,
                intervalMinutes = 360,
                title = "تذكير الدعاء",
                body = "خصص لحظة لدعاء تحبه."
            ),
            "calendar" to NotificationCategorySetting(
                enabled = true,
                repeatEnabled = false,
                intervalMinutes = 15,
                title = "موعد في التقويم",
                body = "لديك موعد أو نشاط قريب."
            )
        )
    }
}

@Serializable
data class HadithSource(
    val collection: String = "",
    val number: String = ""
)

@Serializable
data class HadithItem(
    val id: String,
    val category: String = "",
    val text: String,
    val narrator: String = "",
    val sources: List<HadithSource> = emptyList(),
    val grade: String = "",
    val image: String = "",
    val matchedHadithId: String = "",
    val addedAt: String = "",
    val importedImages: List<String> = emptyList()
)

@Serializable
data class HadithCategory(
    val id: String,
    val title: String,
    val icon: String = "book-open-check",
    val hadiths: List<HadithItem> = emptyList()
)

@Serializable
data class HadithCatalog(
    val categories: List<HadithCategory> = emptyList()
)

@Serializable
data class AiAttachment(
    val name: String,
    val type: String,
    val size: Long = 0,
    val localPath: String = ""
)

@Serializable
data class AiActivityStep(
    val type: String,
    val resource: String = "",
    val summary: String
)

@Serializable
data class AiPendingAction(
    val id: String,
    val resource: String,
    val description: String,
    val preview: String,
    val previousPreview: String,
    val proposedJson: String = "",
    val status: String = "pending" // "pending", "applied", "cancelled"
)

@Serializable
data class AiMessage(
    val id: String,
    val role: String, // "user", "assistant"
    val text: String = "",
    val agentName: String = "",
    val attachments: List<AiAttachment> = emptyList(),
    val activity: List<AiActivityStep> = emptyList(),
    val pendingActions: List<AiPendingAction> = emptyList(),
    val createdAt: String = "",
    val retryMessageId: String = "",
    val isError: Boolean = false
)

@Serializable
data class AiChat(
    val id: String,
    val title: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
    val messages: List<AiMessage> = emptyList()
)

@Serializable
data class AiAgent(
    val id: String,
    val name: String,
    val provider: String = "google", // "google" or "openrouter"
    val model: String = "gemini-2.5-flash",
    val role: String = "data",
    val goal: String = "",
    val temperature: Double = 0.2,
    val maxOutputTokens: Int = 4096,
    val allowCodeRead: Boolean = false,
    val allowCodeEdits: Boolean = false,
    val allowTests: Boolean = false,
    val allowAgentConsult: Boolean = false,
    val readResources: List<String> = emptyList(),
    val writeResources: List<String> = emptyList()
)

@Serializable
data class AiActivityEntry(
    val id: String,
    val at: String,
    val event: String,
    val resource: String = "",
    val source: String = "application",
    val detail: String = ""
)

@Serializable
data class AiModelInfo(
    val id: String,
    val displayName: String = ""
)

@Serializable
data class AppPreferences(
    val theme: String = "dark", // "system", "light", "dark"
    val haptics: Boolean = true,
    val reduceMotion: Boolean = false,
    val homeSort: String = "activity", // "activity", "frequent", "priority", "manual"
    val homeSections: List<String> = listOf(
        "daily-plan", "dua", "quran-favorites", "reflections", "private-worship", "calendar", "ideas"
    ),
    val homeOrder: List<String> = emptyList(),
    val favoriteVerseLayout: String = "grid", // "grid", "list"
    val desktopMode: String = "auto", // "auto", "always", "off"
    val desktopSidebarSide: String = "right", // "right", "left"
    val desktopNavDisplay: String = "labels", // "labels", "icons"
    val desktopContentWidth: String = "wide", // "wide", "medium"
    val desktopCardStyle: String = "soft", // "soft", "flat"
    val desktopSidebarCollapsed: Boolean = false,
    val desktopQuickSections: List<String> = listOf("dhikr", "dua", "quran-favorites", "hadiths"),
    val notificationSettings: NotificationSettings = NotificationSettings(),
    val driveEmail: String = "",
    val driveClientId: String = ""
)

enum class ConnectionStatus(val label: String) {
    CHECKING("جارٍ التحقق من الاتصال"),
    ONLINE("متصل بالشبكة، والبيانات محفوظة محلياً"),
    SYNCING("جارٍ حفظ التغييرات على الجهاز"),
    OFFLINE("غير متصل بالشبكة، البيانات محفوظة محلياً")
}

data class AchievementItem(
    val id: String,
    val title: String,
    val description: String,
    val done: Boolean,
    val category: String,
    val difficulty: String
)

data class AppState(
    val dhikrCounters: List<DhikrCounter> = emptyList(),
    val dhikrArchivedTotal: Int = 0,
    val dhikrDailyTotals: Map<String, Int> = emptyMap(),
    val duaItems: List<DuaItem> = emptyList(),
    val duaFavorites: List<String> = emptyList(),
    val duaReadings: List<DuaReading> = emptyList(),
    val challenges: List<ChallengeItem> = emptyList(),
    val reflections: List<ReflectionItem> = emptyList(),
    val achievementBadges: List<String> = emptyList(),
    val hadithsCustom: List<HadithItem> = emptyList(),
    val calendarEvents: Map<String, CalendarDay> = emptyMap(),
    val ideaNotes: List<IdeaNote> = emptyList(),
    val shares: List<ShareItem> = emptyList(),
    val quranFavorites: List<QuranFavorite> = emptyList(),
    val dailyPlan: DailyPlan = DailyPlan(),
    val nightSessions: List<NightSession> = emptyList(),
    val profile: UserProfile = UserProfile(),
    val usageRecords: UsageRecords = UsageRecords(),
    val aiChats: List<AiChat> = emptyList(),
    val aiActivity: List<AiActivityEntry> = emptyList(),
    val reminders: List<ReminderItem> = emptyList(),
    val preferences: AppPreferences = AppPreferences()
)
