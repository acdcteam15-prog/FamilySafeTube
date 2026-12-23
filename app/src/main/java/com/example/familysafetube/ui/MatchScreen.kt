package com.example.familysafetube.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familysafetube.AudioStep
import com.example.familysafetube.CelebrationEvent
import com.example.familysafetube.CelebrationStore
import com.example.familysafetube.CelebrationVoice
import com.example.familysafetube.ConnectContent
import com.example.familysafetube.ConnectLayout
import com.example.familysafetube.MatchBoard
import com.example.familysafetube.MatchBuilder
import com.example.familysafetube.MatchEvent
import com.example.familysafetube.MatchKind
import com.example.familysafetube.MatchPair
import com.example.familysafetube.MatchSide
import com.example.familysafetube.MatchState
import com.example.familysafetube.Phonics
import com.example.familysafetube.PraiseEvent
import com.example.familysafetube.PraisePicker
import com.example.familysafetube.QuizAudio
import com.example.familysafetube.QuizAudioPlan
import com.example.familysafetube.QuizCard
import com.example.familysafetube.QuizLang
import com.example.familysafetube.QuizRepository
import com.example.familysafetube.R
import com.example.familysafetube.StickerAlbum
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MATCH_IMAGE_PX = 1024

/** A miss or two in a row and the right partner starts to pulse. */
private const val MISSES_BEFORE_HINT = 2

/** Line colours, one per pair, like on a printed matching worksheet. */
private val LINE_COLORS = listOf(Color(0xFF1E88E5), Color(0xFFE53935), Color(0xFFF9A825), Color(0xFF43A047))

private fun kindTitle(kind: MatchKind?): Int = when (kind) {
    MatchKind.ANIMAL_FOOD -> R.string.connect_food
    MatchKind.FOOD_SOURCE -> R.string.connect_source
    MatchKind.MOTHER_BABY -> R.string.connect_baby
    MatchKind.ANIMAL_HOME -> R.string.connect_home
    MatchKind.SHADOW -> R.string.connect_shadow
    MatchKind.LETTER_OBJECT, MatchKind.NUMBER_COUNT, MatchKind.SOUND_PICTURE -> R.string.match_subtitle
    null -> R.string.connect_surprise
}

private fun kindEmoji(kind: MatchKind?): String = when (kind) {
    MatchKind.ANIMAL_FOOD -> "🍌"
    MatchKind.FOOD_SOURCE -> "🥛"
    MatchKind.MOTHER_BABY -> "🐣"
    MatchKind.ANIMAL_HOME -> "🏠"
    MatchKind.SHADOW -> "👤"
    else -> "🎲"
}

/**
 * Join two that go together, by drawing a line from one to the other or by tapping both.
 * The matching game: a letter and the thing that starts with it, a digit and that many stars, or an animal's
 * sound and its picture. The Connect quiz ([connect]): animal and food, food and where it comes from, mother
 * and baby, animal and home, picture and shadow; the child picks one from big tiles first.
 * A match draws a coloured line, cheers and says it; a miss just clears the choice (nothing is lost, nobody
 * is scolded). Finishing a board can win a sticker.
 */
