package com.balloonvpn.core.ui

/** A date of the Iranian calendar. */
data class Jalali(val year: Int, val month: Int, val day: Int) {
    companion object {
        /** Works on whole days, so it does not depend on a time zone. The 33-year rule is exact from 1206 to 1498. */
        fun of(year: Int, month: Int, day: Int): Jalali {
            val before = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
            val leapYear = if (month > 2) year + 1 else year
            var days = 355_666 + 365 * year + (leapYear + 3) / 4 - (leapYear + 99) / 100 + (leapYear + 399) / 400 + day + before[month - 1]
            var jy = -1595 + 33 * (days / 12_053)
            days %= 12_053
            jy += 4 * (days / 1_461)
            days %= 1_461
            if (days > 365) {
                jy += (days - 1) / 365
                days = (days - 1) % 365
            }
            return if (days < 186) Jalali(jy, 1 + days / 31, 1 + days % 31) else Jalali(jy, 7 + (days - 186) / 30, 1 + (days - 186) % 30)
        }

        val months = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
    }
}
