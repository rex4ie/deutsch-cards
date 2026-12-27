package com.flashcards.german

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

class PersianTest {
    @Test fun bundledCourseHasPersianTranslations() {
        val json = Json { ignoreUnknownKeys = true }
        fun asset(name: String) = File("src/main/assets/$name.json").readText()
        val fa = json.decodeFromString<Map<String, String>>(asset("fa"))
        fun check(text: String) {
            if (text.isNotBlank()) assertTrue(text, fa[text].orEmpty().any { it in 'آ'..'ی' })
        }
        json.decodeFromString<List<Lesson>>(asset("lessons")).forEach { lesson ->
            check(lesson.unitTitle)
            lesson.cards.forEach { check(it.en); check(it.section) }
        }
        json.decodeFromString<Map<String, List<String>>>(asset("examples")).values.forEach { check(it[1]) }
        json.decodeFromString<List<Verb>>(asset("verbs")).forEach { check(it.en); check(it.ctx) }
    }
}
