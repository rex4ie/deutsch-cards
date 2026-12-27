package com.flashcards.german

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyLimitTest {
    @Test fun separateAllowancesSurviveReload() {
        var p = Progress()
        repeat(30) { p = p.countStudied(null, "card$it", 10L) }
        assertEquals(0, p.leftToday(null, 10L))
        assertEquals(30, p.leftToday(Deck.Personal, 10L))
        repeat(3) { p = p.countStudied(Deck.Personal, "card0", 10L) }
        val restored = Json.decodeFromString<Progress>(Json.encodeToString(p))
        assertEquals(29, restored.leftToday(Deck.Personal, 10L))
        assertEquals(0, restored.leftToday(null, 10L))
        assertEquals(Int.MAX_VALUE, restored.copy(dailyLimitOn = false).leftToday(null, 10L))
        val tomorrow = restored.countStudied(Deck.Personal, "card0", 11L)
        assertEquals(30, tomorrow.leftToday(null, 11L))
        assertEquals(29, tomorrow.leftToday(Deck.Personal, 11L))
    }
}
