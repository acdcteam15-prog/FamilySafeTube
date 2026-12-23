package com.example.familysafetube.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material3.Switch
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familysafetube.AppGraph
import com.example.familysafetube.FormError
import com.example.familysafetube.FormResult
import com.example.familysafetube.GateGuard
import com.example.familysafetube.GateMethod
import com.example.familysafetube.GateRules
import com.example.familysafetube.GateStart
import com.example.familysafetube.Keys
import com.example.familysafetube.ImageCategoryStore
import com.example.familysafetube.PhoneLock
import com.example.familysafetube.PinStore
import com.example.familysafetube.DeckId
import com.example.familysafetube.QuizDecks
import com.example.familysafetube.QuizLang
import com.example.familysafetube.QuizLevel
import com.example.familysafetube.RoundLimit
import com.example.familysafetube.Policy
import com.example.familysafetube.R
import com.example.familysafetube.Schedule
import com.example.familysafetube.SettingsForm
import com.example.familysafetube.SettingsInput
import com.example.familysafetube.DriveAuth
import com.example.familysafetube.SyncWorker
import com.example.familysafetube.UsageTracker
import com.example.familysafetube.get
import com.example.familysafetube.getOr
import androidx.compose.runtime.DisposableEffect
import com.example.familysafetube.AudioStep
import com.example.familysafetube.CelebrationPhrases
import com.example.familysafetube.CelebrationPlan
import com.example.familysafetube.CelebrationSettings
import com.example.familysafetube.CelebrationStore
import com.example.familysafetube.QuizAudio
import com.example.familysafetube.QuizRepository

/** Opens the phone's text-to-speech settings (to install or fix a voice); falls back to the main Settings app. */
private fun openVoiceSettings(ctx: android.content.Context) {
    for (intent in listOf(
        android.content.Intent("com.android.settings.TTS_SETTINGS"),
        android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
    )) {
        try {
            ctx.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) { /* try the next one */ }
    }
}

/** Quick picks under the daily limit field (minutes). */
private val LIMIT_PRESETS = listOf(15, 30, 45, 60, 90, 120)

private fun waitText(ctx: android.content.Context, seconds: Long): String =
    if (seconds < 60) ctx.getString(R.string.wait_seconds, seconds.toInt())
    else ctx.getString(R.string.wait_minutes, ((seconds + 59) / 60).toInt())

// ═════════════════════════════════════════════════════════════════════════════
// Parental gate
// ═════════════════════════════════════════════════════════════════════════════
private enum class GateStage { PHONE, CHOICE, PIN, MATH }

/**
 * Parent verification. First choice is the phone's own lock (face, fingerprint or the phone PIN) when the phone has one
 * and the parent has not switched it off; otherwise (or after "Other ways") the app PIN or a very easy maths question.
 * The maths fallback stays available even when a PIN is set (it is the PIN-recovery path). A wrong PIN / maths answer
 * is counted by [GateGuard]; after three, the PIN and maths lock with an escalating, persistent delay (the phone lock
 * stays usable: it has its own protection).
 */
