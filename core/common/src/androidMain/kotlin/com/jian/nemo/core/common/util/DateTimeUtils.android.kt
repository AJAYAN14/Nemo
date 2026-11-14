package com.jian.nemo.core.common.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.datetime.LocalDate

actual object DateTimeUtils {

    private var serverTimeOffset: Long = 0L

    actual fun setServerTimeOffset(offset: Long) {
        serverTimeOffset = offset
    }

    actual fun getCurrentCompensatedMillis(): Long {
        return System.currentTimeMillis() + serverTimeOffset
    }

    private const val ISO_8601_PATTERN_WITH_MILLIS = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
    private const val DISPLAY_PATTERN_FULL = "yyyy/MM/dd HH:mm"

    fun parseIso8601(timeString: String?): Date? {
        if (timeString.isNullOrEmpty()) return null
        return try {
            val instant = java.time.Instant.parse(timeString)
            Date.from(instant)
        } catch (e: Exception) {
            try {
                val cleanTime = timeString.substringBefore('Z')
                val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.parse(cleanTime)
            } catch (e2: Exception) {
                null
            }
        }
    }

    fun formatIso8601(date: Date): String {
        val sdf = SimpleDateFormat(ISO_8601_PATTERN_WITH_MILLIS, Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(date)
    }

    fun formatDisplay(date: Date): String {
        val sdf = SimpleDateFormat(DISPLAY_PATTERN_FULL, Locale.getDefault())
        return sdf.format(date)
    }

    actual fun getCurrentEpochDay(): Long {
        return getCurrentCompensatedMillis() / (1000 * 60 * 60 * 24)
    }

    actual fun getTodayEpochDay(): Long = getCurrentEpochDay()

    actual fun getLearningDay(resetHour: Int): Long {
        return toLearningDay(getCurrentCompensatedMillis(), resetHour)
    }

    actual fun toLearningDay(millis: Long, resetHour: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = millis
        if (calendar.get(Calendar.HOUR_OF_DAY) < resetHour) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        return java.time.LocalDate.of(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        ).toEpochDay()
    }

    actual fun epochDayToLocalDate(epochDay: Long): LocalDate {
        return LocalDate.fromEpochDays(epochDay.toInt())
    }

    fun epochDayToJavaLocalDate(epochDay: Long): java.time.LocalDate {
        return java.time.LocalDate.ofEpochDay(epochDay)
    }

    actual fun localDateToEpochDay(localDate: LocalDate): Long {
        return localDate.toEpochDays().toLong()
    }

    actual fun timestampToEpochDay(millis: Long): Long {
        return millis / (1000 * 60 * 60 * 24)
    }

    actual fun daysBetween(start: Long, end: Long): Int {
        return (end - start).toInt()
    }

    actual fun epochDayToString(epochDay: Long): String {
        return epochDayToLocalDate(epochDay).toString()
    }

    actual fun formatEpochDayToDisplay(epochDay: Long): String {
        val date = epochDayToLocalDate(epochDay)
        val monthStr = date.monthNumber.toString().padStart(2, '0')
        val dayStr = date.dayOfMonth.toString().padStart(2, '0')
        return "${monthStr}月${dayStr}日"
    }

    actual fun getStartOfWeekEpochDay(epochDay: Long): Long {
        val dayOfWeekIndex = ((epochDay + 3) % 7 + 7) % 7
        return epochDay - dayOfWeekIndex
    }
}
