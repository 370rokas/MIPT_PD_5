package com.example.mipt_pd_5

import org.junit.Assert.assertEquals
import org.junit.Test

class MeteoLogicTest {
    private val places = listOf(
        Place("kaunas", "Kaunas", "Kauno miesto savivaldybė", 54.898, 23.904),
        Place("vilnius", "Vilnius", "Vilniaus miesto savivaldybė", 54.687, 25.280),
        Place("kauneliskis", "Kauneliškis", "Vilniaus rajono savivaldybė", 54.95, 25.30),
        Place("klaipeda", "Klaipėda", "Klaipėdos miesto savivaldybė", 55.703, 21.144),
    )

    @Test fun filterByDivision() =
        assertEquals(listOf("vilnius"), filterPlaces(places, "Vilniaus miesto savivaldybė", "").map { it.code })

    @Test fun filterByNameIgnoresCase() =
        assertEquals(listOf("kaunas", "kauneliskis"), filterPlaces(places, null, " kAUn ").map { it.code })

    @Test fun filterCombined() =
        assertEquals(listOf("kauneliskis"), filterPlaces(places, "Vilniaus rajono savivaldybė", "kaun").map { it.code })

    @Test fun noFilterReturnsAll() = assertEquals(4, filterPlaces(places, null, "").size)

    @Test fun nearest() {
        assertEquals("kaunas", nearestPlace(places, 54.90, 23.95)?.code)
        assertEquals("klaipeda", nearestPlace(places, 55.6, 21.3)?.code)
        assertEquals(null, nearestPlace(emptyList(), 55.0, 24.0))
    }

    @Test fun tempColorEnds() {
        assertEquals(0xFF285AE6.toInt(), tempColor(-30.0)) // pure cold blue, clamped
        assertEquals(0xFFE65A28.toInt(), tempColor(40.0))  // pure warm red, clamped
    }

    @Test fun unknownConditionFallsBack() {
        assertEquals("🌧️", conditionEmoji("rain"))
        assertEquals("🌡️", conditionEmoji("something-new"))
        assertEquals("🌡️", conditionEmoji(null))
    }

    @Test fun windArrowPointsDownwind() {
        assertEquals("↓", windArrow(0))   // north wind blows south
        assertEquals("←", windArrow(90))  // east wind blows west
        assertEquals("↑", windArrow(180))
        assertEquals("↓", windArrow(355))
    }

    @Test fun degreesNeverNegativeZero() {
        assertEquals("0°", deg(-0.3))
        assertEquals("-1°", deg(-0.6))
        assertEquals("3°", deg(2.9))
    }

    @Test fun nightIconsForClearSky() {
        assertEquals("🌙", conditionEmoji("clear", night = true))
        assertEquals("☀️", conditionEmoji("clear"))
    }

    @Test fun nightInVilnius() {
        fun night(iso: String) = isNight(java.time.Instant.parse(iso).toEpochMilli(), 54.69, 25.28)
        assertEquals(false, night("2026-12-21T10:00:00Z")) // 12:00 local, winter noon
        assertEquals(true, night("2026-12-21T05:30:00Z"))  // 07:30 local, before the ~08:40 sunrise
        assertEquals(true, night("2026-12-21T15:30:00Z"))  // 17:30 local, after the ~16:00 sunset
        assertEquals(false, night("2026-06-21T18:00:00Z")) // 21:00 local, midsummer still light
        assertEquals(true, night("2026-06-21T22:00:00Z"))  // 01:00 local
    }
}
