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
    val fa = LocalPersian.current
    val deckTitle = tr("My Words", "واژگان من")
    val allTitle = tr("My Words · all", "واژگان من · همه")
    val pluralLabel = tr("Plural: ", "جمع: ")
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
            Heading(tr("My Words", "واژگان من"), 34)
            Text(tr("${all.size} cards saved on this device", "${all.size} کارت روی این دستگاه ذخیره شده"), color = C.Muted)
            Spacer(Modifier.height(16.dp))
            if (!editing) {
                InkButton(tr("Add words", "افزودن واژه‌ها"), Modifier.fillMaxWidth()) { editing = true; status = null }
            } else {
                Text(tr("Enter one word per line. You can mix verbs and nouns.", "هر واژه را در یک خط وارد کنید. می‌توانید فعل‌ها و اسم‌ها را با هم وارد کنید."), color = C.Ink)
                Spacer(Modifier.height(12.dp))
                Label(tr("Verb | Meaning | Pr\u00e4teritum | Perfekt", "فعل | معنی | Pr\u00e4teritum | Perfekt"), C.Accent)
                SelectionContainer { Text(tr("gehen | to go | ging | ist gegangen\nmachen | to do | machte | hat gemacht", "gehen | رفتن | ging | ist gegangen\nmachen | انجام دادن | machte | hat gemacht"), color = C.Ink) }
                Spacer(Modifier.height(12.dp))
                Label(tr("Article + noun | Meaning | Plural (optional)", "حرف تعریف + اسم | معنی | جمع (اختیاری)"), C.Accent)
                SelectionContainer { Text(tr("das Buch | book | die B\u00fccher\ndie Milch | milk", "das Buch | کتاب | die B\u00fccher\ndie Milch | شیر"), color = C.Ink) }
                OutlinedTextField(
                    textStyle = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr),
                    value = draft, onValueChange = { draft = it; status = null },
                    label = { Text(tr("Type or paste words", "واژه‌ها را تایپ یا پیست کنید")) }, minLines = 3, maxLines = 7,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
                InkButton(tr("Save words", "ذخیرهٔ واژه‌ها"), Modifier.fillMaxWidth(), enabled = draft.isNotBlank()) {
                    runCatching {
                        val words = parseWords(draft, all, fa)
                        repo.addWords(words)
                        words.size
                    }.onSuccess {
                        draft = ""
                        editing = false
                        status = if (fa) "$it کارت اضافه شد" else "Added $it " + if (it == 1) "card" else "cards"
                    }.onFailure {
                        status = if (it is IllegalArgumentException) it.message
                        else if (fa) "ذخیرهٔ واژه‌ها ممکن نشد. متن شما هنوز اینجا است."
                        else "Could not save words. Your text is still here."
                    }
                }
                if (all.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    InkButton(tr("Close", "بستن"), Modifier.fillMaxWidth(), color = C.Card, textColor = C.Accent) {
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
                    Count(tr("New", "جدید"), fresh.size, C.Der, Modifier.weight(1f))
                    Count(tr("Due", "سررسید"), due.size, C.Red, Modifier.weight(1f))
                    Count(tr("Mature", "تثبیت‌شده"), states.values.count { it.intervalDays >= 21 }, C.Green, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(20.dp))
            val today = minOf(p.leftToday(Deck.Personal), queue.size)
            InkButton(
                when {
                    queue.isEmpty() -> tr("All caught up", "چیزی برای مرور نیست")
                    today == 0 -> tr("Daily limit reached", "به محدودیت روزانه رسیدید")
                    else -> tr("Study $today cards", "مطالعهٔ $today کارت")
                },
                Modifier.fillMaxWidth(), color = C.Accent, enabled = today > 0,
            ) { onStudy(due.shuffled() + fresh, deckTitle, false) }
            LimitNote(p, Deck.Personal)
            Spacer(Modifier.height(12.dp))
            InkButton(tr("Review all ${all.size} cards", "مرور همهٔ ${all.size} کارت"), Modifier.fillMaxWidth(), color = C.Card, textColor = C.Accent) {
                onStudy(all.shuffled(), allTitle, true)
            }
            Spacer(Modifier.height(28.dp))
            Label(tr("Saved words", "واژه‌های ذخیره‌شده"))
        }
        items(all.asReversed(), key = { it.id }) { card ->
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Heading(card.de, 21)
                Text(card.en, color = C.Ink)
                if (card.note.isNotEmpty()) {
                    val note = if (card.note.startsWith("Plural: ")) pluralLabel + card.note.removePrefix("Plural: ") else card.note
                    Text(note, color = C.Muted, fontSize = 14.sp)
                }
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
