package com.balloonvpn.feature.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressTest {
    @Test
    fun `addresses`() = listOf("1.1.1.1", "255.255.255.255", "0.0.0.0", "2606:4700:4700::1111", "::1", "fe80::", "1:2:3:4:5:6:7:8").forEach { assertTrue(it, it.isIpAddress()) }

    @Test
    fun `not addresses`() = listOf("", "1.1.1", "1.1.1.256", "1.1.1.1.1", "dns.google", "1.1.1.x", ":", "1::2::3", ":::", "1:2:3:4:5:6:7", "12345::", "https://1.1.1.1").forEach { assertFalse(it, it.isIpAddress()) }
}
