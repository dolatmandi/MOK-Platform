package com.example.util

import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

data class JalaliDateTimeParts(
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val timeZoneId: String = "Asia/Tehran"
) {
    fun formattedDate(): String {
        val monthName = JalaliCalendar.persianMonthName(month)
        return JalaliCalendar.toPersianDigits("$day $monthName $year")
    }

    fun formattedShortDate(): String {
        val mm = month.toString().padStart(2, '0')
        val dd = day.toString().padStart(2, '0')
        return JalaliCalendar.toPersianDigits("$year/$mm/$dd")
    }

    fun formattedTime(): String {
        val hh = hour.toString().padStart(2, '0')
        val min = minute.toString().padStart(2, '0')
        return JalaliCalendar.toPersianDigits("$hh:$min")
    }
}

object JalaliCalendar {
    val persianMonths = arrayOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val supportedTimeZones: List<Pair<String, String>> = listOf(
        "Asia/Tehran" to "ایران / تهران (IRST)",
        "UTC" to "زمان هماهنگ جهانی (UTC)"
    )

    fun persianMonthName(month: Int): String = persianMonths.getOrElse(month - 1) { "" }

    fun isJalaliLeapYear(jy: Int): Boolean {
        val rem = ((jy + 1595) % 33 + 33) % 33
        return rem % 4 == 0 && rem != 32
    }

    fun daysInJalaliMonth(jy: Int, jm: Int): Int = when {
        jm in 1..6 -> 31
        jm in 7..11 -> 30
        jm == 12 -> if (isJalaliLeapYear(jy)) 30 else 29
        else -> 30
    }

    fun toPersianDigits(input: String): String {
        val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatTimestamp(timestamp: Timestamp?): String {
        if (timestamp == null) return "امروز"
        return formatDate(timestamp.toDate())
    }

    fun formatDate(date: Date): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran")).apply { time = date }
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
        val monthName = persianMonths.getOrElse(jm - 1) { "" }
        return toPersianDigits("$jd $monthName $jy")
    }

    fun formatEpochJalaliDate(epochMs: Long, timeZoneId: String = "Asia/Tehran"): String {
        if (epochMs <= 0L) return ""
        return epochMsToJalaliParts(epochMs, timeZoneId).formattedDate()
    }

    fun formatEpochJalaliTime(epochMs: Long, timeZoneId: String = "Asia/Tehran"): String {
        if (epochMs <= 0L) return ""
        return epochMsToJalaliParts(epochMs, timeZoneId).formattedTime()
    }

    fun gregorianToJalali(gyInput: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gyInput + 1 else gyInput
        var days = 355666 + (365 * gyInput) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }

    fun jalaliToGregorian(jyInput: Int, jmInput: Int, jdInput: Int): Triple<Int, Int, Int> {
        val jm = jmInput.coerceIn(1, 12)
        val jd = jdInput.coerceIn(1, daysInJalaliMonth(jyInput, jm))
        var jy = jyInput + 1595
        var days = -355668 + (365 * jy) + ((jy / 33) * 8) + (((jy % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days--
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val isGLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isGLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun jalaliDateTimeToEpochMs(
        jy: Int,
        jm: Int,
        jd: Int,
        hour: Int = 0,
        minute: Int = 0,
        timeZoneId: String = "Asia/Tehran"
    ): Long {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { "Asia/Tehran" })
        val cal = Calendar.getInstance(tz).apply {
            clear()
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun epochMsToJalaliParts(
        epochMs: Long,
        timeZoneId: String = "Asia/Tehran"
    ): JalaliDateTimeParts {
        val safeTz = timeZoneId.ifBlank { "Asia/Tehran" }
        val tz = TimeZone.getTimeZone(safeTz)
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = if (epochMs > 0L) epochMs else ServerClock.nowMs()
        }
        val (jy, jm, jd) = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        return JalaliDateTimeParts(
            year = jy,
            month = jm,
            day = jd,
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            timeZoneId = safeTz
        )
    }

    private val ISO_FRACTION_REGEX = Regex("(\\.\\d{3})\\d+")
    private val ISO_OFFSET_REGEX = Regex("([+-]\\d{2}):(\\d{2})$")
    private val ISO_PATTERNS = arrayOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSX",
        "yyyy-MM-dd'T'HH:mm:ssX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss"
    )
    private val isoFormatters = object : ThreadLocal<Array<java.text.SimpleDateFormat>>() {
        override fun initialValue(): Array<java.text.SimpleDateFormat> {
            val utc = TimeZone.getTimeZone("UTC")
            return Array(ISO_PATTERNS.size) { idx ->
                java.text.SimpleDateFormat(ISO_PATTERNS[idx], java.util.Locale.US).apply {
                    timeZone = utc
                }
            }
        }
    }
    private const val MAX_ISO_CACHE_ENTRIES = 256
    private val formattedIsoCache = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > MAX_ISO_CACHE_ENTRIES
    }

    fun parseIsoEpochMs(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isBlank()) return null
        val normalized = clean
            .replace(ISO_FRACTION_REGEX, "$1")
            .replace(ISO_OFFSET_REGEX, "$1$2")
        val formatters = isoFormatters.get() ?: return null
        for (formatter in formatters) {
            val parsed = runCatching {
                formatter.parse(normalized)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return null
    }

    fun formatIsoDateTimeJalali(raw: String, fallback: String = ""): String {
        val clean = raw.trim()
        if (clean.isBlank()) return fallback
        synchronized(formattedIsoCache) {
            formattedIsoCache[clean]?.let { return it }
        }
        val ms = parseIsoEpochMs(clean) ?: return fallback.ifBlank { raw }
        val parts = epochMsToJalaliParts(ms, "Asia/Tehran")
        val formatted = "${parts.formattedDate()} • ${parts.formattedTime()}"
        synchronized(formattedIsoCache) {
            formattedIsoCache[clean] = formatted
        }
        return formatted
    }
}

