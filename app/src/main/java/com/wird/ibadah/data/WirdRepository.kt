package com.wird.ibadah.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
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
import com.wird.ibadah.model.ReminderItem
import com.wird.ibadah.model.ShareItem
import com.wird.ibadah.model.SharedAttachment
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
        // Clean up any leftover data directories from removed sections and old broad Quran cache
        runCatching { File(dataDir, "ai").deleteRecursively() }
        runCatching { File(dataDir, "private-worship").deleteRecursively() }
        runCatching { File(dataDir, "calendar").deleteRecursively() }
        runCatching { File(dataDir, "reflections").deleteRecursively() }
        runCatching { File(dataDir, "quran/thematic-cache.json").delete() }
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
        val validIds = WirdRoute.enabledEntries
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
        val cleanLanguage = if (raw.language == "en") "en" else "ar"
        return raw.copy(
            language = cleanLanguage,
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
            achievementBadges = readJsonFile("achievements/badges", ListSerializer(String.serializer()), emptyList()),
            hadithsCustom = readJsonFile("hadiths/custom", ListSerializer(HadithItem.serializer()), emptyList()),
            hadithFavorites = readJsonFile("hadiths/favorites", ListSerializer(String.serializer()), emptyList()),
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

    fun saveAchievementBadges(list: List<String>) =
        writeJsonFile("achievements/badges", ListSerializer(String.serializer()), list)

    fun saveHadithsCustom(list: List<HadithItem>) =
        writeJsonFile("hadiths/custom", ListSerializer(HadithItem.serializer()), list)

    fun saveHadithFavorites(list: List<String>) =
        writeJsonFile("hadiths/favorites", ListSerializer(String.serializer()), list)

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

    // ---- Bundled Curated Thematic Quran Verses ----
    fun loadBundledThematicVerses(): List<com.wird.ibadah.model.ThematicVerseGroup> {
        return try {
            val text = context.assets.open("thematic_verses.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            json.decodeFromString(ListSerializer(com.wird.ibadah.model.ThematicVerseGroup.serializer()), text)
        } catch (_: Exception) {
            emptyList()
        }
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
        val extraTextParts = mutableListOf<String>()
        intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let {
            extraTextParts.add(it)
        }
        // Fallback to EXTRA_HTML_TEXT stripped cleanly if plain text missing
        if (extraTextParts.isEmpty()) {
            intent.getStringExtra(Intent.EXTRA_HTML_TEXT)
                ?.replace(Regex("<[^>]+>"), " ")
                ?.replace(Regex("\\s+"), " ")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.let { extraTextParts.add(it) }
        }

        val uris = LinkedHashSet<Uri>()
        if (action == Intent.ACTION_SEND) {
            @Suppress("DEPRECATION")
            val single = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (single != null) uris.add(single)
            // Some apps wrongly put a list inside ACTION_SEND
            @Suppress("DEPRECATION")
            val maybeList = runCatching { intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM) }.getOrNull()
            if (maybeList != null) uris.addAll(maybeList)
        } else {
            @Suppress("DEPRECATION")
            val list = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
            if (list != null) uris.addAll(list)
            @Suppress("DEPRECATION")
            val maybeSingle = runCatching { intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) }.getOrNull()
            if (maybeSingle != null) uris.add(maybeSingle)
        }

        // Always inspect ClipData too (used by Chrome, Files, Telegram, WhatsApp, Gallery)
        val clip = intent.clipData
        if (clip != null) {
            for (i in 0 until clip.itemCount) {
                val item = clip.getItemAt(i) ?: continue
                item.uri?.let { uris.add(it) }
                val clipText = item.text?.toString()?.trim().orEmpty()
                if (clipText.isNotBlank() && extraTextParts.none { it == clipText }) {
                    extraTextParts.add(clipText)
                }
            }
        }

        val combinedText = extraTextParts.joinToString("\n").trim()
        val attachments = mutableListOf<SharedAttachment>()
        val skippedCount = if (uris.size > MAX_SHARED_FILES) uris.size - MAX_SHARED_FILES else 0
        for (uri in uris.take(MAX_SHARED_FILES)) {
            val saved = runCatching { saveSharedUri(uri, resolver) }.getOrNull()
            if (saved != null) {
                attachments.add(saved)
            }
        }

        val detectedUrl = Regex("""https?://[^\s<>"']+""").find(combinedText)?.value
            ?.trimEnd(')', ',', '.', '!', '?', '،', '؛') ?: ""
        if (subject.isBlank() && combinedText.isBlank() && attachments.isEmpty()) {
            return if (uris.isNotEmpty()) {
                Result.failure(IllegalStateException("تعذر قراءة الملفات المشاركة أو تجاوز حجمها 8 ميجابايت."))
            } else {
                Result.failure(IllegalArgumentException("لم يصل محتوى قابل للحفظ."))
            }
        }

        val baseTitle = subject.ifBlank {
            combinedText.lines().firstOrNull { it.isNotBlank() }?.take(120)
                ?: attachments.firstOrNull()?.name
                ?: "مشاركة واردة"
        }
        val finalText = if (skippedCount > 0) {
            "$combinedText\n(ملاحظة: تم حفظ أول $MAX_SHARED_FILES مرفقات فقط)".trim()
        } else combinedText

        val share = ShareItem(
            id = "share-${UUID.randomUUID().toString().replace("-", "").take(12)}",
            title = baseTitle,
            text = finalText,
            url = detectedUrl,
            receivedAt = Instant.now().toString(),
            savedTo = "shares",
            attachments = attachments
        )
        return Result.success(share)
    }

    private fun saveSharedUri(uri: Uri, resolver: ContentResolver): SharedAttachment? {
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "content" && scheme != "file") return null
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
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx)?.takeIf { it.isNotBlank() } ?: displayName
                }
            }
        }
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_SHARED_FILE_BYTES) return null
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: return null
        if (bytes.isEmpty()) return null
        val hex = UUID.randomUUID().toString().replace("-", "")
        val id = "$hex$ext"
        File(sharedMediaDir, id).writeBytes(bytes)
        return SharedAttachment(id = id, name = displayName, mimeType = mime, size = bytes.size.toLong())
    }
}
