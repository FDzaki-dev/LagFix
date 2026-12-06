package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 1.4.14: logika murni kartu utama (langkah persiapan Shizuku, hasil run terakhir). Tanpa Android/Compose. */
class HomeHeroTest {
    @Test
    fun setupStepsDone_growsWithShizukuProgress_andCoversEveryState() {
        assertEquals(0, setupStepsDone(ShizukuState.NOT_INSTALLED))
        assertEquals(1, setupStepsDone(ShizukuState.NOT_RUNNING))
        assertEquals(2, setupStepsDone(ShizukuState.NEED_PERMISSION))
        assertEquals(SETUP_STEP_COUNT, setupStepsDone(ShizukuState.READY))
    }

    @Test
    fun setupStepsDone_staysWithinStepCount_forAllStates() {
        ShizukuState.entries.forEach { state ->
            assertTrue(setupStepsDone(state) in 0..SETUP_STEP_COUNT)
        }
        // urutan enum = urutan kemajuan persiapan (tak ada keadaan yang mundur)
        val steps = ShizukuState.entries.map { setupStepsDone(it) }
        assertEquals(steps.sorted(), steps)
    }

    @Test
    fun runVerdict_skippedBeatsOk_andFailureIsTheRemainder() {
        assertEquals(RunVerdict.SKIPPED, runVerdict(skipped = true, ok = false))
        assertEquals(RunVerdict.SKIPPED, runVerdict(skipped = true, ok = true)) // dilewati tak pernah dihitung berhasil
        assertEquals(RunVerdict.SUCCESS, runVerdict(skipped = false, ok = true))
        assertEquals(RunVerdict.FAILED, runVerdict(skipped = false, ok = false))
    }
}
