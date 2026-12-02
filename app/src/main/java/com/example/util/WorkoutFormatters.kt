package com.example.util

import com.example.data.local.WorkoutSessionWithSets
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class StreakInfo(
    val currentStreakDays: Int,
    val workoutsThisWeek: Int,
    val trainedToday: Boolean,
    val weekDaysTrained: List<Boolean> // Mon..Sun (7 entries)
)

data class DayKey(val year: Int, val month: Int, val dayOfMonth: Int) : Comparable<DayKey> {
    override fun compareTo(other: DayKey): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return dayOfMonth.compareTo(other.dayOfMonth)
    }

    fun previousDay(): DayKey {
        val cal = Calendar.getInstance().apply {
            set(year, month, dayOfMonth, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return DayKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    companion object {
        fun today(): DayKey = fromMillis(System.currentTimeMillis())

        fun fromMillis(millis: Long): DayKey {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return DayKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

object WorkoutFormatters {
    private val volumeFormatter = DecimalFormat("#,##0.#")
    private val weightFormatter = DecimalFormat("0.#")

    fun formatDurationClock(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationReadable(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return when {
            hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    fun formatVolumeKg(volumeKg: Double): String {
        return "${volumeFormatter.format(volumeKg.coerceAtLeast(0.0))} kg"
    }

    fun formatBodyWeight(weightKg: Double): String {
        return weightFormatter.format(weightKg)
    }

    fun formatSessionDate(millis: Long): String {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatSessionTime(millis: Long): String {
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return fmt.format(cal.time)
    }

    fun timeOfDayGreetingKey(): Int {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..11 -> 0 // Morning
            in 12..16 -> 1 // Afternoon
            else -> 2 // Evening
        }
    }

    fun computeStreak(sessions: List<WorkoutSessionWithSets>): StreakInfo {
        val trainedDays = sessions.map { DayKey.fromMillis(it.session.completedAtMillis) }.toSet()
        val today = DayKey.today()
        val trainedToday = today in trainedDays

        // Streak counts consecutive days ending today (or yesterday if not trained yet today)
        var cursor = if (trainedToday) today else today.previousDay()
        var streak = 0
        while (cursor in trainedDays) {
            streak++
            cursor = cursor.previousDay()
        }

        // Compute Mon..Sun of current week
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = when (dayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday)

        val weekFlags = mutableListOf<Boolean>()
        val weekKeys = mutableSetOf<DayKey>()
        repeat(7) {
            val key = DayKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            )
            weekFlags.add(key in trainedDays)
            weekKeys.add(key)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val workoutsThisWeek = sessions.count {
            DayKey.fromMillis(it.session.completedAtMillis) in weekKeys
        }

        return StreakInfo(
            currentStreakDays = streak,
            workoutsThisWeek = workoutsThisWeek,
            trainedToday = trainedToday,
            weekDaysTrained = weekFlags
        )
    }

    fun daysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Monday .. 6 for Sunday for the 1st of the given month. */
    fun firstDayOfMonthOffsetMonday(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }
}
