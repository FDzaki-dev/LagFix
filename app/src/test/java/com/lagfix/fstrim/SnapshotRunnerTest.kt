package com.lagfix.fstrim

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 1.4.11: teks status pengambilan paket + pengumuman hasil sekali saja (bagian murni dari [SnapshotRunner]). */
class SnapshotRunnerTest {
    @Test
    fun progressText_hasStageClockAndEstimate() {
        val t = snapshotProgressText(SNAPSHOT_STAGE_DUMP, 0L)

        assertTrue(t.contains(SNAPSHOT_STAGE_DUMP))
        assertTrue(Regex("""Mulai \d{2}:\d{2}:\d{2};""").containsMatchIn(t))
        assertTrue(t.contains("1-2 menit"))
    }

    @Test
    fun stages_areNumberedInOrder() {
        val stages = listOf(SNAPSHOT_STAGE_START, SNAPSHOT_STAGE_DUMP, SNAPSHOT_STAGE_SUMMARY, SNAPSHOT_STAGE_WRITE)

        assertTrue(stages.mapIndexed { i, s -> s.startsWith("$i/3 ") }.all { it })
    }

    @Test
    fun claimAnnouncement_isTrueOncePerOutcomeAndNeverForOlderOnes() {
        val base = System.currentTimeMillis() + 10_000_000L // keadaan objek berlaku se-proses: pakai waktu "masa depan"
        val first = SnapshotOutcome(summary = null, error = "x", finishedAtMs = base)
        val second = SnapshotOutcome(summary = null, error = "y", finishedAtMs = base + 1L)

        assertTrue(SnapshotRunner.claimAnnouncement(first))
        assertFalse(SnapshotRunner.claimAnnouncement(first))
        assertTrue(SnapshotRunner.claimAnnouncement(second))
        assertFalse(SnapshotRunner.claimAnnouncement(first))
    }
}
