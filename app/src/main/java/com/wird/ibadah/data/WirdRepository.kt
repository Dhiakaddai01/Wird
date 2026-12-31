package com.wird.ibadah.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.AiActivityEntry
import com.wird.ibadah.model.AiAgent
import com.wird.ibadah.model.AiChat
import com.wird.ibadah.model.AppPreferences
import com.wird.ibadah.model.AppState
import com.wird.ibadah.model.CalendarDay
import com.wird.ibadah.model.ChallengeItem
import com.wird.ibadah.model.DailyPlan
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.DuaReading
import com.wird.ibadah.model.HadithCatalog
import com.wird.ibadah.model.HadithItem
import com.wird.ibadah.model.IdeaNote
import com.wird.ibadah.model.NightSession
import com.wird.ibadah.model.PrayerSchedule
import com.wird.ibadah.model.PrivateDayRecord
import com.wird.ibadah.model.PrivateWorshipStats
import com.wird.ibadah.model.QuranFavorite
import com.wird.ibadah.model.ReflectionItem
import com.wird.ibadah.model.ReminderItem
import com.wird.ibadah.model.ShareItem
import com.wird.ibadah.model.SharedAttachment
import com.wird.ibadah.model.ThematicVerseGroup
import com.wird.ibadah.model.UsageRecords
import com.wird.ibadah.model.UserProfile
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.util.Base64
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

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
    private val privateWorshipDir = File(dataDir, "private-worship")
    private val aiDir = File(dataDir, "ai")
    private val settingsDir = File(dataDir, "settings")

    companion object {
        const val MAX_SHARED_FILES = 4
        const val MAX_SHARED_FILE_BYTES = 8L * 1024L * 1024L
        const val MAX_AI_AGENTS = 5
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"

        val allAgentResources = listOf(
            "dhikr/counters",
            "dhikr/archivedTotal",
            "dhikr/dailyTotals",
            "dua/items",
            "dua/favorites",
            "dua/readings",
            "challenges/active",
            "notifications/reminders",
            "quran/favorites",
            "reflections/reflections",
            "achievements/badges",
            "hadiths/custom",
            "calendar/events",
            "ideas/notes",
            "shares/items",
            "daily-plan/plan",
            "private-worship/night-sessions",
            "private-worship/days",
            "profile/user_stats",
            "usage/records",
            "ai/activity",
            "settings/preferences"
        )
    }

    init {
        dataDir.mkdirs()
        sharedMediaDir.mkdirs()
        privateWorshipDir.mkdirs()
        aiDir.mkdirs()
        settingsDir.mkdirs()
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

    private fun <T> writeJsonFile(relPath: String, serializer: KSerializer<T>, value: T, recordAudit: Boolean = true) {
        synchronized(lock) {
            val file = File(dataDir, "$relPath.json")
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(json.encodeToString(serializer, value), Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
            if (recordAudit && relPath != "ai/activity") {
                appendAiActivity("data_changed", relPath, "")
            }
        }
    }

    fun loadAppState(): AppState = synchronized(lock) {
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
            calendarEvents = readJsonFile("calendar/events", MapSerializer(String.serializer(), CalendarDay.serializer()), emptyMap()),
            ideaNotes = readJsonFile("ideas/notes", ListSerializer(IdeaNote.serializer()), emptyList()),
            shares = readJsonFile("shares/items", ListSerializer(ShareItem.serializer()), emptyList()),
            quranFavorites = readJsonFile("quran/favorites", ListSerializer(QuranFavorite.serializer()), emptyList()),
            dailyPlan = readJsonFile("daily-plan/plan", DailyPlan.serializer(), DailyPlan()),
            nightSessions = readJsonFile("private-worship/night-sessions", ListSerializer(NightSession.serializer()), emptyList()),
            profile = readJsonFile("profile/user_stats", UserProfile.serializer(), UserProfile()),
            usageRecords = readJsonFile("usage/records", UsageRecords.serializer(), UsageRecords()),
            aiChats = readJsonFile("ai/chats", ListSerializer(AiChat.serializer()), emptyList()),
            aiActivity = readJsonFile("ai/activity", ListSerializer(AiActivityEntry.serializer()), emptyList()),
            reminders = readJsonFile("notifications/reminders", ListSerializer(ReminderItem.serializer()), emptyList()),
            preferences = readJsonFile("settings/preferences", AppPreferences.serializer(), AppPreferences())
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

    fun saveCalendarEvents(map: Map<String, CalendarDay>) =
        writeJsonFile("calendar/events", MapSerializer(String.serializer(), CalendarDay.serializer()), map)

    fun saveIdeaNotes(list: List<IdeaNote>) =
        writeJsonFile("ideas/notes", ListSerializer(IdeaNote.serializer()), list)

    fun saveShares(list: List<ShareItem>) =
        writeJsonFile("shares/items", ListSerializer(ShareItem.serializer()), list)

    fun saveQuranFavorites(list: List<QuranFavorite>) =
        writeJsonFile("quran/favorites", ListSerializer(QuranFavorite.serializer()), list)

    fun saveDailyPlan(plan: DailyPlan) =
        writeJsonFile("daily-plan/plan", DailyPlan.serializer(), plan)

    fun saveNightSessions(list: List<NightSession>) =
        writeJsonFile("private-worship/night-sessions", ListSerializer(NightSession.serializer()), list)

    fun saveProfile(profile: UserProfile) =
        writeJsonFile("profile/user_stats", UserProfile.serializer(), profile)

    fun saveUsageRecords(records: UsageRecords) =
        writeJsonFile("usage/records", UsageRecords.serializer(), records, recordAudit = false)

    fun saveAiChats(chats: List<AiChat>) =
        writeJsonFile("ai/chats", ListSerializer(AiChat.serializer()), chats)

    fun saveReminders(reminders: List<ReminderItem>) =
        writeJsonFile("notifications/reminders", ListSerializer(ReminderItem.serializer()), reminders)

    fun savePreferences(preferences: AppPreferences) =
        writeJsonFile("settings/preferences", AppPreferences.serializer(), preferences)

    fun appendAiActivity(event: String, resource: String = "", detail: String = "", source: String = "application"): List<AiActivityEntry> =
        synchronized(lock) {
            val current = readJsonFile("ai/activity", ListSerializer(AiActivityEntry.serializer()), emptyList())
            val entry = AiActivityEntry(
                id = UUID.randomUUID().toString().replace("-", ""),
                at = Instant.now().toString(),
                event = event.take(60),
                resource = resource.take(120),
                source = source,
                detail = detail.take(160)
            )
            val updated = (current + entry).takeLast(2000)
            writeJsonFile("ai/activity", ListSerializer(AiActivityEntry.serializer()), updated, recordAudit = false)
            updated
        }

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

    // ---- Private Worship Day Records & Prayer Schedule Cache ----
    fun loadPrivateDayRecord(dateKey: String): PrivateDayRecord = synchronized(lock) {
        val file = File(privateWorshipDir, "$dateKey.json")
        if (!file.exists()) return PrivateDayRecord(date = dateKey)
        return try {
            json.decodeFromString(PrivateDayRecord.serializer(), file.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            PrivateDayRecord(date = dateKey)
        }
    }

    fun savePrivateDayRecord(record: PrivateDayRecord) = synchronized(lock) {
        val updated = record.copy(updatedAt = Instant.now().toString())
        val file = File(privateWorshipDir, "${record.date}.json")
        file.writeText(json.encodeToString(PrivateDayRecord.serializer(), updated), Charsets.UTF_8)
        appendAiActivity("data_changed", "private-worship/days", record.date)
    }

    fun loadAllPrivateDayRecords(): Map<String, PrivateDayRecord> = synchronized(lock) {
        val files = privateWorshipDir.listFiles { f -> f.name.matches(Regex("\\d{4}-\\d{2}-\\d{2}\\.json")) }
            ?: return emptyMap()
        val result = linkedMapOf<String, PrivateDayRecord>()
        for (file in files.sortedByDescending { it.name }) {
            val key = file.nameWithoutExtension
            runCatching {
                result[key] = json.decodeFromString(PrivateDayRecord.serializer(), file.readText(Charsets.UTF_8))
            }
        }
        result
    }

    fun computePrivateStats(): PrivateWorshipStats {
        val records = loadAllPrivateDayRecords().values
        val days = records.count { it.entries.isNotEmpty() }
        val allEntries = records.flatMap { it.entries }
        return PrivateWorshipStats(
            days = days,
            activities = allEntries.size,
            repetitions = allEntries.sumOf { it.repetitions.coerceAtLeast(0) },
            elapsedSeconds = allEntries.sumOf { it.elapsedSeconds.coerceAtLeast(0L) }
        )
    }

    fun loadPrayerScheduleCache(): MutableMap<String, PrayerSchedule> = synchronized(lock) {
        val file = File(privateWorshipDir, "prayer-times-cache.json")
        if (!file.exists()) return mutableMapOf()
        return try {
            json.decodeFromString(MapSerializer(String.serializer(), PrayerSchedule.serializer()), file.readText(Charsets.UTF_8)).toMutableMap()
        } catch (_: Exception) {
            mutableMapOf()
        }
    }

    fun savePrayerScheduleCache(cache: Map<String, PrayerSchedule>) = synchronized(lock) {
        val file = File(privateWorshipDir, "prayer-times-cache.json")
        file.parentFile?.mkdirs()
        file.writeText(json.encodeToString(MapSerializer(String.serializer(), PrayerSchedule.serializer()), cache), Charsets.UTF_8)
    }

    // ---- AI Keys & Agents ----
    fun readAiKey(provider: String): String = synchronized(lock) {
        val file = File(settingsDir, "$provider-key.json")
        if (!file.exists()) return ""
        return try {
            val obj = json.parseToJsonElement(file.readText(Charsets.UTF_8)).jsonObject
            (obj["key"] as? JsonPrimitive)?.content.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    fun saveAiKey(provider: String, key: String) = synchronized(lock) {
        val file = File(settingsDir, "$provider-key.json")
        file.parentFile?.mkdirs()
        val obj = JsonObject(mapOf("key" to JsonPrimitive(key.trim())))
        file.writeText(json.encodeToString(JsonObject.serializer(), obj), Charsets.UTF_8)
        appendAiActivity("provider_key_saved", "ai/$provider", "")
    }

    fun deleteAiKey(provider: String) = synchronized(lock) {
        val file = File(settingsDir, "$provider-key.json")
        if (file.exists()) file.delete()
        appendAiActivity("provider_key_deleted", "ai/$provider", "")
    }

    fun defaultAiAgent(): AiAgent {
        return AiAgent(
            id = "default",
            name = "مساعد وِرد",
            provider = "google",
            model = DEFAULT_GEMINI_MODEL,
            role = "data",
            goal = "ساعد المستخدم في فهم وتنظيم بيانات تطبيق وِرد، ونفّذ التغييرات المطلوبة بعد موافقته.",
            temperature = 0.2,
            maxOutputTokens = 4096,
            readResources = allAgentResources,
            writeResources = allAgentResources.filter { it != "ai/activity" }
        )
    }

    fun readAiAgents(): List<AiAgent> = synchronized(lock) {
        val file = File(aiDir, "agents.json")
        if (!file.exists()) return listOf(defaultAiAgent())
        return try {
            val list = json.decodeFromString(ListSerializer(AiAgent.serializer()), file.readText(Charsets.UTF_8))
            list.ifEmpty { listOf(defaultAiAgent()) }
        } catch (_: Exception) {
            listOf(defaultAiAgent())
        }
    }

    fun writeAiAgents(agents: List<AiAgent>) = synchronized(lock) {
        val clean = agents.take(MAX_AI_AGENTS).ifEmpty { listOf(defaultAiAgent()) }
        val file = File(aiDir, "agents.json")
        file.parentFile?.mkdirs()
        file.writeText(json.encodeToString(ListSerializer(AiAgent.serializer()), clean), Charsets.UTF_8)
        appendAiActivity("agents_updated", "ai/agents", "${clean.size} وكلاء")
    }

    fun readResourceAsJsonString(resource: String): String = synchronized(lock) {
        return when (resource) {
            "private-worship/days" -> json.encodeToString(
                MapSerializer(String.serializer(), PrivateDayRecord.serializer()),
                loadAllPrivateDayRecords()
            )
            else -> {
                val file = File(dataDir, "$resource.json")
                if (file.exists()) file.readText(Charsets.UTF_8) else "{}"
            }
        }
    }

    fun applyResourceJsonUpdate(resource: String, valueJson: String): Boolean = synchronized(lock) {
        return try {
            when (resource) {
                "dhikr/counters" -> saveDhikrCounters(json.decodeFromString(ListSerializer(DhikrCounter.serializer()), valueJson))
                "dhikr/archivedTotal" -> saveDhikrArchivedTotal(json.decodeFromString(Int.serializer(), valueJson))
                "dhikr/dailyTotals" -> saveDhikrDailyTotals(json.decodeFromString(MapSerializer(String.serializer(), Int.serializer()), valueJson))
                "dua/items" -> saveDuaItems(json.decodeFromString(ListSerializer(DuaItem.serializer()), valueJson))
                "dua/favorites" -> saveDuaFavorites(json.decodeFromString(ListSerializer(String.serializer()), valueJson))
                "dua/readings" -> saveDuaReadings(json.decodeFromString(ListSerializer(DuaReading.serializer()), valueJson))
                "challenges/active" -> saveChallenges(json.decodeFromString(ListSerializer(ChallengeItem.serializer()), valueJson))
                "reflections/reflections" -> saveReflections(json.decodeFromString(ListSerializer(ReflectionItem.serializer()), valueJson))
                "achievements/badges" -> saveAchievementBadges(json.decodeFromString(ListSerializer(String.serializer()), valueJson))
                "hadiths/custom" -> saveHadithsCustom(json.decodeFromString(ListSerializer(HadithItem.serializer()), valueJson))
                "calendar/events" -> saveCalendarEvents(json.decodeFromString(MapSerializer(String.serializer(), CalendarDay.serializer()), valueJson))
                "ideas/notes" -> saveIdeaNotes(json.decodeFromString(ListSerializer(IdeaNote.serializer()), valueJson))
                "shares/items" -> saveShares(json.decodeFromString(ListSerializer(ShareItem.serializer()), valueJson))
                "quran/favorites" -> saveQuranFavorites(json.decodeFromString(ListSerializer(QuranFavorite.serializer()), valueJson))
                "daily-plan/plan" -> saveDailyPlan(json.decodeFromString(DailyPlan.serializer(), valueJson))
                "private-worship/night-sessions" -> saveNightSessions(json.decodeFromString(ListSerializer(NightSession.serializer()), valueJson))
                "profile/user_stats" -> saveProfile(json.decodeFromString(UserProfile.serializer(), valueJson))
                "usage/records" -> saveUsageRecords(json.decodeFromString(UsageRecords.serializer(), valueJson))
                "notifications/reminders" -> saveReminders(json.decodeFromString(ListSerializer(ReminderItem.serializer()), valueJson))
                "settings/preferences" -> savePreferences(json.decodeFromString(AppPreferences.serializer(), valueJson))
                "private-worship/days" -> {
                    val map = json.decodeFromString(MapSerializer(String.serializer(), PrivateDayRecord.serializer()), valueJson)
                    for ((_, rec) in map) savePrivateDayRecord(rec)
                }
                else -> return false
            }
            appendAiActivity("assistant_change_approved", resource, "", source = "assistant")
            true
        } catch (_: Exception) {
            false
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

    // ---- JSON & ZIP Backup Export / Import (100% compatible with ibadah/app.py) ----
    private fun buildBackupMap(): Map<String, JsonElement> {
        val map = linkedMapOf<String, JsonElement>()
        val resourceFiles = listOf(
            "dhikr/counters", "dhikr/archivedTotal", "dhikr/dailyTotals",
            "dua/items", "dua/favorites", "dua/readings",
            "challenges/active", "notifications/reminders",
            "quran/favorites", "reflections/reflections",
            "achievements/badges", "hadiths/custom",
            "calendar/events", "ideas/notes", "shares/items",
            "daily-plan/plan", "private-worship/night-sessions",
            "profile/user_stats", "usage/records", "ai/chats",
            "ai/activity", "settings/preferences"
        )
        for (res in resourceFiles) {
            val file = File(dataDir, "$res.json")
            if (file.exists()) {
                runCatching { map[res] = json.parseToJsonElement(file.readText(Charsets.UTF_8)) }
            }
        }
        val daysMap = loadAllPrivateDayRecords().mapValues { (_, rec) ->
            json.encodeToJsonElement(PrivateDayRecord.serializer(), rec)
        }
        map["private-worship/days"] = JsonObject(daysMap)
        return map
    }

    fun exportBackupJson(output: OutputStream) = synchronized(lock) {
        val payload = buildBackupMap().toMutableMap()
        val mediaMap = linkedMapOf<String, JsonElement>()
        sharedMediaDir.listFiles()?.filter { it.isFile }?.forEach { file ->
            mediaMap[file.name] = JsonPrimitive(Base64.getEncoder().encodeToString(file.readBytes()))
        }
        payload["shared-media"] = JsonObject(mediaMap)
        output.write(json.encodeToString(JsonObject.serializer(), JsonObject(payload)).toByteArray(Charsets.UTF_8))
    }

    fun exportBackupZip(output: OutputStream) = synchronized(lock) {
        val payload = buildBackupMap()
        ZipOutputStream(output).use { zos ->
            zos.putNextEntry(ZipEntry("backup.json"))
            zos.write(json.encodeToString(JsonObject.serializer(), JsonObject(payload)).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            val manifest = JsonObject(
                mapOf(
                    "application" to JsonPrimitive("Wird"),
                    "formatVersion" to JsonPrimitive(2),
                    "createdAt" to JsonPrimitive(Instant.now().toString())
                )
            )
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(json.encodeToString(JsonObject.serializer(), manifest).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            sharedMediaDir.listFiles()?.filter { it.isFile }?.sortedBy { it.name }?.forEach { file ->
                zos.putNextEntry(ZipEntry("shared-media/${file.name}"))
                zos.write(file.readBytes())
                zos.closeEntry()
            }
        }
    }

    fun importBackupJson(input: InputStream): Result<AppState> = synchronized(lock) {
        return try {
            val raw = input.bufferedReader(Charsets.UTF_8).readText()
            val root = json.parseToJsonElement(raw).jsonObject
            val dataObj = root["data"]?.let { it as? JsonObject } ?: root
            applyBackupObject(dataObj)
            val mediaObj = dataObj["shared-media"] as? JsonObject
            if (mediaObj != null) {
                sharedMediaDir.listFiles()?.forEach { it.delete() }
                for ((name, elem) in mediaObj) {
                    val b64 = (elem as? JsonPrimitive)?.content ?: continue
                    sharedMediaFile(name)?.writeBytes(Base64.getDecoder().decode(b64))
                }
            }
            Result.success(loadAppState())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("ملف النسخة الاحتياطية غير صالح."))
        }
    }

    fun importBackupZip(input: InputStream): Result<AppState> = synchronized(lock) {
        return try {
            var backupObj: JsonObject? = null
            val mediaBytes = mutableMapOf<String, ByteArray>()
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val name = entry.name
                        if (name == "backup.json") {
                            val text = zis.readBytes().toString(Charsets.UTF_8)
                            backupObj = json.parseToJsonElement(text).jsonObject
                        } else if (name.startsWith("shared-media/")) {
                            val fileName = name.removePrefix("shared-media/")
                            mediaBytes[fileName] = zis.readBytes()
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val parsed = backupObj ?: return Result.failure(IllegalStateException("لا يحتوي الملف المضغوط على backup.json."))
            applyBackupObject(parsed)
            if (mediaBytes.isNotEmpty()) {
                sharedMediaDir.listFiles()?.forEach { it.delete() }
                for ((name, bytes) in mediaBytes) {
                    sharedMediaFile(name)?.writeBytes(bytes)
                }
            }
            Result.success(loadAppState())
        } catch (_: Exception) {
            Result.failure(IllegalStateException("تعذر قراءة ملف النسخة المضغوطة."))
        }
    }

    private fun applyBackupObject(obj: JsonObject) {
        for ((key, value) in obj) {
            when (key) {
                "private-worship/days" -> {
                    val map = json.decodeFromJsonElement(MapSerializer(String.serializer(), PrivateDayRecord.serializer()), value)
                    privateWorshipDir.listFiles { f -> f.name.matches(Regex("\\d{4}-\\d{2}-\\d{2}\\.json")) }
                        ?.forEach { it.delete() }
                    for ((_, rec) in map) savePrivateDayRecord(rec)
                }
                "shared-media" -> Unit
                else -> {
                    if (key in allAgentResources || key == "ai/chats") {
                        applyResourceJsonUpdate(key, value.toString())
                    }
                }
            }
        }
    }
}
