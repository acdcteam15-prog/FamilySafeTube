package com.example.familysafetube.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.familysafetube.ConnectContent
import com.example.familysafetube.LockKind
import com.example.familysafetube.MainUiState
import com.example.familysafetube.Policy
import com.example.familysafetube.QuizRepository
import com.example.familysafetube.QuizState

/** Where the parent currently is. Screens opened from Settings are drawn on top of it, so Settings keeps its state. */
private sealed interface Flow {
    data object None : Flow
    data class Gate(val then: GateNext) : Flow
    data object Settings : Flow
    data object PinMenu : Flow
    data object PinCreate : Flow
    data object ClearConfirm : Flow
    data object Dashboard : Flow
    data object QuizEditor : Flow
    data object Picker : Flow
    data object Album : Flow
    /** [fromSettings]: closing returns to Settings (otherwise to the home screen). */
    data class Updates(val fromSettings: Boolean) : Flow
    /** After the PIN on a time-up / bedtime lock: add minutes, open Settings, or stay locked. */
    data object GrantTime : Flow
    /** The home screen's "Lock now": how long to lock for. */
    data object LockChoice : Flow
}

private enum class GateNext { SETTINGS, UPDATES, UNLOCK }

/** Everything the Activity does for the UI (intents, toasts that need Policy, sync). */
interface HomeActions : DriveUi {
    fun sync()
    /** Returns true if the mode may open now (otherwise a toast was shown and a tamper attempt logged). */
    fun tryOpen(category: String): Boolean
    fun openYoutube()
    fun openOffline()
    fun openImages(displayName: String, syncCategory: String)
    fun openQuiz()
    fun openMatch()
    fun openConnect()
    /** The Thinking games. */
    fun openPlay()
    /** Straight into the videos, without the picture list (for "Surprise me"). */
    fun playVideos()
    fun resetTimer()
    fun addExtraTime(minutes: Int)
    fun clearStorage()
    /** The parent left Settings (every change is already stored). */
    fun settingsClosed()
    /** Cover the whole app with the lock screen: [minutes] > 0 for that long, 0 until the parent opens it. */
    fun lockNow(minutes: Int)
    /** Open the lock after the PIN: a manual lock simply opens; otherwise [minutes] of extra time are added. */
    fun unlock(minutes: Int)
}

