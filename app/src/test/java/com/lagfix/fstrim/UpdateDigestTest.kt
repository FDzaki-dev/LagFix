package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

/** Batch 1.4.73: hash APK pembaruan dari rilis GitHub (`digest`) dicocokkan sebelum dipasang. */
class UpdateDigestTest {
    @get:Rule
    val tmp = TemporaryFolder()

    // SHA-256("abc")
    private val abcHex = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

    @Test
    fun parse_acceptsOnlyWellFormedSha256() {
        assertEquals(abcHex, UpdateChecker.Digest.parse("sha256:$abcHex"))
        assertEquals(abcHex, UpdateChecker.Digest.parse("  SHA256:${abcHex.uppercase()} "))
        assertNull(UpdateChecker.Digest.parse(""))
        assertNull(UpdateChecker.Digest.parse("sha1:$abcHex"))
        assertNull(UpdateChecker.Digest.parse("sha256:abc"))
        assertNull(UpdateChecker.Digest.parse("sha256:${abcHex.dropLast(1)}z"))
    }

    @Test
    fun sha256Hex_matchesKnownVector() {
        val f = tmp.newFile("a.apk").apply { writeText("abc") }
        assertEquals(abcHex, UpdateChecker.Digest.sha256Hex(f))
    }

    @Test
    fun verify_passesOnMatchAndWhenNoDigestPromised() {
        val f = tmp.newFile("b.apk").apply { writeText("abc") }
        UpdateChecker.Digest.verify(f, abcHex)
        UpdateChecker.Digest.verify(f, abcHex.uppercase())
        UpdateChecker.Digest.verify(f, null)
    }

    @Test
    fun verify_throwsOnMismatch() {
        val f = tmp.newFile("c.apk").apply { writeText("abd") }
        assertThrows(IOException::class.java) { UpdateChecker.Digest.verify(f, abcHex) }
    }
}
