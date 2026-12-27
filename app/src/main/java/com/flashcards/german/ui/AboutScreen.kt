package com.flashcards.german.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flashcards.german.*
import kotlinx.coroutines.launch

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: Updater.Release) : UpdateState
    data class Downloading(val fraction: Float) : UpdateState
    data class Failed(val message: String) : UpdateState
}

@Composable
fun AboutScreen(repo: Repo, progress: Progress, initial: UpdateState, onLanguage: (Boolean) -> Unit, onLimit: (Boolean, Int) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(initial) }
    val unreachableMsg = tr("Couldn't reach GitHub", "نمی‌توان به GitHub متصل شد")
    val downloadFailedMsg = tr("Download failed", "دانلود ناموفق بود")

    fun check() {
        state = UpdateState.Checking
        scope.launch {
            state = runCatching { Updater.fetchLatest() }.fold(
                { if (it.versionCode > BuildConfig.VERSION_CODE) UpdateState.Available(it) else UpdateState.UpToDate },
                { UpdateState.Failed(it.message ?: unreachableMsg) },
            )
        }
    }
    fun install(r: Updater.Release) {
        if (!Updater.canInstall(ctx)) { Updater.openInstallPermission(ctx); return }
        state = UpdateState.Downloading(0f)
        scope.launch {
            runCatching { Updater.download(ctx, r.apkUrl) { f -> state = UpdateState.Downloading(f) } }
                .onSuccess { Updater.install(ctx, it); state = UpdateState.Available(r) }
                .onFailure { state = UpdateState.Failed(it.message ?: downloadFailedMsg) }
        }
    }
    LaunchedEffect(Unit) { if (state == UpdateState.Idle) check() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        IconBtn(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "بازگشت"), onClick = onBack)
        Spacer(Modifier.height(20.dp))
        Label(tr("About", "درباره"), C.Accent)
        Heading("Wortschatz", 40)
        Label(tr("Version ${BuildConfig.VERSION_NAME}", "نسخهٔ ${BuildConfig.VERSION_NAME}"))
        Spacer(Modifier.height(28.dp))
        PaperCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Label(tr("Updates", "به‌روزرسانی‌ها"))
                Spacer(Modifier.height(8.dp))
                when (val s = state) {
                    UpdateState.Idle, UpdateState.Checking -> Heading(tr("Checking…", "در حال بررسی…"), 22, C.Muted)
                    UpdateState.UpToDate -> Heading(tr("You're up to date.", "به‌روز هستید."), 22, C.Green)
                    is UpdateState.Failed -> Text(s.message, color = C.Red)
                    is UpdateState.Available -> Heading(
                        tr("Version 1.0.${s.release.versionCode} is ready.", "نسخهٔ 1.0.${s.release.versionCode} آماده است."),
                        22, C.Accent,
                    )
                    is UpdateState.Downloading -> {
                        Heading(tr("Downloading ${(s.fraction * 100).toInt()} %", "در حال دانلود ${(s.fraction * 100).toInt()}٪"), 22)
                        Spacer(Modifier.height(10.dp))
                        ProgressBar(s.fraction, Modifier.fillMaxWidth(), C.Green)
                    }
                }
                Spacer(Modifier.height(18.dp))
                when (val s = state) {
                    is UpdateState.Available -> InkButton(tr("Download & install", "دانلود و نصب"), Modifier.fillMaxWidth(), color = C.Accent) { install(s.release) }
                    is UpdateState.Downloading, UpdateState.Checking -> InkButton(tr("Please wait", "لطفاً صبر کنید"), Modifier.fillMaxWidth(), enabled = false) {}
                    else -> InkButton(tr("Check for updates", "بررسی به‌روزرسانی‌ها"), Modifier.fillMaxWidth()) { check() }
                }
                if (!Updater.canInstall(ctx)) Text(
                    tr("Android will ask once for permission to install updates.", "اندروید یک بار برای نصب به‌روزرسانی‌ها اجازه می‌خواهد."),
                    color = C.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Label(tr("Settings", "تنظیمات"))
        Text(tr("Language", "زبان"), color = C.Ink, modifier = Modifier.padding(top = 12.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(false to "English", true to "فارسی").forEach { (fa, name) ->
                OptionTile(name, if (LocalPersian.current == fa) TileState.Selected else TileState.Idle,
                    Modifier.weight(1f)) { onLanguage(fa) }
            }
        }
        Spacer(Modifier.height(4.dp))
        var sfx by remember { mutableStateOf(Sfx.enabled) }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Sound effects", "جلوه‌های صوتی"), color = C.Muted, fontFamily = Serif, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Switch(
                checked = sfx, onCheckedChange = { sfx = it; Sfx.setEnabled(it); if (it) Sfx.play(Sound.Correct) },
                colors = SwitchDefaults.colors(checkedTrackColor = C.Accent, checkedThumbColor = C.OnAccent),
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Daily card limit", "محدودیت روزانهٔ کارت"), color = C.Muted, fontFamily = Serif, fontSize = 16.sp)
                Text(tr("Review and My Words each get their own limit", "مرور و واژگان من هر کدام محدودیت جداگانه دارند"), color = C.Muted, fontSize = 12.sp)
            }
            Switch(
                checked = progress.dailyLimitOn, onCheckedChange = { onLimit(it, progress.dailyLimit) },
                colors = SwitchDefaults.colors(checkedTrackColor = C.Accent, checkedThumbColor = C.OnAccent),
            )
        }
        if (progress.dailyLimitOn) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Cards per section per day", "کارت در هر بخش در روز"), color = C.Muted, fontFamily = Serif, fontSize = 16.sp, modifier = Modifier.weight(1f))
            IconBtn(Icons.Rounded.Remove, tr("Fewer", "کمتر"), tint = C.Accent) { onLimit(true, (progress.dailyLimit - 5).coerceAtLeast(5)) }
            Text("${progress.dailyLimit}", color = C.Ink, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
            IconBtn(Icons.Rounded.Add, tr("More", "بیشتر"), tint = C.Accent) { onLimit(true, (progress.dailyLimit + 5).coerceAtMost(200)) }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
        Spacer(Modifier.height(28.dp))
        Label(tr("Your progress", "پیشرفت شما"))
        Spacer(Modifier.height(4.dp))
        Row2(tr("Lessons", "درس‌ها"), "${progress.completedLessons.size} / ${repo.lessons.size}")
        Row2(tr("Words seen", "واژگان دیده‌شده"), "${progress.cards.size} / ${repo.allCards.size}")
        Row2(tr("Experience", "تجربه"), "${progress.xp} xp")
        Row2(tr("My Words", "واژگان من"), tr("${progress.personalCards.size} cards studied", "${progress.personalCards.size} کارت مطالعه‌شده"))
        Spacer(Modifier.height(28.dp))
        Label(tr("Credits", "اعتبارها"))
        Spacer(Modifier.height(4.dp))
        Row2(tr("Words", "واژگان"), "Collins German 3000")
        Row2(tr("Voice", "صدا"), "Edge neural TTS · Katja")
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Updater.REPO_URL))) }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tr("Source on GitHub", "منبع در GitHub"), color = C.Accent, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = C.Accent, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun Row2(k: String, v: String) {
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text(k, color = C.Muted, fontFamily = Serif, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text(v, color = C.Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.End)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
    }
}
