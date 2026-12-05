package com.nuvio.tv.ui.screens.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRowOrderRefreshTest {

    private val hour = 60L * 60L * 1000L

    @Test
    fun `new order is applied once 12 hours have passed`() {
        assertTrue(isHomeRowOrderRefreshDue("a,b", "b,a", appliedAtMs = 0L, nowMs = 12 * hour))
    }

    @Test
    fun `new order waits until 12 hours have passed`() {
        assertFalse(isHomeRowOrderRefreshDue("a,b", "b,a", appliedAtMs = 0L, nowMs = 12 * hour - 1))
    }

    @Test
    fun `same order is never reloaded`() {
        assertFalse(isHomeRowOrderRefreshDue("a,b", "a,b", appliedAtMs = 0L, nowMs = 48 * hour))
    }

    @Test
    fun `nothing is due before the first build`() {
        assertFalse(isHomeRowOrderRefreshDue(null, "a,b", appliedAtMs = 0L, nowMs = 48 * hour))
    }
}
