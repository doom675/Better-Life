package com.example.util

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.data.local.entity.PrayerName
import com.example.data.prefs.UserPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CityPreset(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

data class ComputedPrayerEntry(
    val prayer: PrayerName,
    val timeMillis: Long,
    val formattedTime: String,
)

data class NextPrayerInfo(
    val prayer: PrayerName,
    val timeMillis: Long,
    val formattedTime: String,
    val isTomorrow: Boolean,
)

object PrayerTimeHelper {

    val METHOD_OPTIONS = listOf(
        "KARACHI" to "University of Islamic Sciences, Karachi",
        "MUSLIM_WORLD_LEAGUE" to "Muslim World League",
        "UMM_AL_QURA" to "Umm al-Qura (Makkah)",
        "ISNA" to "ISNA (North America)",
        "EGYPTIAN" to "Egyptian General Authority",
        "DUBAI" to "Dubai",
        "QATAR" to "Qatar",
        "KUWAIT" to "Kuwait",
        "SINGAPORE" to "Singapore",
        "MOON_SIGHTING" to "Moonsighting Committee",
    )

    val CITY_PRESETS = listOf(
        CityPreset("Karachi, Pakistan", 24.8607, 67.0011),
        CityPreset("Lahore, Pakistan", 31.5204, 74.3587),
        CityPreset("Islamabad, Pakistan", 33.6844, 73.0479),
        CityPreset("Faisalabad, Pakistan", 31.4504, 73.1350),
        CityPreset("Multan, Pakistan", 30.1575, 71.5249),
        CityPreset("Peshawar, Pakistan", 34.0151, 71.5249),
        CityPreset("Quetta, Pakistan", 30.1798, 66.9750),
        CityPreset("Makkah, Saudi Arabia", 21.3891, 39.8579),
        CityPreset("Madinah, Saudi Arabia", 24.5247, 39.5692),
        CityPreset("Riyadh, Saudi Arabia", 24.7136, 46.6753),
        CityPreset("Dubai, UAE", 25.2048, 55.2708),
        CityPreset("London, UK", 51.5072, -0.1276),
        CityPreset("New York, USA", 40.7128, -74.0060),
        CityPreset("Toronto, Canada", 43.6532, -79.3832),
        CityPreset("Istanbul, Turkey", 41.0082, 28.9784),
        CityPreset("Cairo, Egypt", 30.0444, 31.2357),
        CityPreset("Kuala Lumpur, Malaysia", 3.1390, 101.6869),
        CityPreset("Jakarta, Indonesia", -6.2088, 106.8456),
        CityPreset("Delhi, India", 28.7041, 77.1025),
        CityPreset("Dhaka, Bangladesh", 23.8103, 90.4125),
    )

    fun calculateForDate(
        prefs: UserPreferences,
        date: Date = Date(),
    ): List<ComputedPrayerEntry> {
        val coordinates = Coordinates(prefs.prayerLatitude, prefs.prayerLongitude)
        val dateComponents = DateComponents.from(date)
        val params = calculationMethodFromKey(prefs.prayerMethod).parameters.apply {
            madhab = if (prefs.prayerMadhab.equals("SHAFI", ignoreCase = true)) {
                Madhab.SHAFI
            } else {
                Madhab.HANAFI
            }
        }
        val pt = PrayerTimes(coordinates, dateComponents, params)
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())

        return listOf(
            ComputedPrayerEntry(PrayerName.FAJR, pt.fajr.time, fmt.format(pt.fajr)),
            ComputedPrayerEntry(PrayerName.DHUHR, pt.dhuhr.time, fmt.format(pt.dhuhr)),
            ComputedPrayerEntry(PrayerName.ASR, pt.asr.time, fmt.format(pt.asr)),
            ComputedPrayerEntry(PrayerName.MAGHRIB, pt.maghrib.time, fmt.format(pt.maghrib)),
            ComputedPrayerEntry(PrayerName.ISHA, pt.isha.time, fmt.format(pt.isha)),
        )
    }

    fun findNextPrayer(prefs: UserPreferences, nowMillis: Long = System.currentTimeMillis()): NextPrayerInfo {
        val todayList = calculateForDate(prefs, Date(nowMillis))
        val upcomingToday = todayList.firstOrNull { it.timeMillis > nowMillis }
        if (upcomingToday != null) {
            return NextPrayerInfo(
                prayer = upcomingToday.prayer,
                timeMillis = upcomingToday.timeMillis,
                formattedTime = upcomingToday.formattedTime,
                isTomorrow = false,
            )
        }
        val tomorrow = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }.time
        val fajrTomorrow = calculateForDate(prefs, tomorrow).first()
        return NextPrayerInfo(
            prayer = fajrTomorrow.prayer,
            timeMillis = fajrTomorrow.timeMillis,
            formattedTime = fajrTomorrow.formattedTime,
            isTomorrow = true,
        )
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffSeconds = ((targetMillis - nowMillis) / 1000L).coerceAtLeast(0L)
        val hours = diffSeconds / 3600L
        val mins = (diffSeconds % 3600L) / 60L
        val secs = diffSeconds % 60L
        return when {
            hours > 0 -> String.format(Locale.getDefault(), "%dh %02dm", hours, mins)
            else -> String.format(Locale.getDefault(), "%02dm %02ds", mins, secs)
        }
    }

    fun methodLabel(key: String): String {
        return METHOD_OPTIONS.firstOrNull { it.first == key }?.second
            ?: "University of Islamic Sciences, Karachi"
    }

    private fun calculationMethodFromKey(key: String): CalculationMethod = when (key) {
        "MUSLIM_WORLD_LEAGUE" -> CalculationMethod.MUSLIM_WORLD_LEAGUE
        "UMM_AL_QURA" -> CalculationMethod.UMM_AL_QURA
        "ISNA" -> CalculationMethod.NORTH_AMERICA
        "EGYPTIAN" -> CalculationMethod.EGYPTIAN
        "DUBAI" -> CalculationMethod.DUBAI
        "QATAR" -> CalculationMethod.QATAR
        "KUWAIT" -> CalculationMethod.KUWAIT
        "SINGAPORE" -> CalculationMethod.SINGAPORE
        "MOON_SIGHTING" -> CalculationMethod.MOON_SIGHTING_COMMITTEE
        else -> CalculationMethod.KARACHI
    }
}