@Composable
fun MatchScreen(cards: List<QuizCard>, onExit: () -> Unit, connect: Boolean = false) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = remember { QuizRepository.language() }
    val level = remember { QuizRepository.level() }
    val audio = remember { QuizAudio(ctx) }
    DisposableEffect(Unit) { onDispose { audio.release() } }

    val praise = remember { QuizRepository.praise() }
    val lastClip = remember { HashMap<PraiseEvent, String>() }
    fun praiseClip(event: PraiseEvent): String? =
        PraisePicker.pick(praise.clipsFor(event), lastClip[event])?.also { lastClip[event] = it }
    // The celebration (Settings > Celebration): a sound, then a voice, after a right answer and at the end of a round.
    val celebrationVoice = remember { CelebrationVoice(CelebrationStore.load(), praise, lang) }

    val objects = remember(cards) { cards.filter { Phonics.isObject(it) } }
    val letters = remember { QuizRepository.letterCards() }
    val numberTiles = remember { QuizRepository.numberTiles() }
    val countTiles = remember { QuizRepository.countTiles() }
    val kinds = remember { MatchBuilder.possibleKinds(objects, letters, lang) }
    val albumCards = remember(cards) { (cards + ConnectContent.allCards(cards)).distinctBy { it.id } }
    val eligibleStickers = remember(albumCards) { albumCards.filter { it.enabled }.map { it.id }.toSet() }

    var picking by remember { mutableStateOf(connect) }                 // the Connect quiz starts on its menu
    var choice by remember { mutableStateOf<MatchKind?>(null) }          // null = surprise
    var state by remember { mutableStateOf<MatchState?>(null) }
    var flash by remember { mutableStateOf(setOf<String>()) }          // tiles shown red for a moment ("LEFT:id")
    var busy by remember { mutableStateOf(false) }                      // celebrating a match: taps are ignored
    var roundOver by remember { mutableStateOf(false) }
    var newSticker by remember { mutableStateOf<QuizCard?>(null) }
    var showAlbum by remember { mutableStateOf(false) }
    var hintId by remember { mutableStateOf<String?>(null) }            // this pair pulses to help
    var misses by remember { mutableIntStateOf(0) }
    var interaction by remember { mutableIntStateOf(0) }                // restarts the idle timer
    var boardNumber by remember { mutableIntStateOf(0) }                // so a late callback cannot touch a new board

    fun newBoard() {
        flash = emptySet(); busy = false; roundOver = false; newSticker = null
        hintId = null; misses = 0; boardNumber++
        state = null
        val wanted = choice
        val offered = when {
            !connect -> kinds.shuffled()
            wanted != null -> listOf(wanted)
            else -> MatchKind.CONNECT.shuffled()
        }
        for (kind in offered) {
            val board = MatchBuilder.build(kind, objects, letters, numberTiles, countTiles, lang, MatchBuilder.pairCount(level))
            if (board != null) { state = MatchState(board); break }
        }
        // the Connect quiz asks its question out loud
        val kind = state?.board?.kind
        if (connect && kind != null) audio.play(listOf(AudioStep.Tts(spoken(ctx, lang, kindTitle(kind)), lang)))
    }
    LaunchedEffect(Unit) { if (!connect) newBoard() }

    fun backToMenu() {
        audio.stop()
        boardNumber++
        state = null; roundOver = false; busy = false; picking = true
    }
    BackHandler(enabled = connect && !picking) { backToMenu() }

    fun nameStep(card: QuizCard) = QuizAudioPlan.nameStep(card, lang)

    /** What is said / played when a tile is touched. */
    fun tileSteps(board: MatchBoard, side: MatchSide, card: QuizCard): List<AudioStep> =
        if (board.kind == MatchKind.SOUND_PICTURE && side == MatchSide.LEFT) listOfNotNull(QuizAudioPlan.soundStep(card))
        else listOf(nameStep(card))

    /** What is said when a pair is matched ("ميم، موزة" / "the cow eats grass"). */
    fun revealSteps(kind: MatchKind, pair: MatchPair): List<AudioStep> = when (kind) {
        MatchKind.LETTER_OBJECT -> listOf(nameStep(pair.left), nameStep(pair.right))
        MatchKind.NUMBER_COUNT -> listOf(nameStep(pair.left))
        MatchKind.SOUND_PICTURE -> listOfNotNull(nameStep(pair.right), QuizAudioPlan.soundStep(pair.right))
        MatchKind.SHADOW -> listOfNotNull(nameStep(pair.left), QuizAudioPlan.soundStep(pair.left))
        MatchKind.ANIMAL_FOOD, MatchKind.FOOD_SOURCE, MatchKind.MOTHER_BABY, MatchKind.ANIMAL_HOME -> {
            val names = listOf(nameStep(pair.left), nameStep(pair.right))
            val sentence = ConnectContent.sentence(kind, pair.id, lang)
            // the parent's own recordings win over the phone voice reading the sentence
            val said = if (sentence == null || names.any { it is AudioStep.RecordedFile }) names
                       else listOf(AudioStep.Tts(sentence, lang))
            said + listOfNotNull(QuizAudioPlan.soundStep(pair.right) ?: QuizAudioPlan.soundStep(pair.left))
        }
    }

    fun finishBoard(done: MatchState) {
        val learned = done.board.pairs.flatMap { listOf(it.right.id, it.left.id) }
        val awarded = StickerAlbum.award(learned, QuizRepository.stickers(), eligibleStickers)
        newSticker = awarded?.let { id -> albumCards.firstOrNull { it.id == id } }
        if (awarded != null) QuizRepository.addSticker(awarded)
        roundOver = true
        val celebration = celebrationVoice.steps(CelebrationEvent.ROUND)
        if (celebration.isNotEmpty()) audio.play(celebration)
    }

    /** What happens after a tap or a drawn line. [start] is the tile the child began with. */
    fun resolve(before: MatchState, result: Pair<MatchState, MatchEvent>, side: MatchSide, pairId: String, start: Pair<MatchSide, String>?) {
        val (after, event) = result
        state = after
        val pair = before.board.pair(pairId)
        val tapped = if (side == MatchSide.LEFT) pair.left else pair.right
        when (event) {
            MatchEvent.IGNORED -> Unit
            MatchEvent.SELECTED -> audio.play(tileSteps(before.board, side, tapped))
            MatchEvent.WRONG -> {
                misses++
                if (misses >= MISSES_BEFORE_HINT) hintId = start?.second
                flash = setOfNotNull(start?.let { "${it.first.name}:${it.second}" }, "${side.name}:$pairId")
                val clip = praiseClip(PraiseEvent.TRY_AGAIN)
                if (clip != null) audio.play(listOf(AudioStep.RecordedFile(clip))) else audio.oops()
                scope.launch { delay(700); flash = emptySet() }
            }
            MatchEvent.MATCHED, MatchEvent.DONE -> {
                busy = true
                misses = 0
                hintId = null
                val playing = boardNumber
                val reveal = {
                    audio.play(revealSteps(before.board.kind, pair)) {
                        scope.launch {
                            delay(500)
                            if (playing == boardNumber) {
                                busy = false
                                if (event == MatchEvent.DONE) finishBoard(after)
                            }
                        }
                    }
                }
                val celebration = celebrationVoice.steps(CelebrationEvent.ANSWER)
                if (celebration.isNotEmpty()) {
                    audio.play(celebration) { scope.launch { delay(250); if (playing == boardNumber) reveal() } }
                } else {
                    reveal()
                }
            }
        }
    }

    fun onTap(side: MatchSide, pairId: String) {
        val before = state ?: return
        if (roundOver || busy) return
        interaction++
        resolve(before, before.tap(side, pairId), side, pairId, before.selected)
    }

    fun onLine(from: Pair<MatchSide, String>, to: Pair<MatchSide, String>) {
        val before = state ?: return
        if (roundOver || busy) return
        interaction++
        resolve(before, before.connect(from, to), to.first, to.second, from)
    }

    fun onDragStart(side: MatchSide, pairId: String) {
        val current = state ?: return
        if (roundOver || busy || pairId in current.solved) return
        val pair = current.board.pair(pairId)
        audio.play(tileSteps(current.board, side, if (side == MatchSide.LEFT) pair.left else pair.right))
    }

    // Nothing touched for a while: show one pair and say it.
    LaunchedEffect(boardNumber, state?.solved, interaction, showAlbum) {
        while (true) {
            delay(level.idleRepeatMs)
            val current = state ?: return@LaunchedEffect
            val open = current.board.leftOrder.firstOrNull { it !in current.solved } ?: return@LaunchedEffect
            if (!busy && !roundOver && !showAlbum) {
                hintId = open
                audio.play(tileSteps(current.board, MatchSide.LEFT, current.board.pair(open).left))
            }
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val current = state
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { if (connect && !picking) backToMenu() else onExit() }) { Text(stringResource(R.string.quiz_back)) }
                val albumLabel = stringResource(R.string.album_button)
                TextButton(onClick = { showAlbum = true }, modifier = Modifier.semantics { contentDescription = albumLabel }) {
                    Text("🏆", fontSize = 24.sp)
                }
                Spacer(Modifier.weight(1f))
                if (current != null) {
                    Row(Modifier.clearAndSetSemantics { }) {
                        repeat(current.board.pairs.size) { i -> Text(if (i < current.solved.size) "⭐" else "☆", fontSize = 22.sp) }
                    }
                }
            }

            if (picking) {
                ConnectMenu(lang) { picked -> choice = picked; picking = false; newBoard() }
            } else if (current != null) {
                if (connect) {
                    Text(
                        spoken(ctx, lang, kindTitle(current.board.kind)),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(12.dp))
                MatchBoardView(
                    state = current,
                    flash = flash,
                    hintId = hintId,
                    onTap = ::onTap,
                    onLine = ::onLine,
                    onDragStart = ::onDragStart,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }

        if (showAlbum) StickerAlbumDialog(cards = albumCards, lang = lang, onDismiss = { showAlbum = false })

        if (roundOver) {
            RoundComplete(
                newSticker = newSticker,
                onAlbum = { showAlbum = true },
                onAgain = { newBoard() },
                onBye = {
                    audio.play(listOf(AudioStep.Tts(spoken(ctx, lang, R.string.quiz_bye), lang))) { onExit() }
                    scope.launch { delay(3_000); onExit() }
                }
            )
        }
    }
}

