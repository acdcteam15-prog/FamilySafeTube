package com.example.familysafetube

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** Minimal read/write contract the rest of the app depends on (lets tests use an in-memory fake). */
interface PrefsStore {
    fun snapshot(): Preferences
    /** Applies [block] to the current values immediately (in memory) and persists it in order. */
    fun edit(block: (MutablePreferences) -> Unit)
}

operator fun <T> PrefsStore.get(key: Preferences.Key<T>): T? = snapshot()[key]
fun <T> PrefsStore.getOr(key: Preferences.Key<T>, default: T): T = snapshot()[key] ?: default

/** Every persisted setting. Types match what the old SharedPreferences stored, so migration is lossless. */
object Keys {
    val TIME_LIMIT_MINS   = intPreferencesKey("time_limit_mins")
    val BEDTIME_START     = stringPreferencesKey("bedtime_start")
    val BEDTIME_END       = stringPreferencesKey("bedtime_end")
    fun catLimit(category: String) = intPreferencesKey("cat_limit_$category")
    val BEDTIME_ENABLED   = booleanPreferencesKey("bedtime_enabled")         // default on; off = no bedtime lock
    val MAX_VOLUME        = intPreferencesKey("max_volume_percent")          // loudest the app may play, 100 = no limit
    val SYNC_WIFI_ONLY    = booleanPreferencesKey("sync_wifi_only")
    val SYNC_TIME         = stringPreferencesKey("scheduled_sync_time")
    val VOICE_OVER        = booleanPreferencesKey("enable_voice_over")
    val AUTOPLAY_NEXT     = booleanPreferencesKey("autoplay_next_video")
    // Offline videos
    val SHUFFLE_OFFLINE   = booleanPreferencesKey("shuffle_offline_videos")  // default on
    val VIDEO_PICKER      = booleanPreferencesKey("offline_video_picker")    // thumbnails before playing, default on

    // Home screen cards (quiz and matching use QUIZ_ENABLED / MATCH_ENABLED)
    val CARD_YOUTUBE      = booleanPreferencesKey("home_card_youtube")       // default hidden
    val CARD_VIDEOS       = booleanPreferencesKey("home_card_videos")        // default shown
    val CARD_IMAGES       = booleanPreferencesKey("home_card_images")        // default shown

    // Result of the last sync (shown in Settings)
    val SYNC_LAST_TS      = longPreferencesKey("sync_last_ts")
    val SYNC_LAST_OK      = booleanPreferencesKey("sync_last_ok")
    val SYNC_LAST_NEW     = intPreferencesKey("sync_last_new")
    val SYNC_LAST_REMOVED = intPreferencesKey("sync_last_removed")
    val SYNC_LAST_FAILED  = intPreferencesKey("sync_last_failed")

    val BATTERY_PROMPTED  = booleanPreferencesKey("battery_prompt_shown")

    // Weekend schedule
    val WEEKEND_ENABLED   = booleanPreferencesKey("weekend_enabled")
    val WEEKEND_DAYS      = stringPreferencesKey("weekend_days")            // e.g. "SAT,SUN"
    val WEEKEND_LIMIT     = intPreferencesKey("weekend_time_limit_mins")
    val WEEKEND_BED_START = stringPreferencesKey("weekend_bedtime_start")
    val WEEKEND_BED_END   = stringPreferencesKey("weekend_bedtime_end")

    // Google account used for Drive (empty = signed out)
    val DRIVE_ACCOUNT     = stringPreferencesKey("drive_account")

    // Remote settings from Drive (settings.json)
    val REMOTE_ENABLED    = booleanPreferencesKey("remote_settings_enabled")
    val REMOTE_LAST_OK    = booleanPreferencesKey("remote_last_ok")
    val REMOTE_LAST_TS    = longPreferencesKey("remote_last_ts")
    val BONUS_APPLIED_ID  = stringPreferencesKey("bonus_applied_id")

