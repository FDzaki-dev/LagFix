package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeepAliveAlarmTest {

    @Test
    fun keepAliveMode_exactOnlyWhenPermissionGranted() {
        assertEquals(KeepAliveMode.EXACT_IDLE, keepAliveMode(true))
        assertEquals(KeepAliveMode.INEXACT_IDLE, keepAliveMode(false))
    }

    @Test
    fun keepAliveTriggerAt_addsDelayToNow() {
        assertEquals(1_000L + 5_000L, keepAliveTriggerAt(1_000L, 5_000L))
    }

    @Test
    fun keepAliveTriggerAt_clampsDelayToOneSecond() {
        assertEquals(10_000L + 1_000L, keepAliveTriggerAt(10_000L, 0L))
        assertEquals(10_000L + 1_000L, keepAliveTriggerAt(10_000L, -500L))
    }

    @Test
    fun heartbeat_isAboveDozeIdleAlarmLimit_andSwipeDelayIsShort() {
        val dozeIdleAlarmLimitMs = 9L * 60L * 1_000L
        assertTrue(KEEPALIVE_HEARTBEAT_MS >= dozeIdleAlarmLimitMs)
        assertTrue(KEEPALIVE_SWIPE_MS in 1_000L..10_000L)
    }
}
