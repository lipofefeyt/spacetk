package com.example.spacetk

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalNetworkTest {
    @Test
    fun lanAddressesAndHostNamesNeedThePermissionFromAndroid17() {
        listOf("192.168.1.50", "10.0.2.2", " 172.24.0.1 ", "laptop.local", "127.example.com")
            .forEach { assertTrue(it, needsLocalNetworkPermission(37, it)) }
    }

    @Test
    fun loopbackNeedsNoPermission() {
        listOf("127.0.0.1", " 127.0.0.1 ", "127.1.2.3", "localhost", "LocalHost", "[::1]")
            .forEach { assertFalse(it, needsLocalNetworkPermission(37, it)) }
    }

    @Test
    fun olderAndroidNeedsNoPermission() {
        assertFalse(needsLocalNetworkPermission(36, "192.168.1.50"))
    }

    @Test
    fun blankHostIsLeftToAddressValidation() {
        assertFalse(needsLocalNetworkPermission(37, "  "))
    }
}
