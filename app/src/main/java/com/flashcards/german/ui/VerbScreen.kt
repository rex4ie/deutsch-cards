package com.flashcards.german.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flashcards.german.*
import kotlinx.coroutines.launch

data class VerbResult(val right: Map<String, Int>, val wrong: Map<String, Int>)

// ---------------------------------------------------------------- the Practice tab

/** The Practice tab: der/die/das and verb forms, one switch apart. */
@Composable
fun PracticeTab(
    repo: Repo, p: Progress,
    onTab: (String) -> Unit,
    onGender: (GenderMode) -> Unit, onGenderScope: (Boolean) -> Unit,
    onVerbs: (VerbMode) -> Unit, onVerbForms: (VerbFormChoice) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp)) {
            Segmented(listOf("artikel" to "der · die · das", "verbs" to tr("Verb forms", "صورت‌های فعل")), p.practiceTab, onTab)
        }
        Box(Modifier.weight(1f)) {
            if (p.practiceTab == "verbs") VerbHub(repo, p, onVerbs, onVerbForms)
            else GenderHub(repo, p, onGender, onGenderScope)
        }
    }
}

@Composable
fun VerbHub(repo: Repo, p: Progress, onPlay: (VerbMode) -> Unit, onForms: (VerbFormChoice) -> Unit) {
    LaunchedEffect(Unit) { repo.refreshVerbs() }
    val verbs = repo.verbs
    val choice = runCatching { VerbFormChoice.valueOf(p.verbForms) }.getOrDefault(VerbFormChoice.Both)
    val stats = p.verbStats
    val seen = stats.values.sumOf { it.right + it.wrong }
    val right = stats.values.sumOf { it.right }
    val known = stats.values.count { it.knownForm() }
    val weak = remember(verbs, stats) { weakVerbForms(verbs, stats) }
    val irregular = remember(verbs) { verbs.count { it.irr } }
    val collinsN = remember(verbs) { verbs.count { 'c' in it.src } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("ging · gegangen", color = C.Accent, fontFamily = Serif, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text(tr("Choose the Präteritum or the Perfekt.", "بین Präteritum و Perfekt یکی را انتخاب کنید."), color = C.Muted, fontSize = 15.sp)
        Spacer(Modifier.height(16.dp))
        val bothLabel = tr("Both", "هر دو")
        Segmented(VerbFormChoice.entries.map { it to if (it == VerbFormChoice.Both) bothLabel else it.label }, choice, onForms)
        Spacer(Modifier.height(16.dp))

        PaperCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(18.dp)) {
                BigStat(if (seen == 0) "–" else "${right * 100 / seen}%", tr("Accuracy", "دقت"), Modifier.weight(1f))
                BigStat("$known", tr("Forms known", "صورت‌های آموخته"), Modifier.weight(1f))
                BigStat("${verbs.size}", tr("Verbs", "فعل‌ها"), Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(18.dp))
        val any = verbs.isNotEmpty()
        ModeCard(Icons.Rounded.Casino, tr("Round of 20", "دور ۲۰تایی"), tr("All verbs, favouring forms you don't know yet", "همهٔ فعل‌ها، با اولویت صورت‌هایی که هنوز نمی‌دانید"), null, any) { onPlay(VerbMode.Round) }
        ModeCard(Icons.Rounded.Bolt, tr("Irregular verbs", "فعل‌های بی‌قاعده"), tr("The ones you have to learn by heart: gehen, ging, gegangen", "آن‌هایی که باید از حفظ یاد بگیرید: gehen, ging, gegangen"), "$irregular", irregular > 0) { onPlay(VerbMode.Irregular) }
        ModeCard(Icons.Rounded.Healing, tr("Weak spots", "نقاط ضعف"), if (weak == 0) tr("Forms you get wrong will collect here", "صورت‌هایی که اشتباه می‌زنید اینجا جمع می‌شوند") else tr("Forms you've got wrong before", "صورت‌هایی که قبلاً اشتباه زده‌اید"), if (weak > 0) "$weak" else null, weak > 0) { onPlay(VerbMode.Weak) }
        ModeCard(Icons.Rounded.Forest, tr("Collins verbs", "فعل‌های کالینز"), tr("Verbs from the Learn path", "فعل‌های مسیر یادگیری"), if (collinsN > 0) "$collinsN" else null, collinsN > 0) { onPlay(VerbMode.Collins) }
        Text(
            tr("Verb forms from LanguageTool's German dictionary (CC BY-SA 4.0).", "صورت‌های فعل از فرهنگ آلمانی LanguageTool (CC BY-SA 4.0)."),
            color = C.Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 14.dp),
        )
    }
}

// ---------------------------------------------------------------- game

