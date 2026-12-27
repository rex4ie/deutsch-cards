package com.flashcards.german.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flashcards.german.*

@Composable
fun StudyScreen(
    cards: List<Card>, title: String, cram: Boolean, repo: Repo, stateOf: (Card) -> CardState?,
    onRate: (Card, Rating) -> Unit, onDone: (reviewed: Int) -> Unit,
) {
    val queue = remember { mutableStateListOf<Card>().apply { addAll(cards) } }
    var reviewed by remember { mutableIntStateOf(0) }
    var germanFront by remember { mutableStateOf(true) }
    var flipped by remember { mutableStateOf(false) }
    // bumps on every answered card, so the next card gets a fresh, unrotated face
    var turn by remember { mutableIntStateOf(0) }
    val counts = remember { mutableStateMapOf<Rating, Int>() }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.Rounded.Close, tr("End session", "پایان جلسه")) { onDone(reviewed) }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Heading(title, 20)
                Label(
                    if (cram) tr("Practice · schedule unchanged", "تمرین · برنامهٔ مرور تغییر نمی‌کند")
                    else tr("${queue.size} remaining", "${queue.size} کارت باقی‌مانده"),
                )
            }
            val other = tr("EN", "FA")
            Box(
                Modifier.clip(RoundedCornerShape(4.dp)).border(1.dp, C.Line, RoundedCornerShape(4.dp))
                    .clickable { germanFront = !germanFront; flipped = false }.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (germanFront) "DE" else other, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = C.Ink)
                    Icon(Icons.Rounded.SwapHoriz, tr("Swap direction", "تغییر جهت"), tint = C.Ink, modifier = Modifier.padding(horizontal = 4.dp).size(18.dp))
                    Text(if (germanFront) other else "DE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = C.Ink)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        ProgressBar(reviewed.toFloat() / (reviewed + queue.size).coerceAtLeast(1), Modifier.fillMaxWidth())

        val card = queue.firstOrNull()
        if (card == null) {
            SessionSummary(reviewed, counts, Modifier.weight(1f)) { onDone(reviewed) }
            return@Column
        }
        LaunchedEffect(card, flipped, germanFront) {
            if (germanFront && !flipped || !germanFront && flipped) repo.play(card)
        }
        // Only the front-to-back reveal spins; a new card appears straight away, already face up.
        val rotation = remember(turn) { Animatable(0f) }
        LaunchedEffect(turn, flipped) { rotation.animateTo(if (flipped) 180f else 0f, tween(380)) }
        val rot = rotation.value
        val showBack = rot > 90f
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 20.dp)
                .graphicsLayer { rotationY = rot; cameraDistance = 16f * density }
                .clickable(enabled = !flipped) { flipped = true }
        ) {
            PaperCard(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().graphicsLayer { rotationY = if (showBack) 180f else 0f }) {
                    // index-card header with red margin rule
                    Row(Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Label(when (card.section) {
                            "Noun" -> tr("Noun", "اسم")
                            "Verb" -> tr("Verb", "فعل")
                            "", "vocabulary" -> tr("Karteikarte", "کارت")
                            else -> card.section
                        }, C.Accent)
                        Spacer(Modifier.weight(1f))
                        val st = stateOf(card)
                        if (st != null && st.lapses > 0) Label(
                            tr("${st.lapses}× forgotten", "${st.lapses} بار فراموش‌شده"),
                            C.Muted,
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(1.5.dp).background(C.Accent.copy(alpha = .6f)))
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        if (germanFront) GenderedText(card.de, 32) else Heading(card.en, 30, align = TextAlign.Center)
                        if (showBack) {
                            Box(Modifier.padding(vertical = 18.dp).width(48.dp).height(1.dp).background(C.Rule))
                            if (germanFront) Text(card.en, color = C.Ink, fontFamily = Serif, fontSize = 24.sp, textAlign = TextAlign.Center)
                            else GenderedText(card.de, 30)
                            Spacer(Modifier.height(18.dp))
                            if (card.hasAudio) SpeakerButton(48, filled = false) { repo.play(card) }
                            if (card.note.isNotBlank()) Note(card.note.replaceFirst(Regex("^Plural: "), tr("Plural: ", "جمع: ")))
                            if (card.exDe.isNotBlank()) Example(card)
                        } else {
                            Spacer(Modifier.height(26.dp))
                            if (germanFront && card.hasAudio) SpeakerButton(48, filled = false) { repo.play(card) }
                            Spacer(Modifier.height(18.dp))
                            Label(tr("Tap to reveal", "برای نمایش پاسخ ضربه بزنید"))
                        }
                    }
                }
            }
        }

        if (!flipped) {
            InkButton(tr("Show answer", "نمایش پاسخ"), Modifier.fillMaxWidth()) { flipped = true }
        } else {
            val st = stateOf(card) ?: CardState()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple(Rating.Again, C.Red, C.OnAccent), Triple(Rating.Hard, C.Card, C.Ink),
                    Triple(Rating.Good, C.Green, C.OnAccent), Triple(Rating.Easy, C.Accent, C.OnAccent),
                ).forEach { (r, bg, fg) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Label(if (cram) " " else intervalLabel(st, r), C.Muted)
                        Spacer(Modifier.height(4.dp))
                        InkButton(ratingLabel(r), Modifier.fillMaxWidth(), color = bg, textColor = fg) {
                            onRate(card, r)
                            Sfx.play(if (r == Rating.Again) Sound.Wrong else Sound.Correct)
                            counts[r] = (counts[r] ?: 0) + 1
                            queue.removeAt(0)
                            if (r == Rating.Again) queue.add(minOf(queue.size, 3), card) else reviewed++
                            flipped = false
                            turn++
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ratingLabel(r: Rating): String = when (r) {
    Rating.Again -> tr("Again", "دوباره")
    Rating.Hard -> tr("Hard", "سخت")
    Rating.Good -> tr("Good", "خوب")
    Rating.Easy -> tr("Easy", "آسان")
}

@Composable
private fun intervalLabel(s: CardState, r: Rating): String {
    val raw = Srs.label(s, r)
    val persian = when {
        raw == "1m" -> "1 دقیقه"
        raw.endsWith("mo") -> raw.dropLast(2) + " ماه"
        raw.endsWith("d") -> raw.dropLast(1) + " روز"
        raw.endsWith("y") -> raw.dropLast(1).removeSuffix(".0") + " سال"
        else -> raw
    }
    return if (LocalPersian.current) persian else raw
}

/** Example sentence, with the vocabulary word highlighted. No audio by design. */
@Composable
private fun Example(card: Card) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Rule))
        Spacer(Modifier.height(14.dp))
        Label(tr("Beispiel", "مثال"), C.Accent)
        Spacer(Modifier.height(6.dp))
        Text(card.exDe, color = C.Ink, fontFamily = Serif, fontSize = 18.sp, lineHeight = 25.sp)
        Text(card.exEn, color = C.Muted, fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Note(text: String) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Rule))
        Spacer(Modifier.height(14.dp))
        Label(tr("Notiz", "یادداشت"), C.Accent)
        Spacer(Modifier.height(6.dp))
        Text(text, color = C.Ink, fontSize = 15.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun SessionSummary(reviewed: Int, counts: Map<Rating, Int>, modifier: Modifier, onDone: () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) {
        Label(tr("Session finished", "جلسه تمام شد"), C.Green)
        Heading(tr("$reviewed cards reviewed", "$reviewed کارت مرور شد"), 32, modifier = Modifier.padding(top = 6.dp, bottom = 24.dp))
        PaperCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                listOf(Rating.Again to C.Red, Rating.Hard to C.Ink, Rating.Good to C.Green, Rating.Easy to C.Accent).forEachIndexed { i, (r, c) ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Rule))
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                        Text(ratingLabel(r), color = c, fontFamily = Serif, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        Text("${counts[r] ?: 0}", color = C.Ink, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.height(40.dp))
        InkButton(tr("Done", "پایان"), Modifier.fillMaxWidth(), color = C.Green, onClick = onDone)
    }
}
