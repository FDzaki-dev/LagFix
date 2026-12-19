package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

/** Geometri sekrup sasis (Batch 1.4.97, Phosphor fase 3a): fungsi murni, tanpa Compose. */
class RetroDecorTest {
    private val g = RetroDecorGeometry
    private val card = 328f to 120f // lebar kartu tipikal (layar 360 dp - 2 x 16) x tinggi sedang

    @Test
    fun screwCenters_areEmptyOnNarrowOrShortCards() {
        assertTrue(g.screwCenters(150f, 120f, 1f).isEmpty())
        assertTrue(g.screwCenters(328f, 40f, 1f).isEmpty())
    }

    @Test
    fun screwCenters_haveAtMostEight_andTopRowIsFull() {
        val c = g.screwCenters(card.first, card.second, 1f)
        assertTrue("maks 8 sekrup", c.size <= 2 * g.SCREW_COLUMNS)
        val top = c.filter { it.y < card.second / 2f }
        assertEquals(g.SCREW_COLUMNS, top.size)
        assertTrue("baris bawah kehilangan kolom yg menabrak celah ventilasi", c.size - top.size < g.SCREW_COLUMNS)
    }

    @Test
    fun screws_stayInsideTheCardPadding() {
        // padding terkecil yang dipakai kartu: 12 dp (FoldCardPadding atas 4 dp + jarak tile 8 dp); isi mulai >= 12 dp.
        val reach = g.SCREW_Y_DP + g.SCREW_RADIUS_DP + g.SCREW_SOCKET_DP
        assertTrue("kepala + cincin melewati 12 dp dari tepi", reach <= 12f)
        g.screwCenters(card.first, card.second, 1f).forEach {
            assertTrue(it.y - g.SCREW_RADIUS_DP > 0f && it.y + g.SCREW_RADIUS_DP < card.second)
            assertTrue(it.x > reach && it.x < card.first - reach)
        }
    }

    @Test
    fun screws_doNotOverlapIndicatorLamps() {
        val lamps = PhosphorGeometry.indicatorCenters(card.first, 1f)
        val minGap = PhosphorGeometry.INDICATOR_RADIUS_DP + g.SCREW_RADIUS_DP + g.SCREW_SOCKET_DP
        g.screwCenters(card.first, card.second, 1f).forEach { s ->
            lamps.forEach { l -> assertTrue("sekrup menumpuk lampu", hypot(s.x - l.x, s.y - l.y) >= minGap) }
        }
    }

    @Test
    fun screws_doNotOverlapVentSlots() {
        val vents = PhosphorGeometry.ventLines(card.first, card.second, 1f)
        val from = vents.first().x
        val to = vents.last().x
        val reach = g.SCREW_RADIUS_DP + g.SCREW_SOCKET_DP
        g.screwCenters(card.first, card.second, 1f).filter { it.y > card.second / 2f }.forEach {
            assertTrue("sekrup menumpuk celah ventilasi", it.x + reach < from || it.x - reach > to)
        }
    }

    @Test
    fun screwSlots_arePairsThroughTheCenterAndInsideTheHead() {
        val c = g.screwCenters(card.first, card.second, 1f)
        val slots = g.screwSlots(c, 1f)
        assertEquals(c.size * 2, slots.size)
        c.forEachIndexed { i, center ->
            val a = slots[2 * i]
            val b = slots[2 * i + 1]
            assertEquals(center.x, (a.x + b.x) / 2f, 1e-3f)
            assertEquals(center.y, (a.y + b.y) / 2f, 1e-3f)
            assertTrue(hypot(a.x - center.x, a.y - center.y) <= g.SCREW_RADIUS_DP)
        }
        // sudut alur berbeda antar sekrup (tidak semua sejajar)
        val angles = c.indices.map { i ->
            (slots[2 * i + 1].y - slots[2 * i].y) to (slots[2 * i + 1].x - slots[2 * i].x)
        }
        assertTrue(angles.toSet().size > 1)
    }

    @Test
    fun screwGeometry_isDeterministicAndScalesWithDensity() {
        val one = g.screwCenters(card.first, card.second, 1f)
        assertEquals(one, g.screwCenters(card.first, card.second, 1f))
        val two = g.screwCenters(card.first * 2f, card.second * 2f, 2f)
        assertEquals(one.size, two.size)
        one.indices.forEach {
            assertEquals(one[it].x * 2f, two[it].x, 1e-3f)
            assertEquals(one[it].y * 2f, two[it].y, 1e-3f)
        }
    }
}
