package com.example.familysafetube.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familysafetube.CelebrationConfig
import com.example.familysafetube.CelebrationEffect
import com.example.familysafetube.CelebrationEvent
import com.example.familysafetube.CelebrationPhrases
import com.example.familysafetube.CelebrationSettings
import com.example.familysafetube.ChildGender
import com.example.familysafetube.PhraseId
import com.example.familysafetube.PraiseSet
import com.example.familysafetube.QuizLang
import com.example.familysafetube.R
import com.example.familysafetube.VoiceSource
import com.example.familysafetube.VoiceStyle
import java.util.Locale

/**
 * Settings > Celebration: when it plays (after a right answer / at the end of a round), the sound effect, whose voice
 * (the parent's recordings or the phone, with the child's name if wanted), which phrases, the voice style (pitch and
 * speed), which recording to use, and Test buttons. It only edits a [CelebrationConfig]; the Settings page stores it.
 */
@Composable
fun CelebrationSection(
    config: CelebrationConfig,
    onChange: (CelebrationConfig) -> Unit,
    lang: QuizLang,
    praise: PraiseSet,
    onTest: (CelebrationEvent) -> Unit,
    /** Say one phrase now, exactly as the form shows it (to check the pronunciation). */
    onHear: (PhraseId) -> Unit,
    /** False when the phone has no text-to-speech voice for [lang]. */
    ttsAvailable: Boolean,
    onOpenVoiceSettings: () -> Unit
) {
    SettingsGroup(stringResource(R.string.celeb_child)) {
        OutlinedTextField(
            value = config.name,
            // typing a name switches "say the name" on, clearing it switches it off
            onValueChange = {
                val name = it.take(CelebrationSettings.NAME_MAX)
                onChange(config.copy(name = name, useName = if (config.name.isBlank() != name.isBlank()) name.isNotBlank() else config.useName))
            },
            singleLine = true,
            label = { Text(stringResource(R.string.celeb_name_label)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )
        if (lang == QuizLang.AR) Hint(stringResource(R.string.celeb_name_hint))
        ToggleRow(stringResource(R.string.celeb_use_name), config.useName) { onChange(config.copy(useName = it)) }
        if (lang == QuizLang.AR) {
            ChoiceRow(
                ChildGender.values().map { it to stringResource(if (it == ChildGender.BOY) R.string.celeb_gender_boy else R.string.celeb_gender_girl) },
                config.gender, stringResource(R.string.celeb_gender)
            ) { onChange(config.copy(gender = it)) }
        }
    }

    SettingsGroup(stringResource(R.string.celeb_title)) {
        ToggleRow(stringResource(R.string.celeb_on_answer), config.onAnswer) { onChange(config.copy(onAnswer = it)) }
        ToggleRow(stringResource(R.string.celeb_on_round), config.onRound) { onChange(config.copy(onRound = it)) }
        ChoiceRow(CelebrationEffect.values().map { it to stringResource(effectLabel(it)) }, config.effect, stringResource(R.string.celeb_sound)) {
            onChange(config.copy(effect = it))
        }
        ChoiceRow(VoiceSource.values().map { it to stringResource(voiceLabel(it)) }, config.voice, stringResource(R.string.celeb_voice)) {
            onChange(config.copy(voice = it))
        }
        if (config.voice != VoiceSource.OFF && !ttsAvailable) {
            Text(
                stringResource(R.string.celeb_no_voice), color = MaterialTheme.colorScheme.error, fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            TextButton(onClick = onOpenVoiceSettings, modifier = Modifier.padding(horizontal = 8.dp)) { Text(stringResource(R.string.celeb_open_voice_settings)) }
        }
        if (config.voice == VoiceSource.RECORDINGS) RecordingChoices(config, onChange, praise)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            OutlinedButton(onClick = { onTest(CelebrationEvent.ANSWER) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.celeb_test_answer), fontSize = 13.sp)
            }
            OutlinedButton(onClick = { onTest(CelebrationEvent.ROUND) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.celeb_test_round), fontSize = 13.sp)
            }
        }
    }

    if (config.voice != VoiceSource.OFF) {
        SettingsGroup(stringResource(R.string.celeb_phrases)) {
            val shownName = if (config.useName) CelebrationSettings.cleanName(config.name) else ""
            for (id in PhraseId.values()) PhraseRow(
                // exactly what the phone will say
                CelebrationPhrases.text(lang, id, shownName, config.diacritics, config.gender), id in config.phrases,
                onChange = { on -> onChange(config.copy(phrases = CelebrationSettings.withPhrase(config.phrases, id, on))) },
                onHear = { onHear(id) }
            )
            if (lang == QuizLang.AR) {
                ToggleRow(stringResource(R.string.celeb_diacritics), config.diacritics, stringResource(R.string.celeb_diacritics_hint)) { onChange(config.copy(diacritics = it)) }
            }
        }
        SettingsGroup(stringResource(R.string.celeb_style)) {
            ChoiceRow(VoiceStyle.PRESETS.map { it to stringResource(styleLabel(it)) }, VoiceStyle.presetOf(config.style)) { preset ->
                if (preset != null) onChange(config.copy(style = preset))
            }
            SliderRow(R.string.celeb_pitch, config.style.pitch, VoiceStyle.PITCH_MIN..VoiceStyle.PITCH_MAX) {
                onChange(config.copy(style = config.style.copy(pitch = it)))
            }
            SliderRow(R.string.celeb_speed, config.style.rate, VoiceStyle.RATE_MIN..VoiceStyle.RATE_MAX) {
                onChange(config.copy(style = config.style.copy(rate = it)))
            }
        }
    }
}

