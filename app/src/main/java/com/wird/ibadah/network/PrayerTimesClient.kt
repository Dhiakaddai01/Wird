package com.wird.ibadah.network

import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.model.PrayerSchedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class PrayerTimesClient(
    private val repository: WirdRepository,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val aladhanFormat = DateTimeFormatter.ofPattern("dd-MM-yyyy")

    suspend fun fetchNightSchedules(
        baseDate: LocalDate = LocalDate.now(),
        city: String = "Mecca",
        country: String = "Saudi Arabia"
    ): Result<Map<String, PrayerSchedule>> = withContext(Dispatchers.IO) {
        val cleanCity = city.trim().ifBlank { "Mecca" }
        val cleanCountry = country.trim().ifBlank { "Saudi Arabia" }
        val cache = repository.loadPrayerScheduleCache()
        val dates = listOf(baseDate.minusDays(1), baseDate, baseDate.plusDays(1))
        try {
            val results = dates.map { date ->
                async { fetchDaySchedule(date, cleanCity, cleanCountry, cache) }
            }.awaitAll()
            val updated = cache.toMutableMap()
            results.forEach { schedule ->
                updated[cacheKey(cleanCity, cleanCountry, schedule.date)] = schedule
            }
            repository.savePrayerScheduleCache(updated)
            Result.success(results.associateBy { it.date })
        } catch (e: Exception) {
            val cachedList = dates.mapNotNull { cache[cacheKey(cleanCity, cleanCountry, it.toString())] }
            if (cachedList.size == 3) {
                Result.success(cachedList.associateBy { it.date })
            } else {
                Result.failure(
                    IllegalStateException(e.message ?: "تعذر جلب مواقيت العشاء والفجر لـ $cleanCity.")
                )
            }
        }
    }

    private fun fetchDaySchedule(
        date: LocalDate,
        city: String,
        country: String,
        cache: Map<String, PrayerSchedule>
    ): PrayerSchedule {
        val dateKey = date.toString()
        val cached = cache[cacheKey(city, country, dateKey)]
        val apiDate = date.format(aladhanFormat)
        val encodedCity = URLEncoder.encode(city, "UTF-8")
        val encodedCountry = URLEncoder.encode(country, "UTF-8")
        val url = "https://api.aladhan.com/v1/timingsByCity/$apiDate?city=$encodedCity&country=$encodedCountry&method=3"
        return try {
            val req = Request.Builder().url(url).header("Accept", "application/json").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("خطأ في خادم المواقيت (${resp.code})")
                val body = resp.body?.string() ?: throw IllegalStateException("رد فارغ من مصدر المواقيت.")
                val root = json.parseToJsonElement(body).jsonObject
                val data = root["data"]?.jsonObject ?: throw IllegalStateException("بيانات المواقيت غير مكتملة.")
                val timings = data["timings"]?.jsonObject ?: throw IllegalStateException("لم يرجع مصدر المواقيت جدولًا صالحًا.")
                val hijriObj = data["date"]?.jsonObject?.get("hijri")?.jsonObject
                val isha = (timings["Isha"]?.jsonPrimitive?.content ?: "").take(5)
                val fajr = (timings["Fajr"]?.jsonPrimitive?.content ?: "").take(5)
                if (!isha.matches(Regex("\\d{2}:\\d{2}")) || !fajr.matches(Regex("\\d{2}:\\d{2}"))) {
                    throw IllegalStateException("وقت العشاء أو الفجر غير صالح من مصدر المواقيت.")
                }
                val hijriDay = hijriObj?.get("day")?.jsonPrimitive?.content.orEmpty()
                val hijriMonth = hijriObj?.get("month")?.jsonObject?.get("ar")?.jsonPrimitive?.content.orEmpty()
                val hijriYear = hijriObj?.get("year")?.jsonPrimitive?.content.orEmpty()
                val hijri = listOf(hijriDay, hijriMonth, hijriYear).filter { it.isNotBlank() }.joinToString(" ")
                PrayerSchedule(date = dateKey, isha = isha, fajr = fajr, hijri = hijri)
            }
        } catch (e: Exception) {
            cached ?: throw e
        }
    }

    private fun cacheKey(city: String, country: String, dateKey: String): String {
        return "${city.lowercase()}|${country.lowercase()}|$dateKey"
    }
}