/** The Connect quiz menu: six big picture buttons. */
@Composable
private fun ConnectMenu(lang: QuizLang, onPick: (MatchKind?) -> Unit) {
    val ctx = LocalContext.current
    val entries: List<MatchKind?> = MatchKind.CONNECT + listOf(null)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        entries.chunked(2).forEachIndexed { rowIndex, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEachIndexed { i, kind ->
                    val title = spoken(ctx, lang, kindTitle(kind))
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(LINE_COLORS[(rowIndex * 2 + i) % LINE_COLORS.size])
                            .clickable { onPick(kind) }
                            .padding(vertical = 20.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(kindEmoji(kind), fontSize = 56.sp, modifier = Modifier.clearAndSetSemantics { })
                        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/**
 * Two columns of tiles with room between them for the lines. One gesture handler covers the whole board:
 * a short touch is a tap on a tile, a drag draws a line from the tile it started on.
 */
@Composable
private fun MatchBoardView(
    state: MatchState,
    flash: Set<String>,
    hintId: String?,
    onTap: (MatchSide, String) -> Unit,
    onLine: (Pair<MatchSide, String>, Pair<MatchSide, String>) -> Unit,
    onDragStart: (MatchSide, String) -> Unit,
    modifier: Modifier
) {
    val board = state.board
    val tap by rememberUpdatedState(onTap)
    val line by rememberUpdatedState(onLine)
    val dragStart by rememberUpdatedState(onDragStart)
    var drag by remember(board) { mutableStateOf<Pair<Pair<MatchSide, Int>, Offset>?>(null) }
    val pulse by rememberInfiniteTransition(label = "hint").animateFloat(
        initialValue = 1f, targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "pulse"
    )
    val outline = MaterialTheme.colorScheme.outline
    fun order(column: MatchSide) = if (column == MatchSide.LEFT) board.leftOrder else board.rightOrder

    // left and right are real screen sides here, also when the app is in Arabic
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier) {
            val layout = remember(maxWidth, maxHeight, board.pairs.size) {
                ConnectLayout.of(maxWidth.value, maxHeight.value, board.pairs.size)
            }
            Box(
                Modifier.fillMaxSize().pointerInput(layout, board) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun hit(at: Offset) = layout.tileAt(at.x.toDp().value, at.y.toDp().value)
                        val start = hit(down.position) ?: return@awaitEachGesture
                        var end = down.position
                        var dragging = false
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            if (change == null) { drag = null; return@awaitEachGesture }
                            end = change.position
                            if (!dragging && (end - down.position).getDistance() > viewConfiguration.touchSlop * 2) {
                                dragging = true
                                dragStart(start.first, order(start.first)[start.second])
                            }
                            if (dragging) drag = start to end
                            change.consume()
                            if (!change.pressed) break
                        }
                        drag = null
                        val target = hit(end)
                        val from = start.first to order(start.first)[start.second]
                        if (!dragging || target == start) tap(from.first, from.second)
                        else if (target != null && target.first != start.first) line(from, target.first to order(target.first)[target.second])
                    }
                }
            ) {
                for (column in MatchSide.values()) {
                    order(column).forEachIndexed { row, id ->
                        val pair = board.pair(id)
                        val card = if (column == MatchSide.LEFT) pair.left else pair.right
                        val solved = id in state.solved
                        val selected = state.selected == (column to id)
                        val flashing = "${column.name}:$id" in flash
                        val hinted = hintId == id && !solved
                        val label = stringResource(R.string.quiz_option, row + 1)
                        CardArtView(
                            card = card,
                            targetPx = MATCH_IMAGE_PX,
                            modifier = Modifier
                                .offset(layout.x(column).dp, layout.y(row).dp)
                                .size(layout.side.dp)
                                .graphicsLayer {
                                    val scale = if (hinted) pulse else 1f
                                    scaleX = scale; scaleY = scale
                                    alpha = if (solved) 0.65f else 1f
                                }
                                .clip(MaterialTheme.shapes.large)
                                .border(
                                    width = when { selected -> 6.dp; solved -> 4.dp; flashing -> 5.dp; else -> 1.dp },
                                    color = when {
                                        selected -> Brand.AccentBlue
                                        solved -> Brand.StatusGreen
                                        flashing -> Brand.StatusRed
                                        else -> outline
                                    },
                                    shape = MaterialTheme.shapes.large
                                )
                                .semantics {
                                    contentDescription = label
                                    onClick { tap(column, id); true }            // TalkBack
                                }
                        )
                    }
                }
                Canvas(Modifier.fillMaxSize()) {
                    fun anchor(column: MatchSide, row: Int) = Offset(
                        (layout.x(column) + if (column == MatchSide.LEFT) layout.side else 0f).dp.toPx(),
                        (layout.y(row) + layout.side / 2).dp.toPx()
                    )
                    for (column in MatchSide.values()) {
                        for (row in 0 until layout.rows) drawCircle(LINE_COLORS[row % LINE_COLORS.size], 7.dp.toPx(), anchor(column, row))
                    }
                    for (id in state.solved) {
                        val from = board.leftOrder.indexOf(id)
                        drawLine(
                            LINE_COLORS[from % LINE_COLORS.size],
                            anchor(MatchSide.LEFT, from), anchor(MatchSide.RIGHT, board.rightOrder.indexOf(id)),
                            strokeWidth = 8.dp.toPx(), cap = StrokeCap.Round
                        )
                    }
                    drag?.let { (start, finger) ->
                        drawLine(
                            LINE_COLORS[start.second % LINE_COLORS.size], anchor(start.first, start.second), finger,
                            strokeWidth = 8.dp.toPx(), cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
