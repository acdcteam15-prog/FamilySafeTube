package com.example.familysafetube.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familysafetube.DayPart
import com.example.familysafetube.HomeStatus
import com.example.familysafetube.MainUiState
import com.example.familysafetube.QuizState
import com.example.familysafetube.R
import com.example.familysafetube.TimeRules
import java.time.LocalTime

private val CONTENT_MAX_WIDTH = 1100.dp

/**
 * The child's home: a sky that follows the time of day with a greeting, the time that is left, and big picture tiles.
 * The parent's buttons (lock, settings, sync) are small and out of the way.
 */
@Composable
fun HomeScreen(
    state: MainUiState,
    onSync: () -> Unit,
    onYoutube: () -> Unit,
    onOffline: () -> Unit,
    onImages: () -> Unit,
    onQuiz: () -> Unit,
    onMatch: () -> Unit,
    onConnect: () -> Unit,
    onPlay: () -> Unit,
    onSurprise: () -> Unit,
    onAlbum: () -> Unit,
    onUpdates: () -> Unit,
    onSettings: () -> Unit,
    onLockNow: () -> Unit
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = tileColumns(maxWidth.value)
        Column(
            Modifier.widthIn(max = CONTENT_MAX_WIDTH).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SkyHeader(state, onSettings, onLockNow)
            UpdateBanner(onUpdates)
            val tiles = homeTiles(state, onYoutube, onOffline, onImages, onQuiz, onMatch, onConnect, onPlay, onSurprise)
            if (tiles.isEmpty()) {
                Text(
                    stringResource(R.string.home_no_cards),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp, modifier = Modifier.padding(16.dp)
                )
            }
            TileGrid(tiles, columns)
            SmallRow("🏆", stringResource(R.string.album_button), onAlbum)
            SyncRow(state, onSync)
        }
    }
}

@Composable
private fun homeTiles(
    state: MainUiState,
    onYoutube: () -> Unit,
    onOffline: () -> Unit,
    onImages: () -> Unit,
    onQuiz: () -> Unit,
    onMatch: () -> Unit,
    onConnect: () -> Unit,
    onPlay: () -> Unit,
    onSurprise: () -> Unit
): List<TileSpec> {
    val tiles = ArrayList<TileSpec>()
    if (state.videosVisible) tiles += TileSpec(
        "🎬", stringResource(R.string.mode_offline), Brand.OfflineBrush,
        if (state.offlineCount > 0) stringResource(R.string.offline_ready, state.offlineCount) else stringResource(R.string.offline_none), onOffline
    )
    if (state.imagesVisible) tiles += TileSpec(
        "🖼️", stringResource(R.string.mode_images), Brand.ImagesBrush, stringResource(R.string.images_count, state.imagesCount), onImages
    )
    if (state.quiz != QuizState.HIDDEN) tiles += TileSpec(
        "👂", stringResource(R.string.mode_quiz), Brand.QuizBrush,
        stringResource(
            when (state.quiz) {
                QuizState.READY -> R.string.quiz_subtitle
                QuizState.DONE_TODAY -> R.string.quiz_done_today
                else -> R.string.quiz_none
            }
        ),
        onQuiz
    )
    if (state.playVisible) tiles += TileSpec("🧠", stringResource(R.string.mode_play), Brand.PlayBrush, stringResource(R.string.play_subtitle), onPlay)
    if (state.connectVisible) tiles += TileSpec("✏️", stringResource(R.string.mode_connect), Brand.ConnectBrush, stringResource(R.string.connect_subtitle), onConnect)
    if (state.matchVisible) tiles += TileSpec("🔗", stringResource(R.string.mode_match), Brand.MatchBrush, stringResource(R.string.match_subtitle), onMatch)
    if (state.youtubeVisible) tiles += TileSpec(
        "▶️", stringResource(R.string.mode_youtube), Brand.YoutubeBrush,
        if (state.youtubeCount > 0) stringResource(R.string.youtube_ready, state.youtubeCount) else stringResource(R.string.youtube_none), onYoutube
    )
    // a surprise needs something to choose from
    val games = listOf(state.quiz == QuizState.READY, state.playVisible, state.connectVisible, state.matchVisible, state.videosVisible && state.offlineCount > 0)
    if (games.count { it } >= 2) tiles += TileSpec("🎁", stringResource(R.string.connect_surprise), Brand.SurpriseBrush, stringResource(R.string.surprise_subtitle), onSurprise)
    return tiles
}

// ── The sky ──────────────────────────────────────────────────────────────────
private fun skyBrush(part: DayPart): Brush = Brush.verticalGradient(
    when (part) {
        DayPart.MORNING -> listOf(Color(0xFF3F7FD9), Color(0xFFE08A5B))
        DayPart.DAY -> listOf(Color(0xFF1565C0), Color(0xFF3C9BD6))
        DayPart.EVENING -> listOf(Color(0xFF4A2C82), Color(0xFFC8553D))
        DayPart.NIGHT -> listOf(Color(0xFF0B1033), Color(0xFF2A2F6E))
    }
)

private fun greeting(part: DayPart): Int = when (part) {
    DayPart.MORNING -> R.string.hello_morning
    DayPart.DAY -> R.string.hello_day
    DayPart.EVENING, DayPart.NIGHT -> R.string.hello_evening
}

