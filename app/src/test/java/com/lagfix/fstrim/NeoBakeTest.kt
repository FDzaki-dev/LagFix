package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil

/** Batch 1.1.0: logika murni mesin bake NEO (`NeoBake.kt`): jangkauan bayangan, margin, pemilih bingkai. */
class NeoBakeTest {

    @Test
    fun shadowReach_cardAmbientAndContact() {
        assertEquals(21f, neoShadowReachDp(NeoLevel.CARD.ambient), 0.001f) // (16 - 5) + max(8, 10)
        assertEquals(7.5f, neoShadowReachDp(NeoLevel.CARD.contact), 0.001f) // (5 - 1) + max(2.5, 3.5)
    }

    @Test
    fun bakeMargin_coversWidestLayerOfEveryLevel() {
        listOf(1f, 2.6f, 3f).forEach { density ->
            NeoLevel.entries.forEach { level ->
                val widest = maxOf(neoShadowReachDp(level.ambient), neoShadowReachDp(level.contact))
                assertTrue("$level @$density", neoBakeMarginPx(level, density) >= ceil(widest * density).toInt() + 2)
            }
        }
        assertEquals(57, neoBakeMarginPx(NeoLevel.CARD, 2.6f)) // ceil(21 * 2.6 = 54,6) + 2
    }

    @Test
    fun frame_notBakeable_isAlwaysDirect() {
        assertEquals(NeoFrame.DIRECT, neoFrameFor(false, 0f, restReady = true, wellReady = true))
        assertEquals(NeoFrame.DIRECT, neoFrameFor(false, 1f, restReady = true, wellReady = true))
    }

    @Test
    fun frame_staticStates_useOwnBitmapOnlyWhenReady() {
        assertEquals(NeoFrame.REST, neoFrameFor(true, 0f, restReady = true, wellReady = false))
        assertEquals(NeoFrame.REST, neoFrameFor(true, 0.005f, restReady = true, wellReady = false))
        assertEquals(NeoFrame.DIRECT, neoFrameFor(true, 0f, restReady = false, wellReady = true))
        assertEquals(NeoFrame.WELL, neoFrameFor(true, 1f, restReady = false, wellReady = true))
        assertEquals(NeoFrame.DIRECT, neoFrameFor(true, 1f, restReady = true, wellReady = false))
    }

    @Test
    fun frame_transition_blendsOnlyWhenBothReady() {
        assertEquals(NeoFrame.BLEND, neoFrameFor(true, 0.5f, restReady = true, wellReady = true))
        assertEquals(NeoFrame.DIRECT, neoFrameFor(true, 0.5f, restReady = true, wellReady = false))
        assertEquals(NeoFrame.DIRECT, neoFrameFor(true, 0.5f, restReady = false, wellReady = true))
    }

    @Test
    fun ledger_findReturnsSameInstanceAndTracksBytes() {
        val ledger = NeoBakeLedger<String>(100L)
        ledger.add("a", 40L, "A")
        assertEquals("A", ledger.find("a"))
        assertEquals(null, ledger.find("zzz"))
        assertEquals(40L, ledger.usedBytes)
        assertEquals(1, ledger.size)
    }

    @Test
    fun ledger_evictsOldestUntilWithinBudget() {
        val ledger = NeoBakeLedger<String>(100L)
        ledger.add("a", 40L, "A")
        ledger.add("b", 40L, "B")
        ledger.add("c", 40L, "C")
        assertEquals(null, ledger.find("a"))
        assertEquals("B", ledger.find("b"))
        assertEquals("C", ledger.find("c"))
        assertEquals(80L, ledger.usedBytes)
    }

    @Test
    fun ledger_recentlyFoundEntrySurvivesEviction() {
        val ledger = NeoBakeLedger<String>(100L)
        ledger.add("a", 40L, "A")
        ledger.add("b", 40L, "B")
        ledger.find("a")
        ledger.add("c", 40L, "C")
        assertEquals("A", ledger.find("a"))
        assertEquals(null, ledger.find("b"))
    }

    @Test
    fun ledger_reAddingSameKeyDoesNotDoubleCountBytes() {
        val ledger = NeoBakeLedger<String>(100L)
        ledger.add("a", 40L, "A1")
        ledger.add("a", 30L, "A2")
        assertEquals("A2", ledger.find("a"))
        assertEquals(30L, ledger.usedBytes)
        assertEquals(1, ledger.size)
    }

    @Test
    fun ledger_oversizedEntryEvictsEverythingAndIsStillRegistered() {
        val ledger = NeoBakeLedger<String>(100L)
        ledger.add("a", 40L, "A")
        ledger.add("big", 150L, "BIG")
        assertEquals(null, ledger.find("a"))
        assertEquals("BIG", ledger.find("big"))
        assertEquals(150L, ledger.usedBytes)
    }
}
