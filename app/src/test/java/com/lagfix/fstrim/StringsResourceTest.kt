package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Batch 1.4.16: penjaga `strings.xml` (teks widget/tile/toast/notifikasi berbahasa awam). Murni JVM: berkas dibaca dari
 * pohon source (direktori kerja tes Gradle = modul `app`); bila tak ditemukan, tes DILEWATI (bukan gagal, bukan lulus).
 */
class StringsResourceTest {
    private val candidates = listOf("src/main/res/values/strings.xml", "app/src/main/res/values/strings.xml")

    private fun loadStrings(): Map<String, String> {
        val file = candidates.map(::File).firstOrNull { it.isFile }
        assumeTrue("strings.xml tak ditemukan dari direktori kerja tes", file != null)
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(requireNotNull(file))
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate { i ->
            val node = nodes.item(i)
            node.attributes.getNamedItem("name").nodeValue to node.textContent
        }
    }

    private val argPattern = Regex("""%(\d+)\${'$'}s""")

    /** Argumen format yang dipakai kode (`getString(id, ...)`); nama yang tak terdaftar = tanpa argumen. */
    private val expectedArgs = mapOf(
        "widget_status_ok" to setOf(1),
        "widget_status_fail" to setOf(1),
        "widget_status_not_ready" to setOf(1),
        "widget_status_ok_trigger" to setOf(1, 2),
        "widget_status_fail_trigger" to setOf(1, 2),
        "widget_interval_line" to setOf(1),
        "toast_run_fail" to setOf(1),
    )

    @Test
    fun formatArguments_matchWhatTheCodePasses() {
        val strings = loadStrings()
        strings.forEach { (name, text) ->
            val found = argPattern.findAll(text).map { it.groupValues[1].toInt() }.toSet()
            assertEquals(name, expectedArgs[name].orEmpty(), found)
            // `%` yang bukan argumen berindeks akan melempar saat `getString` memformat teks
            assertEquals(name, found.size, text.count { it == '%' })
        }
        expectedArgs.keys.forEach { assertTrue("string hilang: $it", it in strings) }
    }

    @Test
    fun noUnescapedApostrophes_theyBreakResourceCompilation() {
        loadStrings().forEach { (name, text) ->
            assertFalse("$name memuat apostrof tanpa escape", Regex("""(?<!\\)'""").containsMatchIn(text))
        }
    }

    @Test
    fun widgetStatusPrefixes_neverLongerThanThePreBatch1416Wording() {
        // Widget ramping satu baris pernah terpotong (Batch 1.0.2: "Bersih ✓ · 1/12 4:…"): awalan status TAK boleh
        // lebih panjang dari teks lama ("Bersih ✓ · " 11, "Gagal ⚠ · " 10, "Shizuku belum siap · " 21 karakter).
        val strings = loadStrings()
        val limits = mapOf(
            "widget_status_ok" to 11, "widget_status_ok_trigger" to 11,
            "widget_status_fail" to 10, "widget_status_fail_trigger" to 10,
            "widget_status_not_ready" to 21,
        )
        limits.forEach { (name, max) ->
            val prefix = strings.getValue(name).substringBefore("%1${'$'}s")
            assertTrue("$name: awalan ${prefix.length} > $max", prefix.length <= max)
        }
    }

    @Test
    fun widgetButtons_stayWithinTheOldLabelWidth() {
        val strings = loadStrings()
        assertTrue(strings.getValue("widget_button_run_slim").length <= "Jalankan".length)
        assertTrue(strings.getValue("widget_button_run").length <= "Jalankan Sekarang".length)
    }
}
