package com.balloonvpn.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class JalaliTest {
    @Test
    fun `known days`() {
        assertEquals(Jalali(1357, 11, 22), Jalali.of(1979, 2, 11))
        assertEquals(Jalali(1399, 12, 30), Jalali.of(2021, 3, 20)) // the last day of a leap year
        assertEquals(Jalali(1400, 1, 1), Jalali.of(2021, 3, 21))
        assertEquals(Jalali(1402, 12, 29), Jalali.of(2024, 3, 19))
        assertEquals(Jalali(1403, 1, 1), Jalali.of(2024, 3, 20))
        assertEquals(Jalali(1403, 12, 30), Jalali.of(2025, 3, 20))
        assertEquals(Jalali(1404, 1, 1), Jalali.of(2025, 3, 21))
        assertEquals(Jalali(1405, 9, 30), Jalali.of(2026, 12, 21)) // Yalda
    }

    /** No day is skipped or repeated over sixty years. */
    @Test
    fun `days follow each other`() {
        var before = Jalali.of(1990, 1, 1)
        for (year in 1990..2049) for (month in 1..12) {
            val length = when (month) { 2 -> if (year % 4 == 0) 29 else 28; 4, 6, 9, 11 -> 30; else -> 31 }
            for (day in 1..length) {
                val now = Jalali.of(year, month, day)
                if (now == before) continue
                val next = now.year == before.year && now.month == before.month && now.day == before.day + 1
                val newMonth = now.day == 1 && before.day >= 29 && (now.month == before.month + 1 || now.month == 1 && before.month == 12 && now.year == before.year + 1)
                assertEquals("$year-$month-$day: $before then $now", true, next || newMonth)
                before = now
            }
        }
    }

    @Test
    fun `only digits change`() = assertEquals("a۱۲,۰b", "a12,0b".persianDigits())

    @Test
    fun `thousands are grouped`() = assertEquals(listOf("0", "999", "1,000", "185,000", "1,250,000", "-475,000"), listOf(0L, 999, 1_000, 185_000, 1_250_000, -475_000).map(Format::grouped))

    @Test
    fun `the clock keeps counting after a day`() {
        assertEquals("01:24:36", Format.clock(5_076_000))
        assertEquals("30:00:01", Format.clock(108_001_000))
        assertEquals("00:00:00", Format.clock(-5))
    }
}
