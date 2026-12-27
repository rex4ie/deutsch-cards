package com.flashcards.german

private val spaces = Regex("""\s+""")
private val article = Regex("""^(der|die|das)(?: |$)""", RegexOption.IGNORE_CASE)

fun parseWords(input: String, existing: List<Card>): List<Card> {
    fun key(card: Card) = listOf(card.de, card.en, card.note).map { it.lowercase() }
    val seen = existing.mapTo(mutableSetOf(), ::key)
    val result = mutableListOf<Card>()
    input.lineSequence().forEachIndexed { index, line ->
        if (line.isBlank()) return@forEachIndexed
        val fields = line.split('|').map { it.trim().replace(spaces, " ") }
        val at = "Line ${index + 1}"
        val front = fields.first()
        val noun = article.containsMatchIn(front)
        val id = "personal:${java.util.UUID.randomUUID()}"
        val card = if (noun) {
            require(fields.size in 2..3 && fields[1].isNotBlank() && ' ' in front) {
                "$at needs an article and noun | meaning | optional plural."
            }
            val word = front.substringAfter(' ').replaceFirstChar { it.uppercase() }
            val de = front.substringBefore(' ').lowercase() + " " + word
            val plural = fields.getOrNull(2).orEmpty()
            Card(fields[1], de, "Noun", id, note = if (plural.isEmpty()) "" else "Plural: $plural")
        } else {
            require(fields.size == 4 && fields.none { it.isBlank() }) {
                "$at needs four verb fields. For a noun, start with der, die or das."
            }
            Card(fields[1], front, "Verb", id, note = "Pr\u00e4teritum: ${fields[2]}\nPerfekt: ${fields[3]}")
        }
        if (seen.add(key(card))) result.add(card)
    }
    require(result.isNotEmpty()) { "No new words. Enter a word that isn't already saved." }
    return result
}