@Composable
fun ParentGate(onSuccess: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current

    val phoneOn = remember { PhoneLock.isOn(ctx) }
    val hasPin = remember { PinStore.hasPin(ctx) }
    val lockMs = remember { GateGuard.remainingLockMs(ctx) }
    val gateOpen = GateRules.gateOpenForAttempts(lockMs, phoneOn)

    // Locked out (and no phone lock to fall back on)? Tell the parent and close straight away.
    LaunchedEffect(Unit) {
        if (!gateOpen) {
            Toast.makeText(ctx, ctx.getString(R.string.gate_still_locked, waitText(ctx, lockMs / 1000)), Toast.LENGTH_LONG).show()
            UsageTracker.recordLockAttempt(ctx)
            onDismiss()
        }
    }
    if (!gateOpen) return

    var stage by remember {
        mutableStateOf(
            when (GateRules.start(phoneOn, hasPin)) {
                GateStart.PHONE -> GateStage.PHONE
                GateStart.CHOICE -> GateStage.CHOICE
                GateStart.MATH -> GateStage.MATH
            }
        )
    }

    fun failed() {
        UsageTracker.recordLockAttempt(ctx)
        val lockSecs = GateGuard.recordFailure(ctx)
        val msg = if (lockSecs > 0) ctx.getString(R.string.gate_locked, waitText(ctx, lockSecs.toLong()))
                  else ctx.getString(R.string.gate_wrong, GateGuard.attemptsLeft(ctx))
        Toast.makeText(ctx, msg, if (lockSecs > 0) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
        onDismiss()
    }
    fun passed() {
        GateGuard.recordSuccess(ctx)
        onSuccess()
    }

    when (stage) {
        GateStage.PHONE -> {
            // The phone shows its own prompt; this screen draws nothing while it is up.
            LaunchedEffect(Unit) {
                val activity = PhoneLock.activityOf(ctx)
                if (activity == null) {
                    if (lockMs > 0) {
                        Toast.makeText(ctx, ctx.getString(R.string.gate_still_locked, waitText(ctx, lockMs / 1000)), Toast.LENGTH_LONG).show()
                        onDismiss()
                    } else {
                        stage = GateStage.CHOICE
                    }
                    return@LaunchedEffect
                }
                PhoneLock.prompt(activity) { ok, error ->
                    when {
                        ok -> passed()
                        // PIN / maths are locked out for now: only the phone lock was possible, so close.
                        lockMs > 0 -> {
                            Toast.makeText(ctx, error ?: ctx.getString(R.string.gate_still_locked, waitText(ctx, lockMs / 1000)), Toast.LENGTH_LONG).show()
                            onDismiss()
                        }
                        else -> {
                            if (error != null) Toast.makeText(ctx, error, Toast.LENGTH_LONG).show()
                            stage = GateStage.CHOICE
                        }
                    }
                }
            }
        }

        GateStage.CHOICE -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = { AppLogo(Modifier.size(56.dp)) },
            title = { Text(stringResource(R.string.gate_title)) },
            text = {
                Column {
                    for (method in GateRules.methods(phoneOn, hasPin)) {
                        when (method) {
                            GateMethod.PHONE -> TextButton(onClick = { stage = GateStage.PHONE }) { Text(stringResource(R.string.gate_choose_phone)) }
                            GateMethod.PIN -> TextButton(onClick = { stage = GateStage.PIN }) { Text(stringResource(R.string.gate_choose_pin)) }
                            GateMethod.MATH -> TextButton(onClick = { stage = GateStage.MATH }) { Text(stringResource(R.string.gate_choose_math)) }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
        )

        GateStage.PIN -> {
            var pin by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.gate_pin_title)) },
                text = {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                        label = { Text(stringResource(R.string.gate_pin_hint)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                },
                confirmButton = {
                    TextButton(onClick = { if (PinStore.verify(ctx, pin.trim())) passed() else failed() }) {
                        Text(stringResource(R.string.action_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { stage = GateStage.MATH }) { Text(stringResource(R.string.gate_use_math)) }
                }
            )
        }

        GateStage.MATH -> {
            var challenge by remember { mutableStateOf(GateRules.mathChallenge()) }
            var answer by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.gate_math_title)) },
                text = {
                    Column {
                        // The sum is always written left-to-right (also in Arabic), so "14 − 6" is never shown back to front.
                        Text(
                            stringResource(R.string.gate_math_question, "\u2066" + challenge.first + "\u2069"),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = answer,
                            onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) answer = it },
                            label = { Text(stringResource(R.string.gate_answer_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        TextButton(onClick = { challenge = GateRules.mathChallenge(); answer = "" }) {
                            Text(stringResource(R.string.gate_new_question))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { if (answer.trim() == challenge.second.toString()) passed() else failed() }) {
                        Text(stringResource(R.string.action_confirm))
                    }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
            )
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Settings
// ═════════════════════════════════════════════════════════════════════════════
/** The pages behind the Settings menu. */
enum class SettingsPage(val icon: String, val titleRes: Int) {
    TIME("⏱", R.string.settings_page_time),
    HOME("🏠", R.string.settings_page_home),
    QUIZ("🧩", R.string.settings_page_quiz),
    DRIVE("☁️", R.string.settings_page_drive),
    SECURITY("🔐", R.string.settings_page_security),
    APP("🛠", R.string.settings_page_app)
}

/**
 * [page] is null on the menu. All values live here, so moving between pages keeps unsaved changes, and one Save
 * button stores everything.
 */
@Composable
fun SettingsDialog(
    page: SettingsPage?,
    onPage: (SettingsPage?) -> Unit,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    onPin: () -> Unit,
    onClearStorage: () -> Unit,
    onDashboard: () -> Unit,
    onQuizEditor: () -> Unit,
    onUpdates: () -> Unit,
    drive: DriveUi
) {
    val ctx = LocalContext.current
    val st = AppGraph.settings

    fun limitText(v: Int) = if (v == 0) "" else v.toString()

    var limit by remember { mutableStateOf(st.getOr(Keys.TIME_LIMIT_MINS, 30).toString()) }
    var bedStart by remember { mutableStateOf(st.getOr(Keys.BEDTIME_START, "20:00")) }
    var bedEnd by remember { mutableStateOf(st.getOr(Keys.BEDTIME_END, "07:00")) }
    var yt by remember { mutableStateOf(limitText(st.getOr(Keys.catLimit(Policy.CAT_YOUTUBE), 0))) }
    var vid by remember { mutableStateOf(limitText(st.getOr(Keys.catLimit(Policy.CAT_VIDEOS), 0))) }
    var img by remember { mutableStateOf(limitText(st.getOr(Keys.catLimit(Policy.CAT_IMAGES), 0))) }
    var syncTime by remember { mutableStateOf(st.getOr(Keys.SYNC_TIME, "06:00")) }
    var wifiOnly by remember { mutableStateOf(st.getOr(Keys.SYNC_WIFI_ONLY, false)) }
    var voice by remember { mutableStateOf(st.getOr(Keys.VOICE_OVER, true)) }
    var autoplay by remember { mutableStateOf(st.getOr(Keys.AUTOPLAY_NEXT, false)) }
    var shuffle by remember { mutableStateOf(st.getOr(Keys.SHUFFLE_OFFLINE, true)) }
    var picker by remember { mutableStateOf(st.getOr(Keys.VIDEO_PICKER, true)) }
    var cardYoutube by remember { mutableStateOf(st.getOr(Keys.CARD_YOUTUBE, false)) }
    var cardVideos by remember { mutableStateOf(st.getOr(Keys.CARD_VIDEOS, true)) }
    var cardImages by remember { mutableStateOf(st.getOr(Keys.CARD_IMAGES, true)) }
    var phoneLock by remember { mutableStateOf(st.getOr(Keys.PHONE_LOCK, true)) }
    var phoneBioOnly by remember { mutableStateOf(st.getOr(Keys.PHONE_LOCK_BIO_ONLY, false)) }
    val phoneAvailable = remember { PhoneLock.isAvailable(ctx, false) }
    val phoneBioAvailable = remember { PhoneLock.isAvailable(ctx, true) }

    var driveAccount by remember { mutableStateOf(DriveAuth.accountEmail()) }
    var driveStatus by remember { mutableStateOf("") }
    var driveBusy by remember { mutableStateOf(false) }

    var weekendOn by remember { mutableStateOf(st.getOr(Keys.WEEKEND_ENABLED, false)) }
    var wLimit by remember { mutableStateOf(st.getOr(Keys.WEEKEND_LIMIT, 60).toString()) }
    var wBedStart by remember { mutableStateOf(st.getOr(Keys.WEEKEND_BED_START, "22:00")) }
    var wBedEnd by remember { mutableStateOf(st.getOr(Keys.WEEKEND_BED_END, "09:00")) }
    var wDays by remember { mutableStateOf(Schedule.parseDays(st.getOr(Keys.WEEKEND_DAYS, ""))) }
    var remoteOn by remember { mutableStateOf(st.getOr(Keys.REMOTE_ENABLED, false)) }
    var quizOn by remember { mutableStateOf(st.getOr(Keys.QUIZ_ENABLED, true)) }
    var quizLang by remember { mutableStateOf(QuizLang.fromCode(st[Keys.QUIZ_LANG])) }
    var quizSoundOnly by remember { mutableStateOf(st.getOr(Keys.QUIZ_SOUND_ONLY, true)) }
    var quizLevel by remember { mutableStateOf(QuizLevel.fromCode(st[Keys.QUIZ_LEVEL])) }
    var quizRounds by remember { mutableStateOf(RoundLimit.sanitize(st.getOr(Keys.QUIZ_ROUNDS_LIMIT, 0))) }
    var celebration by remember { mutableStateOf(CelebrationStore.load()) }
    val celebrationAudio = remember { QuizAudio(ctx) }                // for the Test buttons
    DisposableEffect(Unit) { onDispose { celebrationAudio.release() } }
    var quizPhonics by remember { mutableStateOf(st.getOr(Keys.QUIZ_PHONICS, false)) }
    var matchOn by remember { mutableStateOf(st.getOr(Keys.MATCH_ENABLED, true)) }
    var connectOn by remember { mutableStateOf(st.getOr(Keys.CONNECT_ENABLED, true)) }
    var quizDecks by remember { mutableStateOf(QuizDecks.parse(st[Keys.QUIZ_DECKS])) }

    fun save() {
        val result = SettingsForm.validate(SettingsInput(
            limitMins = limit, bedtimeStart = bedStart, bedtimeEnd = bedEnd,
            youtubeLimit = yt, videosLimit = vid, imagesLimit = img, syncTime = syncTime,
            weekendEnabled = weekendOn, weekendLimit = wLimit, weekendBedStart = wBedStart,
            weekendBedEnd = wBedEnd, weekendDays = wDays
        ))
        when (result) {
            is FormResult.Error -> {
                val msg = when (result.error) {
                    FormError.LIMIT     -> R.string.err_limit
                    FormError.SYNC_TIME -> R.string.err_sync_time
                    FormError.BEDTIME   -> R.string.err_bedtime
                    FormError.WEEKEND_LIMIT   -> R.string.err_weekend_limit
                    FormError.WEEKEND_BEDTIME -> R.string.err_weekend_bedtime
                    FormError.WEEKEND_DAYS    -> R.string.err_weekend_days
                }
                Toast.makeText(ctx, ctx.getString(msg), Toast.LENGTH_SHORT).show()
                // show the page that holds the value to correct
                onPage(if (result.error == FormError.SYNC_TIME) SettingsPage.DRIVE else SettingsPage.TIME)
            }
            is FormResult.Ok -> {
                val v = result.settings
                st.edit { p ->
                    p[Keys.TIME_LIMIT_MINS] = v.limitMins
                    p[Keys.SYNC_WIFI_ONLY] = wifiOnly
                    p[Keys.VOICE_OVER] = voice
                    p[Keys.BEDTIME_START] = v.bedtimeStart
                    p[Keys.BEDTIME_END] = v.bedtimeEnd
                    p[Keys.catLimit(Policy.CAT_YOUTUBE)] = v.youtubeLimit
                    p[Keys.catLimit(Policy.CAT_VIDEOS)] = v.videosLimit
                    p[Keys.catLimit(Policy.CAT_IMAGES)] = v.imagesLimit
                    p[Keys.SYNC_TIME] = v.syncTime
                    p[Keys.AUTOPLAY_NEXT] = autoplay
                    p[Keys.SHUFFLE_OFFLINE] = shuffle
                    p[Keys.VIDEO_PICKER] = picker
                    p[Keys.CARD_YOUTUBE] = cardYoutube
                    p[Keys.CARD_VIDEOS] = cardVideos
                    p[Keys.CARD_IMAGES] = cardImages
                    p[Keys.PHONE_LOCK] = phoneLock
                    p[Keys.PHONE_LOCK_BIO_ONLY] = phoneBioOnly
                    p[Keys.WEEKEND_ENABLED] = v.weekendEnabled
                    p[Keys.WEEKEND_LIMIT] = v.weekendLimit
                    p[Keys.WEEKEND_BED_START] = v.weekendBedStart
                    p[Keys.WEEKEND_BED_END] = v.weekendBedEnd
                    p[Keys.WEEKEND_DAYS] = Schedule.formatDays(v.weekendDays)
                    p[Keys.REMOTE_ENABLED] = remoteOn
                    p[Keys.QUIZ_ENABLED] = quizOn
                    p[Keys.QUIZ_LANG] = quizLang.code
                    p[Keys.QUIZ_SOUND_ONLY] = quizSoundOnly
                    p[Keys.QUIZ_LEVEL] = quizLevel.code
                    p[Keys.QUIZ_ROUNDS_LIMIT] = quizRounds
                    p[Keys.QUIZ_PHONICS] = quizPhonics
                    p[Keys.MATCH_ENABLED] = matchOn
                    p[Keys.CONNECT_ENABLED] = connectOn
                    p[Keys.QUIZ_DECKS] = QuizDecks.format(quizDecks)
                    CelebrationStore.write(p, celebration)
                }
                SyncWorker.scheduleDaily(ctx, replace = true)   // re-anchor the schedule to the new time
                Toast.makeText(ctx, ctx.getString(R.string.settings_saved), Toast.LENGTH_SHORT).show()
                onSaved()
            }
        }
    }

    Dialog(
        // Back (or a tap outside) on a page returns to the menu first.
        onDismissRequest = { if (page != null) onPage(null) else onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(0.94f).heightIn(max = 640.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (page == null) {
                        AppLogo(Modifier.size(36.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.settings_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    } else {
                        TextButton(onClick = { onPage(null) }) { Text(stringResource(R.string.action_back)) }
                        Text(
                            page.icon + "  " + stringResource(page.titleRes),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                val scroll = remember(page) { ScrollState(0) }       // every page starts at its top
                Column(Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
                    when (page) {
                        null -> {
                            for (item in SettingsPage.values()) {
                                val summary = when (item) {
                                    SettingsPage.TIME -> stringResource(
                                        R.string.settings_sum_time, limit, "\u2066$bedStart–$bedEnd\u2069"
                                    )
                                    SettingsPage.HOME -> stringResource(R.string.settings_sum_home)
                                    SettingsPage.QUIZ -> stringResource(R.string.settings_sum_quiz)
                                    SettingsPage.DRIVE -> driveAccount.ifBlank { stringResource(R.string.drive_not_signed_in) }
                                    SettingsPage.SECURITY -> stringResource(R.string.settings_sum_security)
                                    SettingsPage.APP -> stringResource(R.string.settings_sum_app)
                                }
                                MenuRow(item.icon, stringResource(item.titleRes), summary) { onPage(item) }
                            }
                            MenuRow("📊", stringResource(R.string.settings_page_dashboard), stringResource(R.string.settings_sum_dashboard), onDashboard)
                        }

                        SettingsPage.TIME -> {
                        SectionTitle(R.string.settings_limit_label)
                        Field(limit, { limit = it }, R.string.settings_limit_hint, numeric = true)
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (m in LIMIT_PRESETS) {
                                FilterChip(
                                    selected = limit == m.toString(),
                                    onClick = { limit = m.toString() },
                                    label = { Text(stringResource(R.string.chip_minutes, m)) }
                                )
                            }
                        }

                        SectionTitle(R.string.settings_bed_start)
                        Field(bedStart, { bedStart = it }, R.string.settings_time_hint)
                        SectionTitle(R.string.settings_bed_end)
                        Field(bedEnd, { bedEnd = it }, R.string.settings_time_hint)

                        SectionTitle(R.string.settings_cat_label)
                        Field(yt, { yt = it }, R.string.settings_limit_youtube, numeric = true)
                        Spacer(Modifier.height(8.dp))
                        Field(vid, { vid = it }, R.string.settings_limit_videos, numeric = true)
                        Spacer(Modifier.height(8.dp))
                        Field(img, { img = it }, R.string.settings_limit_images, numeric = true)
                        SectionTitle(R.string.settings_weekend_title)
                        CheckRow(weekendOn, { weekendOn = it }, R.string.settings_weekend_enable)
                        if (weekendOn) {
                            SectionTitle(R.string.settings_weekend_days)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                java.time.DayOfWeek.values().forEach { day ->
                                    FilterChip(
                                        selected = day in wDays,
                                        onClick = { wDays = if (day in wDays) wDays - day else wDays + day },
                                        label = { Text(day.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Field(wLimit, { wLimit = it }, R.string.settings_weekend_limit, numeric = true)
                            Spacer(Modifier.height(8.dp))
                            Field(wBedStart, { wBedStart = it }, R.string.settings_weekend_bed_start)
                            Spacer(Modifier.height(8.dp))
                            Field(wBedEnd, { wBedEnd = it }, R.string.settings_weekend_bed_end)
                        }
                        }

                        SettingsPage.HOME -> {
                            SectionTitle(R.string.settings_cards_title)
                            SwitchRow(cardYoutube, { cardYoutube = it }, R.string.mode_youtube)
                            SwitchRow(cardVideos, { cardVideos = it }, R.string.mode_offline)
                            SwitchRow(cardImages, { cardImages = it }, R.string.mode_images)
                            SwitchRow(quizOn, { quizOn = it }, R.string.mode_quiz)
                            SwitchRow(matchOn, { matchOn = it }, R.string.mode_match)
                            SwitchRow(connectOn, { connectOn = it }, R.string.mode_connect)

                            SectionTitle(R.string.settings_videos_title)
                            SwitchRow(shuffle, { shuffle = it }, R.string.settings_shuffle)
                            SwitchRow(picker, { picker = it }, R.string.settings_picker)
                            SwitchRow(autoplay, { autoplay = it }, R.string.settings_autoplay)

                            SectionTitle(R.string.settings_pictures_title)
                            SwitchRow(voice, { voice = it }, R.string.settings_voice)
                        }

                        SettingsPage.QUIZ -> {
                        SectionTitle(R.string.settings_quiz_label)
                        CheckRow(quizSoundOnly, { quizSoundOnly = it }, R.string.settings_quiz_sound_only)
                        CheckRow(quizPhonics, { quizPhonics = it }, R.string.settings_quiz_phonics)
                        SectionTitle(R.string.settings_quiz_language)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = quizLang == QuizLang.AR,
                                onClick = { quizLang = QuizLang.AR },
                                label = { Text(stringResource(R.string.lang_arabic)) }
                            )
                            FilterChip(
                                selected = quizLang == QuizLang.EN,
                                onClick = { quizLang = QuizLang.EN },
                                label = { Text(stringResource(R.string.lang_english)) }
                            )
                        }
                        SectionTitle(R.string.settings_quiz_level)
                        for ((level, label) in listOf(
                            QuizLevel.BABY to R.string.level_baby,
                            QuizLevel.TODDLER to R.string.level_toddler,
                            QuizLevel.OLDER to R.string.level_older
                        )) {
                            Row(
                                Modifier.fillMaxWidth().clickable { quizLevel = level },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = quizLevel == level, onClick = { quizLevel = level })
                                Text(stringResource(label), modifier = Modifier.weight(1f))
                            }
                        }
                        SectionTitle(R.string.settings_quiz_rounds)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (n in RoundLimit.CHOICES) {
                                FilterChip(
                                    selected = quizRounds == n,
                                    onClick = { quizRounds = n },
                                    label = { Text(if (n == 0) stringResource(R.string.settings_quiz_rounds_none) else n.toString()) }
                                )
                            }
                        }
                        CelebrationSection(
                            config = celebration,
                            onChange = { celebration = it },
                            lang = quizLang,
                            praise = remember { QuizRepository.praise() },
                            onHear = { id ->
                                val shown = if (celebration.useName) CelebrationSettings.cleanName(celebration.name) else ""
                                val style = celebration.style.clamped()
                                celebrationAudio.play(listOf(
                                    AudioStep.Tts(CelebrationPhrases.text(quizLang, id, shown, celebration.diacritics, celebration.gender), quizLang, style.pitch, style.rate)
                                ))
                            },
                            ttsAvailable = celebrationAudio.isTtsAvailable(quizLang),
                            onOpenVoiceSettings = { openVoiceSettings(ctx) },
                            onTest = { event ->
                                // plays what the form shows right now, even before it is saved
                                celebrationAudio.play(
                                    CelebrationPlan.build(
                                        celebration, event, quizLang,
                                        QuizRepository.praise().clipsFor(event.praiseEvent), null, null
                                    ).steps
                                )
                            }
                        )
                        SectionTitle(R.string.settings_quiz_decks)
                        for ((deck, label) in listOf(
                            DeckId.AR_LETTERS to R.string.deck_arletters,
                            DeckId.EN_LETTERS to R.string.deck_enletters,
                            DeckId.NUMBERS to R.string.deck_numbers,
                            DeckId.COUNTING to R.string.deck_counting
                        )) {
                            CheckRow(
                                checked = deck in quizDecks,
                                onChange = { on -> quizDecks = if (on) quizDecks + deck else quizDecks - deck },
                                labelRes = label
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onQuizEditor, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.settings_quiz_edit))
                        }
                        }

                        SettingsPage.DRIVE -> {
                            SyncStatusCard()
                        SectionTitle(R.string.settings_drive_label)
                        Text(
                            if (driveAccount.isBlank()) stringResource(R.string.drive_not_signed_in)
                            else stringResource(R.string.drive_account, driveAccount),
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        if (driveAccount.isBlank()) {
                            Button(
                                enabled = !driveBusy,
                                onClick = {
                                    driveBusy = true
                                    drive.driveSignIn { msg ->
                                        driveBusy = false
                                        driveAccount = DriveAuth.accountEmail()
                                        driveStatus = msg
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.drive_sign_in)) }
                        } else {
                            OutlinedButton(
                                enabled = !driveBusy,
                                onClick = {
                                    driveBusy = true
                                    driveStatus = ctx.getString(R.string.drive_working)
                                    drive.driveCheck(false) { msg -> driveBusy = false; driveStatus = msg }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.drive_check)) }
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                enabled = !driveBusy,
                                onClick = {
                                    driveBusy = true
                                    driveStatus = ctx.getString(R.string.drive_working)
                                    drive.driveCheck(true) { msg -> driveBusy = false; driveStatus = msg }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.drive_create)) }
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                enabled = !driveBusy,
                                onClick = {
                                    drive.driveSignOut {
                                        driveAccount = ""
                                        driveStatus = ctx.getString(R.string.drive_signed_out_msg)
                                    }
                                }
                            ) { Text(stringResource(R.string.drive_sign_out)) }
                        }
                        if (driveStatus.isNotBlank()) {
                            Text(driveStatus, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                        Text(
                            stringResource(R.string.drive_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        RemovedFoldersSection()
                        SectionTitle(R.string.settings_sync_time)
                        Field(syncTime, { syncTime = it }, R.string.settings_time_hint)
                            SwitchRow(wifiOnly, { wifiOnly = it }, R.string.settings_wifi_only)
                        SectionTitle(R.string.settings_remote_label)
                        CheckRow(remoteOn, { remoteOn = it }, R.string.settings_remote_enable)
                        val remoteTs = st.getOr(Keys.REMOTE_LAST_TS, 0L)
                        val remoteText = when {
                            remoteTs == 0L -> stringResource(R.string.settings_remote_none)
                            else -> {
                                val whenText = java.text.DateFormat.getDateTimeInstance(
                                    java.text.DateFormat.SHORT, java.text.DateFormat.SHORT
                                ).format(java.util.Date(remoteTs))
                                if (st.getOr(Keys.REMOTE_LAST_OK, false)) stringResource(R.string.settings_remote_ok, whenText)
                                else stringResource(R.string.settings_remote_bad, whenText)
                            }
                        }
                        Text(remoteText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }

                        SettingsPage.SECURITY -> {
                        SectionTitle(R.string.settings_phone_label)
                        CheckRow(phoneLock, { phoneLock = it }, R.string.settings_phone_use)
                        if (phoneLock) CheckRow(phoneBioOnly, { phoneBioOnly = it }, R.string.settings_phone_bio_only)
                        val phoneHint = when {
                            !phoneAvailable -> R.string.settings_phone_unavailable
                            phoneLock && phoneBioOnly && !phoneBioAvailable -> R.string.settings_phone_no_bio
                            else -> null
                        }
                        if (phoneHint != null) {
                            Text(
                                stringResource(phoneHint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        SectionTitle(R.string.settings_pin_label)
                        OutlinedButton(onClick = onPin, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(if (PinStore.hasPin(ctx)) R.string.settings_pin_change else R.string.settings_pin_set))
                        }
                        }

                        SettingsPage.APP -> {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onUpdates, modifier = Modifier.fillMaxWidth()) {
                                Text("⬇️  " + stringResource(R.string.updates_title))
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onClearStorage, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.settings_clear_storage))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                    Button(onClick = ::save) { Text(stringResource(R.string.action_save)) }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(icon: String, title: String, summary: String, onClick: () -> Unit) {
    val chevron = if (LocalLayoutDirection.current == LayoutDirection.Rtl) "‹" else "›"
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Row(
            Modifier.clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 22.sp, modifier = Modifier.clearAndSetSemantics { })
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(summary, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Text(chevron, fontSize = 24.sp, modifier = Modifier.clearAndSetSemantics { })
        }
    }
}

@Composable
private fun SwitchRow(checked: Boolean, onChange: (Boolean) -> Unit, labelRes: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(labelRes), modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SectionTitle(res: Int) {
    Text(
        stringResource(res),
        color = MaterialTheme.colorScheme.primary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, labelRes: Int, numeric: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(labelRes)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text)
    )
}

@Composable
private fun CheckRow(checked: Boolean, onChange: (Boolean) -> Unit, labelRes: Int) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(stringResource(labelRes), modifier = Modifier.weight(1f))
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// PIN management
// ═════════════════════════════════════════════════════════════════════════════
@Composable
fun PinMenuDialog(onDismiss: () -> Unit, onCreate: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pin_menu_title)) },
        text = {
            Column {
                TextButton(onClick = onCreate) { Text(stringResource(R.string.pin_set_new)) }
                if (PinStore.hasPin(ctx)) {
                    TextButton(onClick = {
                        PinStore.removePin(ctx)
                        Toast.makeText(ctx, ctx.getString(R.string.pin_removed), Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }) { Text(stringResource(R.string.pin_remove)) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
fun PinCreateDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pin_create_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = pin1, onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin1 = it },
                    label = { Text(stringResource(R.string.pin_new_hint)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin2, onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin2 = it },
                    label = { Text(stringResource(R.string.pin_confirm_hint)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pin1.length != 4 || !pin1.all(Char::isDigit) ->
                        Toast.makeText(ctx, ctx.getString(R.string.pin_err_digits), Toast.LENGTH_SHORT).show()
                    pin1 != pin2 ->
                        Toast.makeText(ctx, ctx.getString(R.string.pin_err_match), Toast.LENGTH_SHORT).show()
                    else -> {
                        PinStore.setPin(ctx, pin1)
                        Toast.makeText(ctx, ctx.getString(R.string.pin_saved), Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                }
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
fun ClearStorageDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.clear_title)) },
        text = { Text(stringResource(R.string.clear_message)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_clear)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

// ═════════════════════════════════════════════════════════════════════════════
// Images: category picker
// ═════════════════════════════════════════════════════════════════════════════
@Composable
fun CategoryPickerDialog(onPick: (displayName: String, syncCategory: String) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    // the four built-in categories and every folder the parent added in Drive, alphabetical with Other last, with picture counts
    val rows = remember { ImageCategoryStore.rows(ctx) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.picker_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                rows.forEach { row ->
                    TextButton(onClick = { onPick(row.name, row.id) }, enabled = row.count > 0, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.picker_row, row.name, row.count), fontSize = 17.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
