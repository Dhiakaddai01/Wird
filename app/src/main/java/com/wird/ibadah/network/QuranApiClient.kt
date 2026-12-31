package com.wird.ibadah.network

import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.ThematicVerseGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class QuranApiClient(
    private val repository: WirdRepository,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun loadThematicVerses(): List<ThematicVerseGroup> = withContext(Dispatchers.IO) {
        repository.loadCachedThematicVerses()?.let { cached ->
            if (cached.sumOf { it.verses.size } >= 300) return@withContext cached
        }
        try {
            val req = Request.Builder()
                .url("https://api.alquran.cloud/v1/quran/quran-uthmani")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext ThematicVerses.embeddedGroups
                val body = resp.body?.string() ?: return@withContext ThematicVerses.embeddedGroups
                val root = json.parseToJsonElement(body).jsonObject
                val groups = ThematicVerses.buildThematicVerseGroups(root)
                if (groups.sumOf { it.verses.size } >= 300) {
                    repository.saveCachedThematicVerses(groups)
                    return@withContext groups
                }
            }
        } catch (_: Exception) {
            // Offline fallback to embedded verses
        }
        ThematicVerses.embeddedGroups
    }
}