@Composable
fun VerbGame(questions: List<VerbQ>, onExit: () -> Unit, onFinish: (VerbResult) -> Unit) {
    var idx by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var verdict by remember { mutableStateOf<VerbVerdict?>(null) }
    var finished by remember { mutableStateOf(false) }
    val right = remember { mutableStateMapOf<String, Int>() }
    val wrong = remember { mutableStateMapOf<String, Int>() }
    val missed = remember { mutableStateListOf<VerbQ>() }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current


    fun finish() {
        if (finished) return
        finished = true
        onFinish(VerbResult(right.toMap(), wrong.toMap()))
    }

    if (finished) {
        VerbSummary(right.values.sum(), wrong.values.sum(), missed, onExit)
        return
    }
    val q = questions.getOrNull(idx) ?: run { LaunchedEffect(Unit) { finish() }; return }
    val choices = remember(q) { verbChoices(q) }

    fun submit() {
        if (verdict != null) {
            verdict = null; input = ""
            if (idx + 1 >= questions.size) finish() else idx++
            return
        }
        if (input.isBlank()) return
        val v = checkVerb(q, input)
        verdict = v
        if (v == VerbVerdict.Right) {
            right[q.statId] = (right[q.statId] ?: 0) + 1
            Sfx.play(Sound.Correct)
        } else {
            wrong[q.statId] = (wrong[q.statId] ?: 0) + 1
            if (missed.none { it.statId == q.statId }) missed += q
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            Sfx.play(Sound.Wrong)
            scope.launch { repeat(3) { shake.animateTo(12f, tween(45)); shake.animateTo(-12f, tween(45)) }; shake.animateTo(0f, tween(45)) }
        }
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.Rounded.Close, tr("Stop", "توقف"), onClick = { if (right.isEmpty() && wrong.isEmpty()) onExit() else finish() })
            Spacer(Modifier.width(8.dp))
            ProgressBar(idx.toFloat() / questions.size, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Text("${idx + 1}/${questions.size}", color = C.Muted, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            val ok = verdict == VerbVerdict.Right
            val frame = when (verdict) { null -> C.Line; VerbVerdict.Right -> C.Accent; else -> C.Red }
            Column(
                Modifier.offset { IntOffset(shake.value.toInt(), 0) }.fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp)).background(C.Card).border(2.dp, frame, RoundedCornerShape(24.dp))
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(q.form.title, C.Accent)
                    if (q.verb.irr) Tag(tr("irregular", "بی‌قاعده"), C.Gold)
                }
                Spacer(Modifier.height(14.dp))
                Text(q.verb.inf, color = C.Ink, fontFamily = Serif, fontSize = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 42.sp)
                Text(q.verb.en, color = C.Muted, fontSize = 15.sp, textAlign = TextAlign.Center)
                if (q.verb.ctx.isNotEmpty()) Text(
                    q.verb.ctx, color = C.Muted, fontSize = 13.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(20.dp))

            Text("${PERSONS[q.person]} ...", color = C.Accent, fontFamily = Serif, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            choices.forEach { choice ->
                val state = when {
                    verdict != null && choice == q.answer -> TileState.Correct
                    verdict != null && choice == input -> TileState.Wrong
                    choice == input -> TileState.Selected
                    else -> TileState.Idle
                }
                Spacer(Modifier.height(8.dp))
                OptionTile(choice, state, Modifier.fillMaxWidth(), serif = true) {
                    if (verdict == null) input = choice
                }
            }
            if (verdict != null) {
                Spacer(Modifier.height(16.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Sunk).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, null, tint = if (ok) C.Accent else C.Red, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (ok) "Richtig" else "${PERSONS[q.person].substringBefore('/')} ${q.answer}", color = if (ok) C.Accent else C.Ink, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    }
                    if (verdict == VerbVerdict.WrongAux) {
                        val aux = if (q.verb.mainAux == 's') "sein" else "haben"
                        Text(
                            tr("Right participle, but ${q.verb.inf} takes $aux.", "صفت مفعولی درست است، اما ${q.verb.inf} با $aux می‌آید."),
                            color = C.Ink, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    Text(q.verb.parts, color = C.Muted, fontSize = 14.sp, fontFamily = Serif, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val primaryLabel = if (verdict == null) tr("Check", "بررسی") else tr("Next", "بعدی")
        InkButton(primaryLabel, Modifier.fillMaxWidth(), enabled = verdict != null || input.isNotBlank()) { submit() }
    }
}

@Composable
private fun VerbSummary(right: Int, wrong: Int, missed: List<VerbQ>, onExit: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(24.dp))
            Label(tr("Verb forms", "صورت‌های فعل"), C.Accent)
            Heading(tr("$right of ${right + wrong} right", "پاسخ درست: $right از ${right + wrong}"), 34)
            Spacer(Modifier.height(4.dp))
            Text(
                if (right + wrong == 0) tr("No answers this time.", "این بار پاسخی داده نشد.")
                else tr("${right * 100 / (right + wrong)}% accuracy", "دقت ${right * 100 / (right + wrong)}٪"),
                color = C.Muted, fontSize = 16.sp,
            )
            if (missed.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Label(tr("Worth another look", "مرور دوباره"))
                Spacer(Modifier.height(8.dp))
                PaperCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                        missed.forEachIndexed { i, q ->
                            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Rule))
                            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                                Text(q.verb.parts, color = C.Ink, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(q.verb.en, color = C.Muted, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        InkButton(tr("Done", "پایان"), Modifier.fillMaxWidth(), onClick = onExit)
    }
}
