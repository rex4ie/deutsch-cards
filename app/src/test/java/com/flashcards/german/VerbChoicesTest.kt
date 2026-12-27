package com.flashcards.german

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class VerbChoicesTest {
    @Test fun everyQuestionHasOneCorrectChoice() {
        val data = File("src/main/assets/verbs.json").readText()
        val verbs = Json { ignoreUnknownKeys = true }.decodeFromString<List<Verb>>(data)
        for (verb in verbs) for (form in VerbForm.entries) for (person in PERSONS.indices) {
            val q = VerbQ(verb, form, person)
            val choices = verbChoices(q)
            assertTrue(q.toString(), choices.size in 2..4)
            assertEquals(choices.distinct(), choices)
            assertEquals(listOf(q.answer), choices.filter { checkVerb(q, it) == VerbVerdict.Right })
        }
    }
}