/** Which of the parent's recordings to play at each moment. */
@Composable
private fun RecordingChoices(config: CelebrationConfig, onChange: (CelebrationConfig) -> Unit, praise: PraiseSet) {
    if (CelebrationEvent.values().none { praise.clipsFor(it.praiseEvent).isNotEmpty() }) {
        Hint(stringResource(R.string.celeb_recordings_hint))
        return
    }
    for (event in CelebrationEvent.values()) {
        val clips = praise.clipsFor(event.praiseEvent)
        if (clips.isEmpty()) continue
        val names = clips.mapIndexed { index, file -> file to stringResource(R.string.praise_clip, index + 1) }
        ChoiceRow(
            listOf("" to stringResource(R.string.celeb_clip_random)) + names,
            config.clipFor(event).takeIf { it in clips }.orEmpty(),            // none picked, or the picked one was deleted
            stringResource(if (event == CelebrationEvent.ANSWER) R.string.celeb_recording_answer else R.string.celeb_recording_round)
        ) { file -> onChange(config.withClip(event, file)) }
    }
}

@Composable
private fun PhraseRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit, onHear: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange).padding(vertical = 8.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = null)
            Text(text, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        }
        TextButton(onClick = onHear) { Text("▶ " + stringResource(R.string.celeb_hear), fontSize = 13.sp) }
    }
}

private fun effectLabel(e: CelebrationEffect): Int = when (e) {
    CelebrationEffect.CHEER -> R.string.celeb_effect_cheer
    CelebrationEffect.FANFARE -> R.string.celeb_effect_fanfare
    CelebrationEffect.APPLAUSE -> R.string.celeb_effect_applause
    CelebrationEffect.SPARKLE -> R.string.celeb_effect_sparkle
    CelebrationEffect.NONE -> R.string.celeb_effect_none
}

private fun voiceLabel(v: VoiceSource): Int = when (v) {
    VoiceSource.RECORDINGS -> R.string.celeb_voice_recordings
    VoiceSource.PHONE -> R.string.celeb_voice_phone
    VoiceSource.OFF -> R.string.celeb_voice_off
}

private fun styleLabel(s: VoiceStyle): Int = when (s) {
    VoiceStyle.PLAYFUL -> R.string.celeb_style_playful
    VoiceStyle.GENTLE -> R.string.celeb_style_gentle
    VoiceStyle.EXCITED -> R.string.celeb_style_excited
    else -> R.string.celeb_style_normal
}

@Composable
private fun SliderRow(labelRes: Int, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(stringResource(labelRes) + ": " + ltr(String.format(Locale.ROOT, "%.2f", value)), fontSize = 14.sp)
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}
