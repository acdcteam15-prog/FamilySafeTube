package com.example.familysafetube.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familysafetube.AppGraph
import com.example.familysafetube.AudioStep
import com.example.familysafetube.CelebrationConfig
import com.example.familysafetube.CelebrationPhrases
import com.example.familysafetube.CelebrationPlan
import com.example.familysafetube.CelebrationSettings
import com.example.familysafetube.CelebrationStore
import com.example.familysafetube.DeckId
import com.example.familysafetube.Keys
import com.example.familysafetube.PhoneLock
import com.example.familysafetube.PinStore
import com.example.familysafetube.Policy
import com.example.familysafetube.QuizDecks
import com.example.familysafetube.QuizLang
import com.example.familysafetube.QuizLevel
import com.example.familysafetube.QuizRepository
import com.example.familysafetube.R
import com.example.familysafetube.RoundLimit
import com.example.familysafetube.Schedule
import com.example.familysafetube.SettingsSteps
import com.example.familysafetube.SettingsStore
import com.example.familysafetube.SyncWorker
import com.example.familysafetube.VolumeRules
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow

/** The pages behind the Settings menu. */
enum class SettingsPage(val icon: String, val titleRes: Int) {
    TIME("⏱", R.string.settings_page_time),
    HOME("🏠", R.string.settings_page_home),
    MEDIA("🎬", R.string.settings_page_media),
    QUIZ("🧩", R.string.settings_page_quiz),
    VOICE("🎉", R.string.settings_page_voice),
    DRIVE("☁️", R.string.settings_page_drive),
    SECURITY("🔐", R.string.settings_page_security)
}

/** Width from which the menu and the open page stand side by side (tablets, landscape). */
private val TWO_PANE_MIN_WIDTH = 720.dp
private val LIMIT_PRESETS = listOf(15, 30, 45, 60, 90, 120)
private const val EXTRA_MINUTES = 10

/** The live settings: every row shows what is stored, and redraws when it changes (also when a sync changes it). */
@Composable
private fun rememberSettings(): Preferences {
    val changes = remember { (AppGraph.settings as? SettingsStore)?.changes ?: MutableStateFlow(AppGraph.settings.snapshot()) }
    val prefs by changes.collectAsStateWithLifecycle()
    return prefs
}

private fun <T> Preferences.getOr(key: Preferences.Key<T>, default: T): T = this[key] ?: default

/** Stores one setting at once: there is no Save button, and nothing can be lost. */
private fun <T> store(key: Preferences.Key<T>, value: T) = AppGraph.settings.edit { it[key] = value }

/**
 * Settings, full screen. [page] is null on the menu. On a wide screen the menu stays beside the open page.
 * Every change is stored the moment it is made.
 */
@Composable
fun SettingsScreen(
    page: SettingsPage?,
    onPage: (SettingsPage?) -> Unit,
    onClose: () -> Unit,
    onPin: () -> Unit,
    onClearStorage: () -> Unit,
    onDashboard: () -> Unit,
    onQuizEditor: () -> Unit,
    onUpdates: () -> Unit,
    onResetTimer: () -> Unit,
    onExtraTime: (minutes: Int) -> Unit,
    drive: DriveUi
) {
    val prefs = rememberSettings()

    @Composable
    fun Page(shown: SettingsPage) {
        val scroll = remember(shown) { ScrollState(0) }          // every page starts at its top
        Column(Modifier.fillMaxSize().verticalScroll(scroll).imePadding().padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            when (shown) {
                SettingsPage.TIME -> TimePage(prefs)
                SettingsPage.HOME -> HomePage(prefs)
                SettingsPage.MEDIA -> MediaPage(prefs)
                SettingsPage.QUIZ -> QuizPage(prefs, onQuizEditor)
                SettingsPage.VOICE -> VoicePage(prefs)
                SettingsPage.DRIVE -> DrivePage(prefs, drive, onClearStorage)
                SettingsPage.SECURITY -> SecurityPage(prefs, onPin)
            }
        }
    }

    Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val wide = maxWidth >= TWO_PANE_MIN_WIDTH
            BackHandler { if (page != null && !wide) onPage(null) else onClose() }
            if (wide) {
                val shown = page ?: SettingsPage.TIME
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.width(350.dp).fillMaxHeight()) {
                        TitleBar(stringResource(R.string.settings_title), stringResource(R.string.settings_done), onClose)
                        Menu(prefs, shown, onPage, onDashboard, onUpdates, onResetTimer, onExtraTime)
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.widthIn(max = 640.dp)) {
                            TitleBar(stringResource(shown.titleRes), null) {}
                            Page(shown)
                        }
                    }
                }
            } else if (page == null) {
                Column(Modifier.fillMaxSize()) {
                    TitleBar(stringResource(R.string.settings_title), stringResource(R.string.settings_done), onClose)
                    Menu(prefs, null, onPage, onDashboard, onUpdates, onResetTimer, onExtraTime)
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    TitleBar(stringResource(page.titleRes), stringResource(R.string.action_back)) { onPage(null) }
                    Page(page)
                }
            }
        }
    }
}

