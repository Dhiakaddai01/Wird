package com.wird.ibadah.model

import com.wird.ibadah.FeatureFlags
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
    ACHIEVEMENTS("achievements", "الإنجازات", "award"),
    QURAN_FAVORITES("quran-favorites", "الآيات المفضلة", "heart"),
    DAILY_PLAN("daily-plan", "يومي", "list-check"),
    IDEAS("ideas", "مسودة الأفكار", "notebook-pen"),
    SHARES("shares", "مشاركاتي", "share-2"),
    HADITHS("hadiths", "الأحاديث النبوية", "book-open-check"),
    PROFILE("profile", "بطاقة المسلم", "id-card"),
    SETTINGS("settings", "الإعدادات", "settings-2");

    val isEnabled: Boolean
        get() = when (this) {
            ACHIEVEMENTS -> FeatureFlags.ACHIEVEMENTS_ENABLED
            DAILY_PLAN -> FeatureFlags.DAILY_PLAN_ENABLED
            else -> true
        }

    companion object {
        val enabledEntries: List<WirdRoute>
            get() = entries.filter { it.isEnabled }

        fun fromId(id: String): WirdRoute = enabledEntries.firstOrNull { it.id == id } ?: HOME
        fun fromIdOrNull(id: String): WirdRoute? = enabledEntries.firstOrNull { it.id == id }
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
    val frequency: String = "daily", // "daily", "weekly", "count"
    val category: String = "dhikr", // "quran", "dhikr", "dua", "prayer", "charity", "character"
    val targetPerPeriod: Int = 1,
    val dates: List<String> = emptyList(),
    val paused: Boolean = false,
    val graceDates: List<String> = emptyList(),
    val scheduledDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7), // ISO DayOfWeek 1=Mon .. 7=Sun
    val note: String = "",
    val startDate: String = ""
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
    val category: String = "",
    val textEn: String = "",
    val surahEn: String = "",
    val categoryEn: String = ""
)

@Serializable
data class ThematicVerseGroup(
    val category: String,
    val glyph: String,
    val weight: Int,
    val verses: List<QuranVerse>,
    val categoryEn: String = ""
)

@Serializable
data class QuranFavorite(
    val id: String,
    val surah: String,
    val surahNumber: Int = 0,
    val ayah: Int,
    val text: String,
    val category: String = "",
    val addedAt: String = "",
    val textEn: String = "",
    val surahEn: String = "",
    val categoryEn: String = ""
)

@Serializable
data class UserProfile(
    val name: String = "",
    val title: String = "",
    val city: String = "",
    val country: String = "",
    val motto: String = "",
    val about: String = "",
    val photo: String = "",
    val quranPlan: String = "",
    val favoriteSurah: String = "",
    val preferredDhikr: String = ""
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
            )
        )
    }
}

@Serializable
data class HadithSource(
    val collection: String = "",
    val number: String = "",
    val collectionEn: String = ""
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
    val importedImages: List<String> = emptyList(),
    val categoryEn: String = "",
    val textEn: String = "",
    val narratorEn: String = "",
    val gradeEn: String = ""
)

@Serializable
data class HadithCategory(
    val id: String,
    val title: String,
    val icon: String = "book-open-check",
    val hadiths: List<HadithItem> = emptyList(),
    val titleEn: String = ""
)

@Serializable
data class HadithCatalog(
    val categories: List<HadithCategory> = emptyList()
)

@Serializable
data class AppPreferences(
    val theme: String = "dark", // "system", "light", "dark"
    val language: String = "ar", // "ar" or "en"
    val haptics: Boolean = true,
    val homeSort: String = "default", // "default", "manual"
    val homeSections: List<String> = listOf(
        "dua", "quran-favorites", "hadiths", "challenges", "ideas"
    ),
    val homeOrder: List<String> = emptyList(),
    val favoriteVerseLayout: String = "grid", // "grid", "list"
    val notificationSettings: NotificationSettings = NotificationSettings()
)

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
    val achievementBadges: List<String> = emptyList(),
    val hadithsCustom: List<HadithItem> = emptyList(),
    val hadithFavorites: List<String> = emptyList(),
    val ideaNotes: List<IdeaNote> = emptyList(),
    val shares: List<ShareItem> = emptyList(),
    val quranFavorites: List<QuranFavorite> = emptyList(),
    val dailyPlan: DailyPlan = DailyPlan(),
    val profile: UserProfile = UserProfile(),
    val reminders: List<ReminderItem> = emptyList(),
    val preferences: AppPreferences = AppPreferences()
)
