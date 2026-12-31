package com.wird.ibadah.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.AppPreferences
import com.wird.ibadah.model.AppState
import com.wird.ibadah.model.ChallengeItem
import com.wird.ibadah.model.DailyPlan
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.DuaReading
import com.wird.ibadah.model.HadithCatalog
import com.wird.ibadah.model.HadithItem
import com.wird.ibadah.model.IdeaNote
import com.wird.ibadah.model.QuranFavorite
import com.wird.ibadah.model.ReflectionItem
import com.wird.ibadah.model.ReminderItem
import com.wird.ibadah.model.ShareItem
import com.wird.ibadah.model.SharedAttachment
import com.wird.ibadah.model.ThematicVerseGroup
import com.wird.ibadah.model.UserProfile
import com.wird.ibadah.model.WirdRoute
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.util.UUID

class WirdRepository(private val context: Context) {

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        isLenient = true
    }

    private val lock = Any()
    private val dataDir = File(context.filesDir, "database")
    private val sharedMediaDir = File(dataDir, "shared-media")
    private val settingsDir = File(dataDir, "settings")

    companion object {
        const val MAX_SHARED_FILES = 4
        const val MAX_SHARED_FILE_BYTES = 8L * 1024L * 1024L
    }

    init {
        dataDir.mkdirs()
        sharedMediaDir.mkdirs()
        settingsDir.mkdirs()
        // Clean up any leftover data directories from removed sections
        runCatching { File(dataDir, "ai").deleteRecursively() }
        runCatching { File(dataDir, "private-worship").deleteRecursively() }
        runCatching { File(dataDir, "calendar").deleteRecursively() }
        runCatching { File(settingsDir, "google-key.json").delete() }
        runCatching { File(settingsDir, "openrouter-key.json").delete() }
    }

    private fun <T> readJsonFile(relPath: String, serializer: KSerializer<T>, default: T): T = synchronized(lock) {
        val file = File(dataDir, "$relPath.json")
        if (!file.exists()) return default
        return try {
            json.decodeFromString(serializer, file.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            default
        }
    }

    private fun <T> writeJsonFile(relPath: String, serializer: KSerializer<T>, value: T) {
        synchronized(lock) {
            val file = File(dataDir, "$relPath.json")
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(json.encodeToString(serializer, value), Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
        }
    }

    private fun sanitizePreferences(raw: AppPreferences): AppPreferences {
        val validIds = WirdRoute.entries
            .filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS }
            .map { it.id }
            .toSet()
        val cleanSections = raw.homeSections.filter { it in validIds }.distinct()
        val cleanOrder = raw.homeOrder.filter { it in validIds }.distinct()
        val cleanCategories = raw.notificationSettings.categories.filterKeys { it == "dhikr" || it == "dua" }
        val finalCategories = if (cleanCategories.isEmpty()) {
            com.wird.ibadah.model.NotificationSettings.defaultCategories()
        } else {
            cleanCategories
        }
        return raw.copy(
            homeSections = if (cleanSections.isEmpty()) AppPreferences().homeSections else cleanSections,
            homeOrder = cleanOrder,
            notificationSettings = raw.notificationSettings.copy(categories = finalCategories)
        )
    }

    fun loadAppState(): AppState = synchronized(lock) {
        val rawPrefs = readJsonFile("settings/preferences", AppPreferences.serializer(), AppPreferences())
        val rawReminders = readJsonFile("notifications/reminders", ListSerializer(ReminderItem.serializer()), emptyList())
        AppState(
            dhikrCounters = readJsonFile("dhikr/counters", ListSerializer(DhikrCounter.serializer()), emptyList()),
            dhikrArchivedTotal = readJsonFile("dhikr/archivedTotal", Int.serializer(), 0),
            dhikrDailyTotals = readJsonFile("dhikr/dailyTotals", MapSerializer(String.serializer(), Int.serializer()), emptyMap()),
            duaItems = readJsonFile("dua/items", ListSerializer(DuaItem.serializer()), emptyList()),
            duaFavorites = readJsonFile("dua/favorites", ListSerializer(String.serializer()), emptyList()),
            duaReadings = readJsonFile("dua/readings", ListSerializer(DuaReading.serializer()), emptyList()),
            challenges = readJsonFile("challenges/active", ListSerializer(ChallengeItem.serializer()), emptyList()),
            reflections = readJsonFile("reflections/reflections", ListSerializer(ReflectionItem.serializer()), emptyList()),
            achievementBadges = readJsonFile("achievements/badges", ListSerializer(String.serializer()), emptyList()),
            hadithsCustom = readJsonFile("hadiths/custom", ListSerializer(HadithItem.serializer()), emptyList()),
            ideaNotes = readJsonFile("ideas/notes", ListSerializer(IdeaNote.serializer()), emptyList()),
            shares = readJsonFile("shares/items", ListSerializer(ShareItem.serializer()), emptyList()),
            quranFavorites = readJsonFile("quran/favorites", ListSerializer(QuranFavorite.serializer()), emptyList()),
            dailyPlan = readJsonFile("daily-plan/plan", DailyPlan.serializer(), DailyPlan()),
            profile = readJsonFile("profile/user_stats", UserProfile.serializer(), UserProfile()),
            reminders = rawReminders.filter { it.kind != "calendar" && it.section != "calendar" },
            preferences = sanitizePreferences(rawPrefs)
        )
    }

    fun saveDhikrCounters(list: List<DhikrCounter>) =
        writeJsonFile("dhikr/counters", ListSerializer(DhikrCounter.serializer()), list)

    fun saveDhikrArchivedTotal(total: Int) =
        writeJsonFile("dhikr/archivedTotal", Int.serializer(), total)

    fun saveDhikrDailyTotals(map: Map<String, Int>) =
        writeJsonFile("dhikr/dailyTotals", MapSerializer(String.serializer(), Int.serializer()), map)

    fun saveDuaItems(list: List<DuaItem>) =
        writeJsonFile("dua/items", ListSerializer(DuaItem.serializer()), list)

    fun saveDuaFavorites(list: List<String>) =
        writeJsonFile("dua/favorites", ListSerializer(String.serializer()), list)

    fun saveDuaReadings(list: List<DuaReading>) =
        writeJsonFile("dua/readings", ListSerializer(DuaReading.serializer()), list)

    fun saveChallenges(list: List<ChallengeItem>) =
        writeJsonFile("challenges/active", ListSerializer(ChallengeItem.serializer()), list)

    fun saveReflections(list: List<ReflectionItem>) =
        writeJsonFile("reflections/reflections", ListSerializer(ReflectionItem.serializer()), list)

    fun saveAchievementBadges(list: List<String>) =
        writeJsonFile("achievements/badges", ListSerializer(String.serializer()), list)

    fun saveHadithsCustom(list: List<HadithItem>) =
        writeJsonFile("hadiths/custom", ListSerializer(HadithItem.serializer()), list)

    fun saveIdeaNotes(list: List<IdeaNote>) =
        writeJsonFile("ideas/notes", ListSerializer(IdeaNote.serializer()), list)

    fun saveShares(list: List<ShareItem>) =
        writeJsonFile("shares/items", ListSerializer(ShareItem.serializer()), list)

    fun saveQuranFavorites(list: List<QuranFavorite>) =
        writeJsonFile("quran/favorites", ListSerializer(QuranFavorite.serializer()), list)

    fun saveDailyPlan(plan: DailyPlan) =
        writeJsonFile("daily-plan/plan", DailyPlan.serializer(), plan)

    fun saveProfile(profile: UserProfile) =
        writeJsonFile("profile/user_stats", UserProfile.serializer(), profile)

    fun saveReminders(reminders: List<ReminderItem>) =
        writeJsonFile("notifications/reminders", ListSerializer(ReminderItem.serializer()), reminders)

    fun savePreferences(preferences: AppPreferences) =
        writeJsonFile("settings/preferences", AppPreferences.serializer(), sanitizePreferences(preferences))

    // ---- Bundled Hadiths ----
    fun loadBundledHadiths(): HadithCatalog {
        return try {
            val text = context.assets.open("hadiths.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            json.decodeFromString(HadithCatalog.serializer(), text)
        } catch (_: Exception) {
            HadithCatalog()
        }
    }

    // ---- Thematic Verses Cache ----
    fun loadCachedThematicVerses(): List<ThematicVerseGroup>? = synchronized(lock) {
        val file = File(dataDir, "quran/thematic-cache.json")
        if (!file.exists()) return null
        return try {
            val groups = json.decodeFromString(ListSerializer(ThematicVerseGroup.serializer()), file.readText(Charsets.UTF_8))
            if (groups.sumOf { it.verses.size } >= 300) groups else ThematicVerses.embeddedGroups
        } catch (_: Exception) {
            null
        }
    }

    fun saveCachedThematicVerses(groups: List<ThematicVerseGroup>) = synchronized(lock) {
        val file = File(dataDir, "quran/thematic-cache.json")
        file.parentFile?.mkdirs()
        file.writeText(json.encodeToString(ListSerializer(ThematicVerseGroup.serializer()), groups), Charsets.UTF_8)
    }

    // ---- Shared Media & Android Share Intent Ingestion ----
    fun sharedMediaFile(id: String): File? {
        if (!id.matches(Regex("[a-f0-9]{32}\\.[a-z0-9]{1,8}"))) return null
        return File(sharedMediaDir, id)
    }

    fun deleteShareWithMedia(shareId: String, currentShares: List<ShareItem>): List<ShareItem> {
        val target = currentShares.firstOrNull { it.id == shareId }
        target?.attachments?.forEach { att ->
            sharedMediaFile(att.id)?.delete()
        }
        val remaining = currentShares.filterNot { it.id == shareId }
        saveShares(remaining)
        return remaining
    }

    fun ingestShareIntent(intent: Intent, resolver: ContentResolver): Result<ShareItem> {
        val action = intent.action ?: return Result.failure(IllegalArgumentException("empty"))
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) {
            return Result.failure(IllegalArgumentException("unsupported"))
        }
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()
        val extraText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
        val uris = mutableListOf<Uri>()
        if (action == Intent.ACTION_SEND) {
            @Suppress("DEPRECATION")
            val single = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (single != null) uris.add(single)
        } else {
            @Suppress("DEPRECATION")
            val list = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
            if (list != null) uris.addAll(list)
        }
        if (uris.size > MAX_SHARED_FILES) {
            return Result.failure(IllegalStateException("يمكن مشاركة أربع مرفقات كحد أقصى في المرة الواحدة."))
        }
        val attachments = mutableListOf<SharedAttachment>()
        for (uri in uris) {
            val saved = saveSharedUri(uri, resolver) ?: return Result.failure(IllegalStateException("تعذر حفظ نوع الملف أو حجمه."))
            attachments.add(saved)
        }
        val detectedUrl = Regex("""https?://[^\s<>"']+""").find(extraText)?.value
            ?.trimEnd(')', ',', '.', '!', '?', '،', '؛') ?: ""
        if (subject.isBlank() && extraText.isBlank() && attachments.isEmpty()) {
            return Result.failure(IllegalArgumentException("لم يصل محتوى قابل للحفظ."))
        }
        val derivedTitle = subject.ifBlank {
            extraText.lines().firstOrNull { it.isNotBlank() }?.take(120)
                ?: attachments.firstOrNull()?.name
                ?: "مشاركة واردة"
        }
        val share = ShareItem(
            id = "share-${UUID.randomUUID().toString().replace("-", "").take(12)}",
            title = derivedTitle,
            text = extraText,
            url = detectedUrl,
            receivedAt = Instant.now().toString(),
            savedTo = "shares",
            attachments = attachments
        )
        return Result.success(share)
    }

    private fun saveSharedUri(uri: Uri, resolver: ContentResolver): SharedAttachment? {
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val ext = when (mime.lowercase()) {
            "image/jpeg", "image/jpg", "image/pjpeg" -> ".jpg"
            "image/png" -> ".png"
            "image/webp" -> ".webp"
            "image/gif" -> ".gif"
            "image/avif" -> ".avif"
            "text/plain" -> ".txt"
            "application/pdf" -> ".pdf"
            "audio/mpeg" -> ".mp3"
            "audio/ogg" -> ".ogg"
            "audio/mp4" -> ".m4a"
            "video/mp4" -> ".mp4"
            "video/webm" -> ".webm"
            "application/zip" -> ".zip"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> ".docx"
            else -> if (mime.startsWith("image/")) ".jpg" else if (mime.startsWith("video/")) ".mp4" else ".bin"
        }
        var displayName = "ملف$ext"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
            }
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (bytes.size > MAX_SHARED_FILE_BYTES) return null
        val hex = UUID.randomUUID().toString().replace("-", "")
        val id = "$hex$ext"
        File(sharedMediaDir, id).writeBytes(bytes)
        return SharedAttachment(id = id, name = displayName, mimeType = mime, size = bytes.size.toLong())
    }
}