@Composable
private fun SkyHeader(state: MainUiState, onSettings: () -> Unit, onLockNow: () -> Unit) {
    val part = DayPart.of(LocalTime.now().hour)
    // The sun or moon rises once when the screen opens. It does not keep moving, so it costs no battery.
    val rise = remember { Animatable(0f) }
    LaunchedEffect(part) { rise.snapTo(0f); rise.animateTo(1f, tween(1_400, easing = FastOutSlowInEasing)) }

    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(skyBrush(part))) {
        Canvas(Modifier.matchParentSize()) { drawSky(part, rise.value) }
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppLogo(Modifier.size(54.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    val hello = stringResource(greeting(part))
                    Text(
                        if (state.childName.isBlank()) hello else stringResource(R.string.hello_name, hello, state.childName),
                        color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    StatusLine(state)
                }
                RoundButton("🔒", stringResource(R.string.btn_lock_now), onLockNow)
                Spacer(Modifier.width(8.dp))
                RoundButton("⚙️", stringResource(R.string.settings_title), onSettings)
            }
            Spacer(Modifier.height(22.dp))
            TimeLeft(state)
        }
    }
}

/** Fixed places for the stars (fractions of the header), so they do not jump when the screen redraws. */
private val STARS = listOf(0.06f to 0.2f, 0.17f to 0.62f, 0.27f to 0.12f, 0.38f to 0.5f, 0.47f to 0.22f, 0.58f to 0.68f, 0.66f to 0.14f, 0.78f to 0.55f, 0.88f to 0.75f, 0.95f to 0.4f)

private fun DrawScope.drawSky(part: DayPart, rise: Float) {
    val unit = size.height / 10f
    // sun or moon: comes up from below the edge
    val x = size.width * 0.62f
    val y = size.height * (1.25f - 0.75f * rise)
    if (part == DayPart.NIGHT) {
        for ((i, star) in STARS.withIndex()) {
            drawCircle(Color.White, unit * (if (i % 3 == 0) 0.17f else 0.1f), Offset(star.first * size.width, star.second * size.height), alpha = 0.8f * rise)
        }
        drawCircle(Color(0xFFFFF3C4), unit * 1.8f, Offset(x, y), alpha = 0.55f)
    } else {
        drawCircle(Color(0xFFFFE082), unit * 3.2f, Offset(x, y), alpha = 0.18f)
        drawCircle(Color(0xFFFFD54F), unit * 2.1f, Offset(x, y), alpha = 0.5f)
        // two soft clouds drift in from the sides
        cloud(size.width * (0.30f * rise - 0.05f), size.height * 0.78f, unit * 1.3f)
        cloud(size.width * (1.1f - 0.22f * rise), size.height * 0.62f, unit * 1.6f)
    }
}

private fun DrawScope.cloud(x: Float, y: Float, r: Float) {
    val white = Color(0x26FFFFFF)
    drawCircle(white, r, Offset(x, y))
    drawCircle(white, r * 1.3f, Offset(x + r * 1.2f, y - r * 0.5f))
    drawCircle(white, r, Offset(x + r * 2.5f, y))
}

@Composable
private fun StatusLine(state: MainUiState) {
    val text = when (state.status) {
        HomeStatus.ACTIVE        -> return
        HomeStatus.BEDTIME       -> stringResource(R.string.status_bedtime)
        HomeStatus.LIMIT_REACHED -> stringResource(R.string.status_limit)
        HomeStatus.SYNC_FAILED   -> stringResource(R.string.status_sync_failed)
        HomeStatus.SYNCING       -> stringResource(R.string.status_syncing, state.syncMessage ?: "")
    }
    Text(
        text, color = Color(0xE6FFFFFF), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }     // TalkBack announces status changes
    )
}

@Composable
private fun RoundButton(emoji: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(Color(0x4D000000))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) { Text(emoji, fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics { }) }
}

/** How much time is left today, as a big number and a bar that gets shorter. */
@Composable
private fun TimeLeft(state: MainUiState) {
    val left = TimeRules.minutesLeft(state.limitMins, state.usedMins)
    val fraction = (left / state.limitMins.coerceAtLeast(1)).coerceIn(0f, 1f)
    val shown by animateFloatAsState(targetValue = fraction, animationSpec = tween(700), label = "left")
    val color = when {
        fraction < 0.15f -> Brand.StatusRed
        fraction < 0.40f -> Brand.StatusAmber
        else -> Brand.StatusGreen
    }
    Column(Modifier.semantics(mergeDescendants = true) { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) }) {
        Text(
            stringResource(R.string.home_time_left, TimeRules.minutesLabel(left)),
            color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(Color(0x59000000))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(shown).clip(CircleShape).background(color))
        }
    }
}

// ── Small rows at the bottom ─────────────────────────────────────────────────
@Composable
private fun SyncRow(state: MainUiState, onClick: () -> Unit) =
    SmallRow("🔄", state.syncMessage ?: stringResource(R.string.home_sync_default), onClick)

@Composable
private fun SmallRow(emoji: String, text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 22.sp, modifier = Modifier.clearAndSetSemantics { })
        Spacer(Modifier.width(14.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
