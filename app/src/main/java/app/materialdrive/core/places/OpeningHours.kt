package app.materialdrive.core.places

import java.time.LocalDateTime

enum class OpenState { OPEN, CLOSED, UNKNOWN }

private const val DAY_MINUTES = 24 * 60
private val DAY_NAMES = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
private val WHITESPACE = Regex("\\s+")
private val AROUND_COMMA = Regex("\\s*,\\s*")
private val CLOCK = Regex("(\\d{1,2}):(\\d{2})")

// Minutes from the start of the day; an end past 1440 runs into the next day.
private typealias Interval = Pair<Int, Int>

fun openState(hours: String?, at: LocalDateTime): OpenState {
    if (hours.isNullOrBlank()) return OpenState.UNKNOWN
    val week = parseWeek(hours) ?: return OpenState.UNKNOWN
    val day = at.dayOfWeek.ordinal
    val minute = at.hour * 60 + at.minute
    val today = week[day].any { minute >= it.first && minute < it.second }
    val spill = week[(day + 6) % 7].any { it.second > DAY_MINUTES && minute < it.second - DAY_MINUTES }
    return if (today || spill) OpenState.OPEN else OpenState.CLOSED
}

private fun parseWeek(hours: String): List<List<Interval>>? {
    val week = MutableList(7) { emptyList<Interval>() }
    for (rule in hours.replace(AROUND_COMMA, ",").split(';').map { it.trim() }.filter { it.isNotEmpty() }) {
        val parts = rule.split(WHITESPACE)
        val days: List<Int>
        val times: String
        when {
            rule == "24/7" -> { days = week.indices.toList(); times = "00:00-24:00" }
            parts.size == 1 -> { days = week.indices.toList(); times = parts[0] }
            parts.size == 2 -> { days = parseDays(parts[0]) ?: return null; times = parts[1] }
            else -> return null
        }
        val intervals = parseTimes(times) ?: return null
        for (d in days) week[d] = intervals
    }
    return week
}

private fun parseDays(text: String): List<Int>? {
    val days = mutableListOf<Int>()
    for (item in text.split(',')) {
        val ends = item.split('-')
        val from = DAY_NAMES.indexOf(ends[0])
        val to = if (ends.size == 1) from else DAY_NAMES.indexOf(ends.getOrNull(1))
        if (ends.size > 2 || from < 0 || to < 0) return null
        var d = from
        while (true) {
            days += d
            if (d == to) break
            d = (d + 1) % 7
        }
    }
    return days
}

private fun parseTimes(text: String): List<Interval>? {
    if (text == "off") return emptyList()
    return text.split(',').map { range ->
        val ends = range.split('-')
        if (ends.size != 2) return null
        val start = parseClock(ends[0]) ?: return null
        var end = parseClock(ends[1]) ?: return null
        if (end <= start) end += DAY_MINUTES
        start to end
    }
}

private fun parseClock(text: String): Int? {
    val m = CLOCK.matchEntire(text) ?: return null
    val h = m.groupValues[1].toInt()
    val min = m.groupValues[2].toInt()
    if (min > 59 || h > 24 || (h == 24 && min != 0)) return null
    return h * 60 + min
}
