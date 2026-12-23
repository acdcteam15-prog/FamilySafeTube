package com.example.familysafetube.ui

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familysafetube.AppGraph
import com.example.familysafetube.ImageCategoryStore
import com.example.familysafetube.OfflinePlaylist
import com.example.familysafetube.R
import com.example.familysafetube.SettingsStore
import com.example.familysafetube.SyncEngine
import com.example.familysafetube.SyncReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

private data class Stored(val videos: Int, val pictures: Int, val bytes: Long, val free: Long)

/** How the last sync went and what is stored on the phone. */
@Composable
fun SyncStatusCard() {
    val ctx = LocalContext.current
    // Redraws when the settings change, which includes the end of a sync.
    val changes = remember { (AppGraph.settings as? SettingsStore)?.changes ?: MutableStateFlow(AppGraph.settings.snapshot()) }
    val prefs by changes.collectAsStateWithLifecycle()
    val last = prefs.let { SyncReport.last() }

    val stored by produceState<Stored?>(initialValue = null, last?.time) {
        value = withContext(Dispatchers.IO) {
            val videos = OfflinePlaylist.localVideos(ctx).size
            val pictures = ImageCategoryStore.load().allIds().sumOf { SyncEngine.getLocalFiles(ctx, it).size }
            val bytes = ctx.filesDir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
            Stored(videos, pictures, bytes, ctx.filesDir.usableSpace)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.sync_card_title), fontWeight = FontWeight.Bold)
            if (last == null) {
                Text(stringResource(R.string.sync_card_never), fontSize = 13.sp)
            } else {
                val whenText = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
                    .format(java.util.Date(last.time))
                Text(stringResource(R.string.sync_card_last, whenText), fontSize = 13.sp)
                Text(
                    stringResource(if (last.ok) R.string.sync_card_ok else R.string.sync_card_problem),
                    color = if (last.ok) Brand.StatusGreen else Brand.StatusRed,
                    fontSize = 13.sp
                )
                Text(stringResource(R.string.sync_card_changes, last.newFiles, last.removed, last.failed), fontSize = 13.sp)
            }
            stored?.let {
                Text(stringResource(R.string.sync_card_stored, it.videos, it.pictures), fontSize = 13.sp)
                Text(
                    stringResource(R.string.sync_card_space, Formatter.formatShortFileSize(ctx, it.bytes), Formatter.formatShortFileSize(ctx, it.free)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }
    }
}