@Composable
private fun TitleBar(title: String, action: String?, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title, fontSize = 26.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp).semantics { heading() }
        )
        if (action != null) Button(onClick = onAction) { Text(action) }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Menu
// ═════════════════════════════════════════════════════════════════════════════
@Composable
private fun Menu(
    prefs: Preferences,
    open: SettingsPage?,
    onPage: (SettingsPage?) -> Unit,
    onDashboard: () -> Unit,
    onUpdates: () -> Unit,
    onResetTimer: () -> Unit,
    onExtraTime: (Int) -> Unit
) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
        TodayCard(Policy.globalElapsed(ctx).toInt(), Policy.globalLimit(ctx), onExtraTime, onResetTimer, onDashboard)

        SettingsGroup {
            for (item in SettingsPage.values()) {
                LinkRow(stringResource(item.titleRes), item.icon, summary(item, prefs), selected = item == open) { onPage(item) }
            }
        }
        SettingsGroup {
            LinkRow(
                stringResource(R.string.updates_title), "⬇️",
                stringResource(R.string.updates_current, stringResource(R.string.app_name), AppGraph.updates.currentVersion), onClick = onUpdates
            )
        }
        Hint(stringResource(R.string.settings_autosave), Modifier.padding(top = 8.dp))
    }
}

/** The line under a menu entry says how it is set now, so most questions are answered without opening a page. */
@Composable
private fun summary(page: SettingsPage, p: Preferences): String = when (page) {
    SettingsPage.TIME -> {
        val limit = p.getOr(Keys.TIME_LIMIT_MINS, 30)
        if (p.getOr(Keys.BEDTIME_ENABLED, true)) stringResource(
            R.string.settings_sum_time, limit,
            ltr(p.getOr(Keys.BEDTIME_START, "20:00") + "–" + p.getOr(Keys.BEDTIME_END, "07:00"))
        ) else stringResource(R.string.settings_sum_time_only, limit)
    }
    SettingsPage.HOME -> stringResource(R.string.settings_sum_home, homeCards.count { p.getOr(it.key, it.default) }, homeCards.size)
    SettingsPage.MEDIA -> {
        val volume = p.getOr(Keys.MAX_VOLUME, VolumeRules.NO_LIMIT)
        stringResource(if (p.getOr(Keys.SHUFFLE_OFFLINE, true)) R.string.settings_sum_shuffle_on else R.string.settings_sum_shuffle_off) + " · " +
            if (volume >= VolumeRules.NO_LIMIT) stringResource(R.string.settings_sum_volume_free) else stringResource(R.string.settings_sum_volume, volume)
    }
    SettingsPage.QUIZ -> stringResource(languageName(QuizLang.fromCode(p[Keys.QUIZ_LANG]))) + " · " +
        stringResource(levelName(QuizLevel.fromCode(p[Keys.QUIZ_LEVEL])))
    SettingsPage.VOICE -> p[Keys.CELEB_NAME]?.takeIf { it.isNotBlank() } ?: stringResource(R.string.settings_sum_voice)
    SettingsPage.DRIVE -> p[Keys.DRIVE_ACCOUNT]?.takeIf { it.isNotBlank() } ?: stringResource(R.string.drive_not_signed_in)
    SettingsPage.SECURITY -> stringResource(if (p[Keys.PIN_HASH] != null) R.string.settings_sum_pin else R.string.settings_sum_no_pin)
}

