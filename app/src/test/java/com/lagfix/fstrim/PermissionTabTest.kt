package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 1.4.41: model dashboard pemantauan izin (murni, tanpa Android). */
class PermissionTabTest {
    private val allOn = PermissionSnapshot(
        notifications = true, batteryUnrestricted = true, exactAlarm = true, installSource = true
    )

    @Test
    fun rows_followFixedOrder_andCoverEveryKey() {
        val rows = permissionRows(ShizukuState.READY, allOn)
        assertEquals(PermissionKey.entries, rows.map { it.key })
        assertEquals(rows.size, rows.map { it.title }.toSet().size)
    }

    @Test
    fun shizukuRow_followsState() {
        PermissionKey.SHIZUKU.let { key ->
            ShizukuState.entries.forEach { state ->
                val row = permissionRows(state, allOn).first { it.key == key }
                assertEquals(state == ShizukuState.READY, row.granted)
            }
        }
        val action = { s: ShizukuState -> permissionRows(s, allOn).first().actionLabel }
        assertEquals("Unduh", action(ShizukuState.NOT_INSTALLED))
        assertEquals("Buka", action(ShizukuState.NOT_RUNNING))
        assertEquals("Beri izin", action(ShizukuState.NEED_PERMISSION))
    }

    @Test
    fun snapshotFlags_mapToTheirOwnRows() {
        val off = PermissionSnapshot(
            notifications = false, batteryUnrestricted = false, exactAlarm = false, installSource = false
        )
        val rows = permissionRows(ShizukuState.READY, off)
        assertEquals(1, grantedCount(rows)) // hanya Shizuku
        listOf(
            allOn.copy(notifications = false) to PermissionKey.NOTIFICATIONS,
            allOn.copy(batteryUnrestricted = false) to PermissionKey.BATTERY,
            allOn.copy(exactAlarm = false) to PermissionKey.EXACT_ALARM,
            allOn.copy(installSource = false) to PermissionKey.INSTALL_SOURCE
        ).forEach { (snap, missing) ->
            val r = permissionRows(ShizukuState.READY, snap)
            assertEquals(r.size - 1, grantedCount(r))
            assertFalse(r.first { it.key == missing }.granted)
        }
    }

    @Test
    fun level_criticalWhenShizukuMissing_partialWhenOthersMissing_okWhenAll() {
        assertEquals(PermissionLevel.ALL_OK, permissionLevel(permissionRows(ShizukuState.READY, allOn)))
        assertEquals(
            PermissionLevel.PARTIAL,
            permissionLevel(permissionRows(ShizukuState.READY, allOn.copy(exactAlarm = false)))
        )
        assertEquals(
            PermissionLevel.CRITICAL,
            permissionLevel(permissionRows(ShizukuState.NEED_PERMISSION, allOn))
        )
        assertEquals(
            PermissionLevel.CRITICAL,
            permissionLevel(permissionRows(ShizukuState.NOT_INSTALLED, allOn.copy(notifications = false)))
        )
    }

    @Test
    fun hints_neverMentionTechnicalTerms() {
        ShizukuState.entries.forEach { state ->
            permissionRows(state, allOn).forEach {
                assertTrue(!it.hint.contains("fstrim", ignoreCase = true))
                assertTrue(!it.hint.contains("interval", ignoreCase = true))
            }
        }
    }
}