@Composable
fun AppRoot(
    state: MainUiState,
    actions: HomeActions,
    /** The update notification was tapped: go to the parental PIN, then the update screen. */
    openUpdates: Boolean = false,
    /** A new number closes the parent screens (the app was in the background for a while). */
    parentTimeout: Int = 0,
    onOpenUpdatesHandled: () -> Unit = {}
) {
    var flow by remember { mutableStateOf<Flow>(Flow.None) }
    val close = { flow = Flow.None }
    val closeSettings = { actions.settingsClosed(); flow = Flow.None }
    var settingsPage by remember { mutableStateOf<SettingsPage?>(null) }

    LaunchedEffect(openUpdates) {
        if (openUpdates) {
            flow = Flow.Gate(GateNext.UPDATES)
            onOpenUpdatesHandled()
        }
    }

    LaunchedEffect(parentTimeout) { if (parentTimeout > 0) flow = Flow.None }

    // When the lock switches on, whatever parent dialog was open is closed: the lock covers everything.
    var wasLocked by remember { mutableStateOf(state.lock != LockKind.NONE) }
    LaunchedEffect(state.lock) {
        val locked = state.lock != LockKind.NONE
        if (locked && !wasLocked) flow = Flow.None
        wasLocked = locked
    }

    // Stays composed under the screens it opens, so the open page is still there on return.
    val inSettings = when (val f = flow) {
        Flow.Settings, Flow.PinMenu, Flow.PinCreate, Flow.ClearConfirm, Flow.Dashboard, Flow.QuizEditor -> true
        is Flow.Updates -> f.fromSettings
        else -> false
    }

    if (state.lock != LockKind.NONE) {
        // Nothing of the app is shown while locked, only a padlock. The parent check (phone lock, PIN or maths) opens it.
        if (!inSettings) LockOverlay(onTap = { flow = Flow.Gate(GateNext.UNLOCK) })
    } else {
        // Settings covers the whole screen, so the home screen is not drawn behind it.
        if (!inSettings) HomeScreen(
            state = state,
            onSync = actions::sync,
            onYoutube = { if (actions.tryOpen(Policy.CAT_YOUTUBE)) actions.openYoutube() },
            onOffline = { if (actions.tryOpen(Policy.CAT_VIDEOS)) actions.openOffline() },
            onImages = { if (actions.tryOpen(Policy.CAT_IMAGES)) flow = Flow.Picker },
            onQuiz = { if (actions.tryOpen(Policy.CAT_IMAGES)) actions.openQuiz() },
            onMatch = { if (actions.tryOpen(Policy.CAT_IMAGES)) actions.openMatch() },
            onConnect = { if (actions.tryOpen(Policy.CAT_IMAGES)) actions.openConnect() },
            onPlay = { if (actions.tryOpen(Policy.CAT_IMAGES)) actions.openPlay() },
            onSurprise = { openSurprise(state, actions) },
            onAlbum = { flow = Flow.Album },
            onUpdates = { flow = Flow.Gate(GateNext.UPDATES) },
            onSettings = { flow = Flow.Gate(GateNext.SETTINGS) },
            onLockNow = { flow = Flow.LockChoice }
        )
    }

    if (inSettings) SettingsScreen(
        page = settingsPage,
        onPage = { settingsPage = it },
        onClose = closeSettings,
        onPin = { flow = Flow.PinMenu },
        onClearStorage = { flow = Flow.ClearConfirm },
        onDashboard = { flow = Flow.Dashboard },
        onQuizEditor = { flow = Flow.QuizEditor },
        onUpdates = { flow = Flow.Updates(fromSettings = true) },
        onResetTimer = actions::resetTimer,
        onExtraTime = actions::addExtraTime,
        drive = actions
    )

    when (val f = flow) {
        Flow.None -> Unit

        is Flow.Gate -> ParentGate(
            onSuccess = {
                when (f.then) {
                    GateNext.SETTINGS -> { settingsPage = null; flow = Flow.Settings }
                    GateNext.UPDATES -> flow = Flow.Updates(fromSettings = false)
                    GateNext.UNLOCK ->
                        if (state.lock == LockKind.MANUAL) { actions.unlock(0); flow = Flow.None } else flow = Flow.GrantTime
                }
            },
            onDismiss = close
        )

        Flow.Settings -> Unit      // drawn above

        Flow.PinMenu -> PinMenuDialog(
            onDismiss = { flow = Flow.Settings },
            onCreate = { flow = Flow.PinCreate }
        )

        Flow.PinCreate -> PinCreateDialog(onDismiss = { flow = Flow.Settings })

        Flow.ClearConfirm -> ClearStorageDialog(
            onConfirm = { actions.clearStorage(); flow = Flow.Settings },
            onDismiss = { flow = Flow.Settings }
        )

        Flow.Dashboard -> DashboardDialog(onDismiss = { flow = Flow.Settings })

        Flow.QuizEditor -> QuizEditorDialog(onDismiss = { flow = Flow.Settings })

        is Flow.Updates -> UpdatesDialog(onDismiss = { flow = if (f.fromSettings) Flow.Settings else Flow.None })

        Flow.GrantTime -> GrantTimeDialog(
            onGrant = { minutes -> actions.unlock(minutes); flow = Flow.None },
            onOpenSettings = { settingsPage = null; flow = Flow.Settings },
            onDismiss = close
        )

        Flow.LockChoice -> LockChoiceDialog(
            onPick = { minutes -> flow = Flow.None; actions.lockNow(minutes) },
            onDismiss = close
        )

        Flow.Album -> {
            val ctx = LocalContext.current
            val cards = remember { QuizRepository.loadCards(ctx).let { own -> (own + ConnectContent.allCards(own)).distinctBy { it.id } } }
            StickerAlbumDialog(cards = cards, lang = remember { QuizRepository.language() }, onDismiss = close)
        }

        Flow.Picker -> CategoryPickerDialog(
            onPick = { display, category -> flow = Flow.None; actions.openImages(display, category) },
            onDismiss = close
        )
    }
}

/** "Surprise me": one of the things that are switched on and ready, at random, within the usual limits. */
private fun openSurprise(state: MainUiState, actions: HomeActions) {
    val choices = buildList<Pair<String, () -> Unit>> {
        if (state.videosVisible && state.offlineCount > 0) add(Policy.CAT_VIDEOS to actions::playVideos)
        if (state.quiz == QuizState.READY) add(Policy.CAT_IMAGES to actions::openQuiz)
        if (state.playVisible) add(Policy.CAT_IMAGES to actions::openPlay)
        if (state.connectVisible) add(Policy.CAT_IMAGES to actions::openConnect)
        if (state.matchVisible) add(Policy.CAT_IMAGES to actions::openMatch)
    }
    val (category, open) = choices.randomOrNull() ?: return
    if (actions.tryOpen(category)) open()
}
