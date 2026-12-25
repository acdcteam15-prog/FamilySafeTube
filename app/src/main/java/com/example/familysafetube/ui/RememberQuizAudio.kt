package com.example.familysafetube.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.familysafetube.QuizAudio

/** The voice and sounds of one screen: silent while the app is not visible, continues on return, released with the screen. */
@Composable
fun rememberQuizAudio(): QuizAudio {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val audio = remember { QuizAudio(ctx) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> audio.pause()
                Lifecycle.Event.ON_RESUME -> audio.resume()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            audio.release()
        }
    }
    return audio
}
