package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Batch 1.4.33: tab Pembaruan hanya menampilkan entri changelog TERBARU (seksi `## ` pertama). */
class LatestChangelogTest {
    private val sample = "# Changelog\n\n## Batch 1.4.30\n- Satu\n- Dua\n\n## Batch 1.4.29\n- Lama\n"

    @Test
    fun takesOnlyFirstSection() {
        val entry = latestChangelogEntry(sample)
        assertEquals("Batch 1.4.30", entry.title)
        assertEquals("- Satu\n- Dua", entry.body)
    }

    @Test
    fun singleSectionRunsToEnd() {
        val entry = latestChangelogEntry("## Batch 1.0.0\n- Awal\n")
        assertEquals("Batch 1.0.0", entry.title)
        assertEquals("- Awal", entry.body)
    }

    @Test
    fun textWithoutSectionPassesThrough() {
        val entry = latestChangelogEntry(CHANGELOG_LOADING)
        assertNull(entry.title)
        assertEquals(CHANGELOG_LOADING, entry.body)
    }

    @Test
    fun emptySectionGivesEmptyBody() {
        val entry = latestChangelogEntry("## Batch 1.0.1\n\n## Batch 1.0.0\n- Lama")
        assertEquals("Batch 1.0.1", entry.title)
        assertEquals("", entry.body)
    }
}
