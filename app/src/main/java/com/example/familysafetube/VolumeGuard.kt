package com.example.familysafetube

import android.app.Activity
import android.app.Application
import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log

/** The volume limit as pure arithmetic (unit-tested). */
object VolumeRules {
    const val NO_LIMIT = 100
    const val MIN_PERCENT = 20
    const val STEP = 10

    /** The highest volume step allowed; at least 1, so the app is never silent because of the limit. */
    fun maxStep(streamMax: Int, percent: Int): Int =
        if (percent >= NO_LIMIT) streamMax else (streamMax * percent / 100).coerceIn(1, streamMax.coerceAtLeast(1))
}

/**
 * Keeps the sound at or below the parent's limit (Settings > Videos and sound) while any screen of this app is visible.
 * The volume keys keep working below the limit. Other apps are not affected: nothing is watched in the background.
 */
object VolumeGuard {
    private const val TAG = "VolumeGuard"
    private var visible = 0

    fun install(app: Application) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = clamp(app)
        }
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                if (visible++ == 0) app.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
                clamp(app)
            }
            override fun onActivityStopped(activity: Activity) {
                if (--visible == 0) app.contentResolver.unregisterContentObserver(observer)
            }
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    /** Lowers the media volume when it is above the limit; never raises it. */
    fun clamp(context: Context) {
        val percent = AppGraph.settings.getOr(Keys.MAX_VOLUME, VolumeRules.NO_LIMIT)
        if (percent >= VolumeRules.NO_LIMIT) return
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val allowed = VolumeRules.maxStep(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC), percent)
        if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) <= allowed) return
        try {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, allowed, 0)
        } catch (e: SecurityException) {
            Log.w(TAG, "The phone did not allow a volume change: ${e.message}")      // some phones, in Do Not Disturb
        }
    }
}