    // Quiz
    val QUIZ_ENABLED      = booleanPreferencesKey("quiz_enabled")
    val QUIZ_LANG         = stringPreferencesKey("quiz_language")          // "ar" | "en"
    val QUIZ_SOUND_ONLY   = booleanPreferencesKey("quiz_sound_only")        // include hear-the-animal questions
    val QUIZ_LEVEL        = stringPreferencesKey("quiz_level")             // baby | toddler | older
    val QUIZ_PHONICS      = booleanPreferencesKey("quiz_phonics")          // include letter <-> word questions
    val MATCH_ENABLED     = booleanPreferencesKey("match_enabled")         // show the matching game
    val CONNECT_ENABLED   = booleanPreferencesKey("connect_enabled")       // show the Connect quiz
    val PLAY_ENABLED      = booleanPreferencesKey("play_enabled")          // show the Thinking games
    val QUIZ_STICKERS_JSON = stringPreferencesKey("quiz_stickers_json")    // collected sticker ids, in order
    // Celebration voice (Settings > Celebration)
    val CELEB_ON_ANSWER   = booleanPreferencesKey("celeb_on_answer")       // celebrate after every right answer
    val CELEB_ON_ROUND    = booleanPreferencesKey("celeb_on_round")        // celebrate at the end of every round
    val CELEB_VOICE       = stringPreferencesKey("celeb_voice")            // recordings | phone | off
    val CELEB_PHRASES     = stringPreferencesKey("celeb_phrases")          // ticked phone-voice phrases, e.g. "BRAVO,WELL_DONE"
    val CELEB_USE_NAME    = booleanPreferencesKey("celeb_use_name")        // say the child's name
    val CELEB_NAME        = stringPreferencesKey("celeb_name")
    val CELEB_PITCH       = floatPreferencesKey("celeb_pitch")             // phone voice pitch, 1.0 = normal
    val CELEB_RATE        = floatPreferencesKey("celeb_rate")              // phone voice speed, 1.0 = normal
    val CELEB_DIACRITICS  = booleanPreferencesKey("celeb_diacritics")      // say Arabic with vowel marks (tashkeel)
    val CELEB_GENDER      = stringPreferencesKey("celeb_gender")           // boy | girl (Arabic word forms)
    val IMAGE_BOOK        = stringPreferencesKey("image_categories_json")  // new picture categories from Drive folders, and the removed-folder decisions
    val CELEB_EFFECT      = stringPreferencesKey("celeb_effect")           // cheer | fanfare | applause | sparkle | none
    val CELEB_CLIP_ANSWER = stringPreferencesKey("celeb_clip_answer")      // chosen recording for a right answer, "" = random
    val CELEB_CLIP_ROUND  = stringPreferencesKey("celeb_clip_round")       // chosen recording for the end of a round, "" = random
    val MANUAL_LOCK       = booleanPreferencesKey("manual_lock")           // the parent pressed "Lock now" (until a parent opens it)
    val LOCK_UNTIL        = longPreferencesKey("manual_lock_until_ms")     // "Lock for 15 / 30 / 60 minutes": locked until then (0 = none)
    val PHONE_LOCK        = booleanPreferencesKey("phone_lock_enabled")    // parent check with the phone lock (default on, when the phone has one)
    val PHONE_LOCK_BIO_ONLY = booleanPreferencesKey("phone_lock_bio_only") // face / fingerprint only: do not accept the phone PIN or pattern
    val BEDTIME_EXTENSION_UNTIL = longPreferencesKey("bedtime_extension_until_ms")   // bedtime lifted by the parent until then
    val QUIZ_ROUNDS_LIMIT = intPreferencesKey("quiz_rounds_limit")         // finished quiz rounds allowed per day, 0 = no limit
    val QUIZ_DECKS        = stringPreferencesKey("quiz_decks")             // enabled built-in decks, e.g. "arletters,numbers"
    val QUIZ_PRAISE_JSON  = stringPreferencesKey("quiz_praise_json")       // the parent's praise-voice clips
    val QUIZ_FAMILY_JSON  = stringPreferencesKey("quiz_family_json")       // the parent's photo cards
    val QUIZ_CARDS_JSON   = stringPreferencesKey("quiz_cards_json")        // the parent's per-card changes
    val QUIZ_STATS_JSON   = stringPreferencesKey("quiz_stats_json")        // per-card shown/correct/wrong

    // In-app updates (GitHub Releases)
    val UPDATE_AUTO_CHECK    = booleanPreferencesKey("auto_update_check")
    val UPDATE_AUTO_DOWNLOAD = booleanPreferencesKey("auto_download_updates")
    val UPDATE_SKIPPED       = intPreferencesKey("update_skipped_build")
    val UPDATE_NOTIFIED      = intPreferencesKey("update_notified_build")
    val UPDATE_LAST_SEEN     = intPreferencesKey("update_last_seen_build")
    val UPDATE_LAST_CHECK    = longPreferencesKey("update_last_check")
    val UPDATE_TOKEN         = stringPreferencesKey("update_github_token")
    val UPDATE_ASKED_NOTIFICATIONS = booleanPreferencesKey("update_asked_notifications")

    // Parental gate
    val PIN_SALT          = stringPreferencesKey("pin_salt")
    val PIN_HASH          = stringPreferencesKey("pin_hash")
    val PIN_LEGACY        = stringPreferencesKey("parental_pin")   // plain-text PIN from very old builds
    val GATE_FAILS        = intPreferencesKey("gate_fail_count")
    val GATE_LOCKOUTS     = intPreferencesKey("gate_lockout_count")
    val GATE_LOCK_UNTIL   = longPreferencesKey("gate_lock_until_ms")
}