private fun languageName(lang: QuizLang) = if (lang == QuizLang.AR) R.string.lang_arabic else R.string.lang_english

private fun levelName(level: QuizLevel) = when (level) {
    QuizLevel.BABY -> R.string.level_name_baby
    QuizLevel.TODDLER -> R.string.level_name_toddler
    QuizLevel.OLDER -> R.string.level_name_older
}

/** Today at a glance, with the three things a parent does most often. */
@Composable
private fun TodayCard(used: Int, limit: Int, onExtraTime: (Int) -> Unit, onReset: () -> Unit, onDashboard: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brand.TodayBrush).padding(20.dp)
    ) {
        Text(stringResource(R.string.settings_today), color = Color(0xD9FFFFFF), fontSize = 13.sp)
        Text(stringResource(R.string.home_usage_numbers, used, limit), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0x40FFFFFF))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth((used.toFloat() / limit.coerceAtLeast(1)).coerceIn(0f, 1f)).clip(CircleShape).background(Color.White))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(stringResource(R.string.lock_grant_option, EXTRA_MINUTES), false) { onExtraTime(EXTRA_MINUTES) }
            Pill(stringResource(R.string.btn_reset_timer), false, onReset)
            Pill(stringResource(R.string.settings_page_dashboard), false, onDashboard)
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Pages
// ═════════════════════════════════════════════════════════════════════════════
@Composable
private fun TimePage(p: Preferences) {
    val limit = p.getOr(Keys.TIME_LIMIT_MINS, 30)
    SettingsGroup(stringResource(R.string.settings_limit_label)) {
        StepRow(stringResource(R.string.settings_every_day), stringResource(R.string.chip_minutes, limit)) { up ->
            store(Keys.TIME_LIMIT_MINS, SettingsSteps.limit(limit, up))
        }
        ChoiceRow(LIMIT_PRESETS.map { it to stringResource(R.string.chip_minutes, it) }, limit) { store(Keys.TIME_LIMIT_MINS, it) }
    }

    val bedtime = p.getOr(Keys.BEDTIME_ENABLED, true)
    SettingsGroup(stringResource(R.string.settings_bed_title)) {
        ToggleRow(stringResource(R.string.settings_bed_enable), bedtime, stringResource(R.string.settings_bed_hint)) { store(Keys.BEDTIME_ENABLED, it) }
        if (bedtime) {
            TimeRow(stringResource(R.string.settings_from), p.getOr(Keys.BEDTIME_START, "20:00")) { store(Keys.BEDTIME_START, it) }
            TimeRow(stringResource(R.string.settings_to), p.getOr(Keys.BEDTIME_END, "07:00")) { store(Keys.BEDTIME_END, it) }
        }
    }

    val weekend = p.getOr(Keys.WEEKEND_ENABLED, false)
    SettingsGroup(stringResource(R.string.settings_weekend_title)) {
        ToggleRow(stringResource(R.string.settings_weekend_enable), weekend) { on ->
            AppGraph.settings.edit {
                it[Keys.WEEKEND_ENABLED] = on
                // the values shown below are the ones that count, also the first time
                if (it[Keys.WEEKEND_LIMIT] == null) it[Keys.WEEKEND_LIMIT] = 60
                if (it[Keys.WEEKEND_BED_START] == null) it[Keys.WEEKEND_BED_START] = "22:00"
                if (it[Keys.WEEKEND_BED_END] == null) it[Keys.WEEKEND_BED_END] = "09:00"
            }
        }
        if (weekend) {
            val days = Schedule.parseDays(p.getOr(Keys.WEEKEND_DAYS, ""))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (day in DayOfWeek.values()) Pill(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()), day in days) {
                    store(Keys.WEEKEND_DAYS, Schedule.formatDays(SettingsSteps.toggleDay(days, day)))
                }
            }
            val weekendLimit = p.getOr(Keys.WEEKEND_LIMIT, 60)
            StepRow(stringResource(R.string.settings_weekend_limit), stringResource(R.string.chip_minutes, weekendLimit)) { up ->
                store(Keys.WEEKEND_LIMIT, SettingsSteps.limit(weekendLimit, up))
            }
            if (bedtime) {
                TimeRow(stringResource(R.string.settings_weekend_bed_start), p.getOr(Keys.WEEKEND_BED_START, "22:00")) { store(Keys.WEEKEND_BED_START, it) }
                TimeRow(stringResource(R.string.settings_weekend_bed_end), p.getOr(Keys.WEEKEND_BED_END, "09:00")) { store(Keys.WEEKEND_BED_END, it) }
            }
        }
    }

    SettingsGroup(stringResource(R.string.settings_cat_label)) {
        ModeLimit(p, Policy.CAT_VIDEOS, R.string.cat_label_videos)
        ModeLimit(p, Policy.CAT_IMAGES, R.string.settings_limit_images)
        ModeLimit(p, Policy.CAT_YOUTUBE, R.string.cat_label_youtube)
    }
}

