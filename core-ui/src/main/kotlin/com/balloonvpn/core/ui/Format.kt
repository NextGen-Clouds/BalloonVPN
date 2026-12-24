package com.balloonvpn.core.ui

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.balloonvpn.core.model.Bytes
import com.balloonvpn.core.model.DAY
import com.balloonvpn.core.model.HOUR
import com.balloonvpn.core.model.LocalText
import com.balloonvpn.core.model.MINUTE
import com.balloonvpn.core.model.Toman
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Numbers, amounts and dates in the language of the app. Inside a sentence Persian uses its own
 * digits. Speeds, pings, times and codes are technical: they keep Latin digits in both languages.
 */
class Format(val resources: Resources, val persian: Boolean, private val zone: TimeZone = TimeZone.getDefault()) {
    fun digits(text: String) = if (persian) text.persianDigits() else text

    fun n(value: Long): String = digits(grouped(value)).let { if (persian) it.replace(',', '٬') else it }
    fun n(value: Int) = n(value.toLong())

    fun decimal(value: Double, places: Int = 1): String {
        val text = String.format(Locale.ROOT, "%.${places}f", value).let { if ('.' in it) it.trimEnd('0').trimEnd('.') else it }
        return digits(text).let { if (persian) it.replace('.', '٫') else it }
    }

    fun percent(value: Int) = n(value) + if (persian) "٪" else "%"
    fun price(value: Toman) = resources.getString(R.string.price, n(value.amount))

    fun size(value: Bytes): String =
        if (value.value == 0L || value.gigabytes >= 1) resources.getString(R.string.gb, decimal(value.gigabytes))
        else resources.getString(R.string.mb, n(value.value / 1_048_576))

    /** Value and unit, such as 12.4 and MB/s. Null stays null and is shown as a dash. */
    fun speed(bytesPerSecond: Long?): Pair<String, String>? {
        val v = bytesPerSecond ?: return null
        return if (v >= 1_000_000) String.format(Locale.ROOT, "%.1f", v / 1_000_000.0) to "MB/s" else (v / 1_000).toString() to "KB/s"
    }

    fun plural(@PluralsRes id: Int, count: Int) = resources.getQuantityString(id, count, n(count))

    fun duration(minutes: Int): String =
        if (minutes >= 60) resources.getString(R.string.duration_hm, n(minutes / 60), n(minutes % 60)) else resources.getString(R.string.duration_m, n(minutes))

    fun text(value: LocalText) = if (persian) value.fa else value.en

    private fun calendar(at: Long) = Calendar.getInstance(zone, Locale.ROOT).apply { timeInMillis = at }

    fun date(at: Long, year: Boolean = true): String {
        val c = calendar(at)
        val (y, m, d) = Triple(c[Calendar.YEAR], c[Calendar.MONTH], c[Calendar.DAY_OF_MONTH])
        if (persian) {
            val j = Jalali.of(y, m + 1, d)
            return n(j.day) + " " + Jalali.months[j.month - 1] + if (year) " " + digits(j.year.toString()) else ""
        }
        return "$d ${english[m]}" + if (year) " $y" else ""
    }

    fun time(at: Long): String = calendar(at).let { digits(String.format(Locale.ROOT, "%02d:%02d", it[Calendar.HOUR_OF_DAY], it[Calendar.MINUTE])) }
    fun dateTime(at: Long) = date(at) + (if (persian) "، " else ", ") + time(at)

    /** Saturday to Friday in Persian, one or two letters. */
    fun weekday(at: Long): String = calendar(at)[Calendar.DAY_OF_WEEK].let { if (persian) persianDays[it - 1] else englishDays[it - 1] }

    fun ago(at: Long?, now: Long): String {
        val passed = now - (at ?: return resources.getString(R.string.never_checked))
        return when {
            passed < MINUTE -> resources.getString(R.string.now)
            passed < HOUR -> plural(R.plurals.minutes_ago, (passed / MINUTE).toInt())
            passed < DAY -> plural(R.plurals.hours_ago, (passed / HOUR).toInt())
            passed < 2 * DAY -> resources.getString(R.string.yesterday)
            passed < 30 * DAY -> plural(R.plurals.days_ago, (passed / DAY).toInt())
            else -> date(at)
        }
    }

    companion object {
        /** 1250000 becomes 1,250,000. Written here because Android 8 leaves the commas out of "%,d". */
        fun grouped(value: Long): String {
            val digits = value.toString().removePrefix("-")
            val text = digits.reversed().chunked(3).joinToString(",").reversed()
            return if (value < 0) "-$text" else text
        }

        private val english = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        private val persianDays = listOf("ی", "د", "س", "چ", "پ", "ج", "ش")
        private val englishDays = listOf("S", "M", "T", "W", "T", "F", "S")

        /** 01:24:36, always in Latin digits. */
        fun clock(ms: Long): String = (ms.coerceAtLeast(0) / 1000).let { String.format(Locale.ROOT, "%02d:%02d:%02d", it / 3600, it / 60 % 60, it % 60) }
    }
}

fun String.persianDigits(): String = map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")

val LocalFormat = staticCompositionLocalOf<Format> { error("AppLocale is missing") }

val fmt: Format @Composable get() = LocalFormat.current

@Composable
fun LocalText.here(): String = LocalFormat.current.text(this)
