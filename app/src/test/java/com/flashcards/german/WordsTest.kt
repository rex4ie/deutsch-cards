package com.flashcards.german

import org.junit.Assert.*
import org.junit.Test

class WordsTest {
    @Test fun mixedBatch() {
        val cards = parseWords(" gehen | to go | ging | ist gegangen\r\n\nDAS buch|book|die B\u00fccher\ndie Milch|milk", emptyList())
        assertEquals(3, cards.size)
        assertEquals("Pr\u00e4teritum: ging\nPerfekt: ist gegangen", cards.first().note)
        assertEquals("das Buch", cards[1].de)
        assertEquals("Plural: die B\u00fccher", cards[1].note)
        assertEquals("", cards.last().note)
        assertEquals(3, cards.map { it.id }.distinct().size)
    }

    @Test fun ignoresDuplicates() {
        val saved = parseWords("der Hund|dog", emptyList())
        assertEquals("die Katze", parseWords("der Hund | dog\ndie Katze|cat\ndie Katze|cat", saved).single().de)
    }

    @Test fun reportsOriginalLine() {
        for (bad in listOf("gehen|go||ist gegangen", "Buch|book", "das |book", "der Hund|")) {
            val error = assertThrows(IllegalArgumentException::class.java) {
                parseWords("die Katze|cat\n\n$bad", emptyList())
            }
            assertTrue(error.message!!.startsWith("Line 3"))
        }
    }
}