@Composable
private fun ModeLimit(p: Preferences, category: String, title: Int) {
    val key = Keys.catLimit(category)
    val value = p.getOr(key, 0)
    StepRow(
        stringResource(title),
        if (value == 0) stringResource(R.string.settings_quiz_rounds_none) else stringResource(R.string.chip_minutes, value)
    ) { up -> store(key, SettingsSteps.modeLimit(value, up)) }
}

private class HomeCard(val key: Preferences.Key<Boolean>, val default: Boolean, val title: Int)

private val homeCards = listOf(
    HomeCard(Keys.CARD_VIDEOS, true, R.string.mode_offline),
    HomeCard(Keys.CARD_IMAGES, true, R.string.mode_images),
    HomeCard(Keys.QUIZ_ENABLED, true, R.string.mode_quiz),
    HomeCard(Keys.PLAY_ENABLED, true, R.string.mode_play),
    HomeCard(Keys.CONNECT_ENABLED, true, R.string.mode_connect),
    HomeCard(Keys.MATCH_ENABLED, true, R.string.mode_match),
    HomeCard(Keys.CARD_YOUTUBE, false, R.string.mode_youtube)
)

@Composable
private fun HomePage(p: Preferences) {
    SettingsGroup(stringResource(R.string.settings_cards_title)) {
        for (card in homeCards) ToggleRow(stringResource(card.title), p.getOr(card.key, card.default)) { store(card.key, it) }
    }
}

@Composable
private fun MediaPage(p: Preferences) {
    val volume = p.getOr(Keys.MAX_VOLUME, VolumeRules.NO_LIMIT)
    SettingsGroup(stringResource(R.string.settings_sound_title)) {
        StepRow(
            stringResource(R.string.settings_max_volume),
            if (volume >= VolumeRules.NO_LIMIT) stringResource(R.string.settings_quiz_rounds_none) else ltr("$volume%"),
            hint = stringResource(R.string.settings_max_volume_hint)
        ) { up -> store(Keys.MAX_VOLUME, SettingsSteps.volume(volume, up)) }
    }
    SettingsGroup(stringResource(R.string.settings_videos_title)) {
        ToggleRow(stringResource(R.string.settings_shuffle), p.getOr(Keys.SHUFFLE_OFFLINE, true), stringResource(R.string.settings_shuffle_hint)) { store(Keys.SHUFFLE_OFFLINE, it) }
        ToggleRow(stringResource(R.string.settings_picker), p.getOr(Keys.VIDEO_PICKER, true), stringResource(R.string.settings_picker_hint)) { store(Keys.VIDEO_PICKER, it) }
        ToggleRow(stringResource(R.string.settings_autoplay), p.getOr(Keys.AUTOPLAY_NEXT, false), stringResource(R.string.settings_autoplay_hint)) { store(Keys.AUTOPLAY_NEXT, it) }
    }
    SettingsGroup(stringResource(R.string.settings_pictures_title)) {
        ToggleRow(stringResource(R.string.settings_voice), p.getOr(Keys.VOICE_OVER, true), stringResource(R.string.settings_voice_hint)) { store(Keys.VOICE_OVER, it) }
    }
}

