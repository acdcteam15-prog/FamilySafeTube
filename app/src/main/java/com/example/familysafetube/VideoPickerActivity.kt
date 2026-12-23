package com.example.familysafetube

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.familysafetube.ui.FamilySafeTubeTheme
import com.example.familysafetube.ui.VideoPickerScreen

/**
 * The offline videos as big pictures. Tapping one opens the player on it. Choosing does not use up screen time,
 * but bedtime and the limits close this screen just like the player.
 */
class VideoPickerActivity : AppCompatActivity() {

    private var videos by mutableStateOf<List<String>>(emptyList())
    private var opening = false
    private val handler = Handler(Looper.getMainLooper())

    private val limitCheck = object : Runnable {
        override fun run() {
            if (closeIfBlocked()) return
            handler.postDelayed(this, Policy.nextCheckDelayMs(this@VideoPickerActivity, Policy.CAT_VIDEOS))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Immersive.enter(this)
        setContent {
            FamilySafeTubeTheme {
                VideoPickerScreen(videos = videos, onPlay = ::play, onPlayAll = { play(null) }, onBack = ::finish)
            }
        }
    }

    private fun play(path: String?) {
        if (opening || closeIfBlocked()) return
        opening = true      // a second quick tap must not open a second player
        startActivity(
            Intent(this, OfflinePlayerActivity::class.java).apply {
                if (path != null) putExtra(OfflinePlayerActivity.EXTRA_START, path)
            }
        )
    }

    private fun closeIfBlocked(): Boolean {
        val reason = Policy.blockReason(this, Policy.CAT_VIDEOS) ?: return false
        // A full-app lock shows its own padlock on the home screen; only a videos-only limit needs a message.
        if (Policy.lockKind(this) == LockKind.NONE) Toast.makeText(this, reason, Toast.LENGTH_LONG).show()
        finish()
        return true
    }

    override fun onResume() {
        super.onResume()
        opening = false
        if (closeIfBlocked()) return
        videos = OfflinePlaylist.localVideos(this)     // a sync may have added or removed files
        if (videos.isEmpty()) {
            Toast.makeText(this, getString(R.string.off_no_videos), Toast.LENGTH_LONG).show()
            finish()
            return
        }
        handler.postDelayed(limitCheck, Policy.nextCheckDelayMs(this, Policy.CAT_VIDEOS))
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(limitCheck)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) Immersive.enter(this)
    }
}
