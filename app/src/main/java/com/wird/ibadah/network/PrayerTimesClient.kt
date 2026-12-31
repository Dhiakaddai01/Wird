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

    suspend fun fetchNightSchedules(baseDate: LocalDate = LocalDate.now()): Result<Map<String, PrayerSchedule>> =
        withContext(Dispatchers.IO) {
            val cache = repository.loadPrayerScheduleCache()
            val dates = listOf(baseDate.minusDays(1), baseDate, baseDate.plusDays(1))
            try {
                val results = dates.map { date ->
                    async { fetchDaySchedule(date, cache) }
                }.awaitAll()
                val updated = cache.toMutableMap()
                results.forEach { updated[it.date] = it }
                repository.savePrayerScheduleCache(updated)
                Result.success(results.associateBy { it.date })
            } catch (e: Exception) {
                val cachedMap = dates.mapNotNull { cache[it.toString()] }
                if (cachedMap.size == 3) {
                    Result.success(cachedMap.associateBy { it.date })
                } else {
                    Result.failure(IllegalStateException(e.message ?: "تعذر جلب مواقيت العشاء والفجر لتندوف."))
                }
            }
        }

    private fun fetchDaySchedule(date: LocalDate, cache: Map<String, PrayerSchedule>): PrayerSchedule {
        val dateKey = date.toString()
        val cached = cache[dateKey]
        val apiDate = date.format(aladhanFormat)
        val url = "https://api.aladhan.com/v1/timingsByCity/$apiDate?city=Tindouf&country=Algeria&method=3"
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
}
