package com.flashcards.german.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flashcards.german.*

@Composable
fun MyWordsScreen(repo: Repo, p: Progress, onStudy: (List<Card>, String, Boolean) -> Unit) {
    val states = p.personalCards
    var draft by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf(repo.personalWords.isEmpty()) }
    var status by remember { mutableStateOf<String?>(null) }
    val all = repo.personalWords
    val now = System.currentTimeMillis()
    val fresh = all.filter { it.id !in states }
    val due = all.filter { states[it.id]?.let { s -> s.due <= now } == true }
    val queue = due + fresh

    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(20.dp)) {
        item {
            Heading("My Words", 34)
            Text("${all.size} cards saved on this device", color = C.Muted)
            Spacer(Modifier.height(16.dp))
            if (!editing) {
                InkButton("Add words", Modifier.fillMaxWidth()) { editing = true; status = null }
            } else {
                Text("Enter one word per line. You can mix verbs and nouns.", color = C.Ink)
                Spacer(Modifier.height(12.dp))
                Label("Verb | Meaning | Pr\u00e4teritum | Perfekt", C.Accent)
                SelectionContainer { Text("gehen | to go | ging | ist gegangen\nmachen | to do | machte | hat gemacht", color = C.Ink) }
                Spacer(Modifier.height(12.dp))
                Label("Article + noun | Meaning | Plural (optional)", C.Accent)
                SelectionContainer { Text("das Buch | book | die B\u00fccher\ndie Milch | milk", color = C.Ink) }
                OutlinedTextField(
                    value = draft, onValueChange = { draft = it; status = null },
                    label = { Text("Type or paste words") }, minLines = 3, maxLines = 7,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
                InkButton("Save words", Modifier.fillMaxWidth(), enabled = draft.isNotBlank()) {
                    runCatching {
                        val words = parseWords(draft, all)
                        repo.addWords(words)
                        words.size
                    }.onSuccess {
                        draft = ""
                        editing = false
                        status = "Added $it " + if (it == 1) "card" else "cards"
                    }.onFailure {
                        status = if (it is IllegalArgumentException) it.message else "Could not save words. Your text is still here."
                    }
                }
                if (all.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    InkButton("Close", Modifier.fillMaxWidth(), color = C.Card, textColor = C.Accent) {
                        editing = false
                        status = null
                    }
                }
            }
            status?.let { Text(it, color = if (editing) C.Red else C.Green, modifier = Modifier.padding(top = 8.dp)) }
            if (all.isEmpty()) return@item
            Spacer(Modifier.height(16.dp))
            PaperCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(20.dp)) {
                    Count("New", fresh.size, C.Der, Modifier.weight(1f))
                    Count("Due", due.size, C.Red, Modifier.weight(1f))
                    Count("Mature", states.values.count { it.intervalDays >= 21 }, C.Green, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(20.dp))
            val today = minOf(p.leftToday(Deck.Personal), queue.size)
            InkButton(
                when { queue.isEmpty() -> "All caught up"; today == 0 -> "Daily limit reached"; else -> "Study $today cards" },
                Modifier.fillMaxWidth(), color = C.Accent, enabled = today > 0,
            ) { onStudy(due.shuffled() + fresh, "My Words", false) }
            LimitNote(p, Deck.Personal)
            Spacer(Modifier.height(12.dp))
            InkButton("Review all ${all.size} cards", Modifier.fillMaxWidth(), color = C.Card, textColor = C.Accent) {
                onStudy(all.shuffled(), "My Words · all", true)
            }
            Spacer(Modifier.height(28.dp))
            Label("Saved words")
        }
        items(all.asReversed(), key = { it.id }) { card ->
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Heading(card.de, 21)
                Text(card.en, color = C.Ink)
                if (card.note.isNotEmpty()) Text(card.note, color = C.Muted, fontSize = 14.sp)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
        }
    }
}

@Composable
private fun Count(label: String, n: Int, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier) {
        Text("$n", color = color, fontSize = 26.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Label(label)
    }
}
