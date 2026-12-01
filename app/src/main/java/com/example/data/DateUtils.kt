package com.example.data

import java.util.Calendar
import java.util.concurrent.TimeUnit

object DateUtils {
    /**
     * Returns the local calendar day index since Jan 1, 1970.
     * Compatible with minSdk 24 without Java 8 desugaring.
     */
    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offsetMillis = calendar.timeZone.getOffset(calendar.timeInMillis)
        return TimeUnit.MILLISECONDS.toDays(calendar.timeInMillis + offsetMillis)
    }

    fun epochDayFor(year: Int, month1Based: Int, dayOfMonth: Int): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offsetMillis = calendar.timeZone.getOffset(calendar.timeInMillis)
        return TimeUnit.MILLISECONDS.toDays(calendar.timeInMillis + offsetMillis)
    }

    fun millisUntilNextTime(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nextTarget = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (nextTarget.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    /**
     * Computes milliseconds remaining until the next 8:00 AM local time.
     */
    fun millisUntilNext8Am(nowMillis: Long = System.currentTimeMillis()): Long {
        return millisUntilNextTime(hour = 8, minute = 0, nowMillis = nowMillis)
    }
}