@Composable
private fun QuizPage(p: Preferences, onQuizEditor: () -> Unit) {
    val quizLang = QuizLang.fromCode(p[Keys.QUIZ_LANG])
    SettingsGroup {
        ChoiceRow(
            QuizLang.values().map { it to stringResource(languageName(it)) }, quizLang, stringResource(R.string.settings_quiz_language)
        ) { store(Keys.QUIZ_LANG, it.code) }
        val level = QuizLevel.fromCode(p[Keys.QUIZ_LEVEL])
        ChoiceRow(QuizLevel.values().map { it to stringResource(levelName(it)) }, level, stringResource(R.string.settings_quiz_level)) { store(Keys.QUIZ_LEVEL, it.code) }
        Hint(stringResource(when (level) {
            QuizLevel.BABY -> R.string.level_baby
            QuizLevel.TODDLER -> R.string.level_toddler
            QuizLevel.OLDER -> R.string.level_older
        }))
    }
    SettingsGroup(stringResource(R.string.mode_quiz)) {
        LinkRow(stringResource(R.string.settings_quiz_edit), "✏️", stringResource(R.string.settings_quiz_edit_hint), onClick = onQuizEditor)
        ToggleRow(stringResource(R.string.settings_quiz_sound_only), p.getOr(Keys.QUIZ_SOUND_ONLY, true), stringResource(R.string.settings_quiz_sound_only_hint)) { store(Keys.QUIZ_SOUND_ONLY, it) }
        ToggleRow(stringResource(R.string.settings_quiz_phonics), p.getOr(Keys.QUIZ_PHONICS, false), stringResource(R.string.settings_quiz_phonics_hint)) { store(Keys.QUIZ_PHONICS, it) }
        ChoiceRow(
            RoundLimit.CHOICES.map { it to if (it == 0) stringResource(R.string.settings_quiz_rounds_none) else it.toString() },
            RoundLimit.sanitize(p.getOr(Keys.QUIZ_ROUNDS_LIMIT, 0)), stringResource(R.string.settings_quiz_rounds)
        ) { store(Keys.QUIZ_ROUNDS_LIMIT, it) }
    }
    val decks = QuizDecks.parse(p[Keys.QUIZ_DECKS])
    SettingsGroup(stringResource(R.string.settings_quiz_decks)) {
        for ((deck, label) in listOf(
            DeckId.AR_LETTERS to R.string.deck_arletters, DeckId.EN_LETTERS to R.string.deck_enletters,
            DeckId.NUMBERS to R.string.deck_numbers, DeckId.COUNTING to R.string.deck_counting
        )) ToggleRow(stringResource(label), deck in decks) { on ->
            store(Keys.QUIZ_DECKS, QuizDecks.format(if (on) decks + deck else decks - deck))
        }
    }
}

@Composable
private fun VoicePage(p: Preferences) {
    val ctx = LocalContext.current
    val quizLang = QuizLang.fromCode(p[Keys.QUIZ_LANG])
    // Kept here while typing (the stored name is cleaned up); every change is also stored at once.
    var celebration by remember { mutableStateOf(CelebrationStore.load()) }
    val audio = rememberQuizAudio()                               // for the Test buttons
    fun change(next: CelebrationConfig) {
        celebration = next
        AppGraph.settings.edit { p -> CelebrationStore.write(p, celebration) }
    }
    CelebrationSection(
        config = celebration,
        onChange = ::change,
        lang = quizLang,
        praise = remember { QuizRepository.praise() },
        onHear = { id ->
            val shown = if (celebration.useName) CelebrationSettings.cleanName(celebration.name) else ""
            val style = celebration.style.clamped()
            audio.play(listOf(
                AudioStep.Tts(CelebrationPhrases.text(quizLang, id, shown, celebration.diacritics, celebration.gender), quizLang, style.pitch, style.rate)
            ))
        },
        ttsAvailable = audio.isTtsAvailable(quizLang),
        onOpenVoiceSettings = { openVoiceSettings(ctx) },
        onTest = { event ->
            audio.play(CelebrationPlan.build(celebration, event, quizLang, QuizRepository.praise().clipsFor(event.praiseEvent), null, null).steps)
        }
    )
}

@Composable
private fun DrivePage(p: Preferences, drive: DriveUi, onClearStorage: () -> Unit) {
    val ctx = LocalContext.current
    val account = p.getOr(Keys.DRIVE_ACCOUNT, "")
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun check(create: Boolean) {
        busy = true
        status = ctx.getString(R.string.drive_working)
        drive.driveCheck(create) { msg -> busy = false; status = msg }
    }

    SyncStatusCard()

    SettingsGroup(stringResource(R.string.settings_drive_label)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (account.isBlank()) stringResource(R.string.drive_not_signed_in) else stringResource(R.string.drive_account, account),
                fontSize = 16.sp
            )
            if (account.isBlank()) {
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        drive.driveSignIn { msg -> busy = false; status = msg }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.drive_sign_in)) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = !busy, onClick = { check(false) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.drive_check)) }
                    OutlinedButton(enabled = !busy, onClick = { check(true) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.drive_create)) }
                }
            }
            if (status.isNotBlank()) Text(status, fontSize = 14.sp)
            Text(stringResource(R.string.drive_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            if (account.isNotBlank()) TextButton(
                enabled = !busy,
                onClick = { drive.driveSignOut { status = ctx.getString(R.string.drive_signed_out_msg) } }
            ) { Text(stringResource(R.string.drive_sign_out)) }
        }
    }

    RemovedFoldersSection()

    SettingsGroup(stringResource(R.string.settings_sync_title)) {
        TimeRow(stringResource(R.string.settings_sync_time), p.getOr(Keys.SYNC_TIME, "06:00")) {
            store(Keys.SYNC_TIME, it)
            SyncWorker.scheduleDaily(ctx, replace = true)        // move the daily sync to the new time
        }
        ToggleRow(stringResource(R.string.settings_wifi_only), p.getOr(Keys.SYNC_WIFI_ONLY, false)) {
            store(Keys.SYNC_WIFI_ONLY, it)
            SyncWorker.scheduleDaily(ctx, replace = true)
        }
    }

    SettingsGroup(stringResource(R.string.settings_remote_label)) {
        ToggleRow(stringResource(R.string.settings_remote_enable), p.getOr(Keys.REMOTE_ENABLED, false), remoteStatus(p)) { store(Keys.REMOTE_ENABLED, it) }
    }

    SettingsGroup(stringResource(R.string.settings_storage_title)) {
        LinkRow(stringResource(R.string.settings_clear_storage), "🗑️", stringResource(R.string.settings_clear_hint), onClick = onClearStorage)
    }
}

@Composable
private fun remoteStatus(p: Preferences): String {
    val last = p.getOr(Keys.REMOTE_LAST_TS, 0L)
    if (last == 0L) return stringResource(R.string.settings_remote_none)
    val whenText = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(last))
    return stringResource(if (p.getOr(Keys.REMOTE_LAST_OK, false)) R.string.settings_remote_ok else R.string.settings_remote_bad, whenText)
}

@Composable
private fun SecurityPage(p: Preferences, onPin: () -> Unit) {
    val ctx = LocalContext.current
    val phoneLock = p.getOr(Keys.PHONE_LOCK, true)
    val bioOnly = p.getOr(Keys.PHONE_LOCK_BIO_ONLY, false)
    val available = remember { PhoneLock.isAvailable(ctx, false) }
    val bioAvailable = remember { PhoneLock.isAvailable(ctx, true) }
    SettingsGroup(stringResource(R.string.settings_phone_label)) {
        ToggleRow(stringResource(R.string.settings_phone_use), phoneLock, stringResource(R.string.settings_phone_use_hint)) { store(Keys.PHONE_LOCK, it) }
        if (phoneLock) ToggleRow(stringResource(R.string.settings_phone_bio_only), bioOnly) { store(Keys.PHONE_LOCK_BIO_ONLY, it) }
        if (!available) Hint(stringResource(R.string.settings_phone_unavailable))
        else if (phoneLock && bioOnly && !bioAvailable) Hint(stringResource(R.string.settings_phone_no_bio))
    }
    SettingsGroup(stringResource(R.string.settings_pin_label)) {
        LinkRow(
            stringResource(if (PinStore.hasPin(ctx)) R.string.settings_pin_change else R.string.settings_pin_set), "🔑",
            stringResource(R.string.settings_pin_hint), onClick = onPin
        )
    }
}

/** Opens the phone's text-to-speech settings (to install or fix a voice); falls back to the main Settings app. */
private fun openVoiceSettings(ctx: Context) {
    for (intent in listOf(Intent("com.android.settings.TTS_SETTINGS"), Intent(android.provider.Settings.ACTION_SETTINGS))) {
        try {
            ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) { /* try the next one */ }
    }
}
