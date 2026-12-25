package com.example.familysafetube.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familysafetube.AudioStep
import com.example.familysafetube.BrainEngine
import com.example.familysafetube.BrainKind
import com.example.familysafetube.BrainQuestion
import com.example.familysafetube.CelebrationEvent
import com.example.familysafetube.CelebrationStore
import com.example.familysafetube.CelebrationVoice
import com.example.familysafetube.ConnectContent
import com.example.familysafetube.GridFit
import com.example.familysafetube.MemoryEvent
import com.example.familysafetube.MemoryState
import com.example.familysafetube.PraiseEvent
import com.example.familysafetube.PraisePicker
import com.example.familysafetube.QuizAudio
import com.example.familysafetube.QuizAudioPlan
import com.example.familysafetube.QuizCard
import com.example.familysafetube.QuizLang
import com.example.familysafetube.QuizLevel
import com.example.familysafetube.QuizRepository
import com.example.familysafetube.QuizRules
import com.example.familysafetube.R
import com.example.familysafetube.RoundTracker
import com.example.familysafetube.StickerAlbum
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PLAY_IMAGE_PX = 768

private fun brainTitle(kind: BrainKind?): Int = when (kind) {
    BrainKind.COLORS -> R.string.play_colors
    BrainKind.SHAPES -> R.string.play_shapes
    BrainKind.HOW_MANY -> R.string.play_count
    BrainKind.ODD_ONE_OUT -> R.string.play_odd
    BrainKind.WHATS_NEXT -> R.string.play_next
    BrainKind.MEMORY -> R.string.play_memory
    null -> R.string.connect_surprise
}

private fun brainEmoji(kind: BrainKind?): String = when (kind) {
    BrainKind.COLORS -> "🌈"
    BrainKind.SHAPES -> "🔺"
    BrainKind.HOW_MANY -> "🔢"
    BrainKind.ODD_ONE_OUT -> "🤔"
    BrainKind.WHATS_NEXT -> "🚂"
    BrainKind.MEMORY -> "🃏"
    null -> "🎲"
}

/**
 * The Thinking games: a menu of big tiles, then rounds of five questions (or one memory board). The same calm rules as the
 * quiz: spoken questions, no timer, a wrong tap only fades that picture, and a finished round can win a sticker.
 */
@Composable
fun PlayScreen(cards: List<QuizCard>, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = remember { QuizRepository.language() }
    val level = remember { QuizRepository.level() }
    val audio = rememberQuizAudio()
    val praise = remember { QuizRepository.praise() }
    // The celebration (Settings > Celebration): a sound, then a voice.
    val celebrationVoice = remember { CelebrationVoice(CelebrationStore.load(), praise, lang) }
    val albumCards = remember(cards) { (cards + ConnectContent.allCards(cards)).distinctBy { it.id } }

    var picking by remember { mutableStateOf(true) }
    var choice by remember { mutableStateOf<BrainKind?>(null) }          // null = surprise: another game every round
    var kind by remember { mutableStateOf(BrainKind.COLORS) }
    var round by remember { mutableIntStateOf(0) }                      // a new number = a fresh game
    var roundOver by remember { mutableStateOf(false) }
    var stars by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(QuizRules.SET_SIZE) }
    var newSticker by remember { mutableStateOf<QuizCard?>(null) }
    var showAlbum by remember { mutableStateOf(false) }

    fun startRound() {
        kind = choice ?: BrainKind.values().filter { it != kind }.random()
        stars = 0
        total = if (kind == BrainKind.MEMORY) BrainEngine.memoryPairs(level) else QuizRules.SET_SIZE
        roundOver = false
        newSticker = null
        round++
    }
    fun backToMenu() {
        audio.stop()
        roundOver = false
        picking = true
    }
    fun finishRound(learned: List<String>) {
        val awarded = StickerAlbum.award(learned, QuizRepository.stickers(), albumCards.filter { it.enabled }.map { it.id }.toSet())
        newSticker = awarded?.let { id -> albumCards.firstOrNull { it.id == id } }
        if (awarded != null) QuizRepository.addSticker(awarded)
        roundOver = true
        val celebration = celebrationVoice.steps(CelebrationEvent.ROUND)
        if (celebration.isNotEmpty()) audio.play(celebration)
    }
    BackHandler(enabled = !picking) { backToMenu() }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { if (picking) onExit() else backToMenu() }) { Text(stringResource(R.string.quiz_back)) }
                val albumLabel = stringResource(R.string.album_button)
                TextButton(onClick = { showAlbum = true }, modifier = Modifier.semantics { contentDescription = albumLabel }) {
                    Text("🏆", fontSize = 24.sp)
                }
                Spacer(Modifier.weight(1f))
                if (!picking) Row(Modifier.clearAndSetSemantics { }) {
                    repeat(total) { i -> Text(if (i < stars) "⭐" else "☆", fontSize = 22.sp) }
                }
            }
            if (picking) {
                val entries: List<BrainKind?> = BrainKind.values().toList() + listOf(null)
                GameMenu(entries.mapIndexed { i, k ->
                    TileSpec(
                        brainEmoji(k), spoken(ctx, lang, brainTitle(k)),
                        if (k == null) Brand.SurpriseBrush else Brand.MenuBrushes[i % Brand.MenuBrushes.size]
                    ) { choice = k; picking = false; startRound() }
                })
            } else {
                androidx.compose.runtime.key(round) {
                    if (kind == BrainKind.MEMORY) {
                        MemoryGame(cards, level, lang, audio, celebrationVoice, roundOver, { stars = it }, ::finishRound)
                    } else {
                        QuestionGame(
                            kind, level, lang, audio, celebrationVoice, praiseTryAgain = praise.clipsFor(PraiseEvent.TRY_AGAIN),
                            quiet = roundOver || showAlbum, onStars = { stars = it }, onFinished = ::finishRound
                        )
                    }
                }
            }
        }

        if (showAlbum) StickerAlbumDialog(cards = albumCards, lang = lang, onDismiss = { showAlbum = false })

        if (roundOver) {
            RoundComplete(
                newSticker = newSticker,
                onAlbum = { showAlbum = true },
                onAgain = { startRound() },
                onBye = {
                    audio.play(listOf(AudioStep.Tts(spoken(ctx, lang, R.string.quiz_bye), lang))) { onExit() }
                    scope.launch { delay(3_000); onExit() }
                }
            )
        }
    }
}

/** Five questions of one kind: hear it, look, tap the right tile. */
@Composable
private fun QuestionGame(
    kind: BrainKind,
    level: QuizLevel,
    lang: QuizLang,
    audio: QuizAudio,
    celebrationVoice: CelebrationVoice,
    praiseTryAgain: List<String>,
    /** The round is over or the album is open: do not repeat the question. */
    quiet: Boolean,
    onStars: (Int) -> Unit,
    onFinished: (List<String>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val tracker = remember { RoundTracker() }
    val learned = remember { mutableListOf<String>() }
    var question by remember { mutableStateOf(BrainEngine.question(kind, level)) }
    var wrongIds by remember { mutableStateOf(setOf<String>()) }
    var solved by remember { mutableStateOf(false) }
    var interaction by remember { mutableIntStateOf(0) }

    fun ask(q: BrainQuestion) = audio.play(listOf(AudioStep.Tts(q.ask(lang), lang)))

    LaunchedEffect(question) { delay(350); ask(question) }
    // Nothing touched for a while: ask again.
    LaunchedEffect(question, interaction, quiet) {
        while (true) {
            delay(level.idleRepeatMs)
            if (!solved && !quiet) ask(question)
        }
    }

    fun pick(card: QuizCard) {
        val q = question
        if (solved || card.id in wrongIds) return
        interaction++
        if (card.id != q.answer.id) {
            val tap = interaction
            wrongIds = wrongIds + card.id
            val again = { if (question === q && !solved && interaction == tap) ask(q) }
            val clip = PraisePicker.pick(praiseTryAgain, null)
            if (clip != null) {
                audio.play(listOf(AudioStep.RecordedFile(clip))) { again() }
            } else {
                audio.oops()
                scope.launch { delay(700); again() }
            }
            return
        }
        solved = true
        learned.add((if (q.kind == BrainKind.HOW_MANY) q.show.firstNotNullOf { it } else q.answer).id)
        val done = tracker.correctAnswer()
        onStars(if (done) QuizRules.SET_SIZE else tracker.correctInRound)
        // the celebration, then the name of the answer, then the next question
        val steps = celebrationVoice.steps(CelebrationEvent.ANSWER) + QuizAudioPlan.reveal(q.answer, lang)
        audio.play(steps) {
            scope.launch {
                delay(600)
                if (done) {
                    onFinished(learned.toList())
                } else {
                    wrongIds = emptySet()
                    solved = false
                    question = BrainEngine.question(kind, level, lastAnswer = q.answer.id)
                }
            }
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        val replayLabel = stringResource(R.string.quiz_replay_desc)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Brand.AccentBlue)
                    .semantics { contentDescription = replayLabel }
                    // not during the celebration: it would stop the step that opens the next question
                    .clickable(role = Role.Button) { if (!solved) { interaction++; ask(question) } },
                contentAlignment = Alignment.Center
            ) { Text("🔊", fontSize = 30.sp, modifier = Modifier.clearAndSetSemantics { }) }
            Spacer(Modifier.width(14.dp))
            Text(
                question.ask(lang), color = MaterialTheme.colorScheme.onBackground,
                fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        if (question.show.isNotEmpty()) {
            ShowRow(question, reveal = solved, modifier = Modifier.weight(0.8f).fillMaxWidth())
            Spacer(Modifier.height(12.dp))
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val fit = remember(question, maxWidth, maxHeight) {
                GridFit.of(question.options.size, maxWidth.value, maxHeight.value, TILE_GAP)
            }
            TileRows(question.options, fit) { index, card ->
                val right = solved && card.id == question.answer.id
                val label = stringResource(R.string.quiz_option, index + 1)
                val scale by animateFloatAsState(if (right) 1.06f else 1f, tween(250), label = "right")
                CardArtView(
                    card = card, targetPx = PLAY_IMAGE_PX,
                    modifier = Modifier.size(fit.side.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (card.id in wrongIds) 0.3f else 1f }
                        .clip(MaterialTheme.shapes.large)
                        .border(if (right) 6.dp else 1.dp, if (right) Brand.StatusGreen else MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
                        .semantics { contentDescription = label }
                        .clickable(role = Role.Button) { pick(card) }
                )
            }
        }
    }
}

private const val TILE_GAP = 12f

/** Equal tiles in the rows [fit] chose. */
@Composable
private fun TileRows(cards: List<QuizCard>, fit: GridFit, tile: @Composable (index: Int, card: QuizCard) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(TILE_GAP.dp)) {
        cards.withIndex().chunked(fit.columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(TILE_GAP.dp)) { row.forEach { (i, card) -> tile(i, card) } }
        }
    }
}

/** What stands above the choices: the things to count, or the row to continue (it runs in the reading direction, so from the right in Arabic). */
@Composable
private fun ShowRow(question: BrainQuestion, reveal: Boolean, modifier: Modifier) {
    val isRow = question.kind == BrainKind.WHATS_NEXT
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val gap = 6f
        val fit = remember(question, maxWidth, maxHeight) {
            // a pattern has to stay in one row; things to count may be stacked
            if (isRow) GridFit(question.show.size, minOf((maxWidth.value - gap * (question.show.size - 1)) / question.show.size, maxHeight.value, 120f).coerceAtLeast(1f))
            else GridFit.of(question.show.size, maxWidth.value, maxHeight.value, gap, maxSide = 130f)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap.dp)) {
            question.show.chunked(fit.columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap.dp)) {
                    row.forEach { card ->
                        val frame = Modifier.size(fit.side.dp).clip(MaterialTheme.shapes.small)
                        val shown = card ?: if (reveal) question.answer else null
                        if (shown != null) CardArtView(shown, frame, PLAY_IMAGE_PX)
                        else Box(frame.background(Brand.AccentBlue), contentAlignment = Alignment.Center) {
                            Text("?", color = Color.White, fontSize = (fit.side * 0.5f).sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/** Turn two cards over; a pair stays open. The board is shown for a moment first, so there is something to remember. */
@Composable
private fun MemoryGame(
    cards: List<QuizCard>,
    level: QuizLevel,
    lang: QuizLang,
    audio: QuizAudio,
    celebrationVoice: CelebrationVoice,
    finished: Boolean,
    onStars: (Int) -> Unit,
    onFinished: (List<String>) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(BrainEngine.memoryBoard(level, cards)) }
    var peek by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        audio.play(listOf(AudioStep.Tts(spoken(ctx, lang, R.string.play_memory_ask), lang)))
        delay(if (level == QuizLevel.BABY) 3_500 else 2_500)
        peek = false
    }

    fun flip(index: Int) {
        if (peek || finished) return
        val card = state.cards[index]
        val (next, event) = state.flip(index)
        state = next
        val name = QuizAudioPlan.nameStep(card, lang)
        when (event) {
            MemoryEvent.IGNORED -> Unit
            MemoryEvent.FIRST -> audio.play(listOf(name))
            MemoryEvent.MISS -> {
                audio.play(listOf(name))
                scope.launch { delay(1_300); state = state.close() }
            }
            MemoryEvent.MATCH -> {
                onStars(next.solved.size)
                audio.play(celebrationVoice.steps(CelebrationEvent.ANSWER) + name)
            }
            MemoryEvent.DONE -> {
                onStars(next.solved.size)
                audio.play(listOf(name)) { scope.launch { delay(500); onFinished(next.solved.toList()) } }
            }
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            spoken(ctx, lang, R.string.play_memory_ask), color = MaterialTheme.colorScheme.onBackground,
            fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp)
        )
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val fit = remember(state.cards.size, maxWidth, maxHeight) { GridFit.of(state.cards.size, maxWidth.value, maxHeight.value, TILE_GAP) }
            TileRows(state.cards, fit) { index, card -> MemoryCard(card, index, fit.side, peek || state.isFaceUp(index), card.id in state.solved) { flip(index) } }
        }
    }
}

@Composable
private fun MemoryCard(card: QuizCard, index: Int, side: Float, faceUp: Boolean, solved: Boolean, onClick: () -> Unit) {
    val turn by animateFloatAsState(if (faceUp) 180f else 0f, tween(320), label = "turn")
    val label = stringResource(R.string.quiz_option, index + 1)
    val shape = MaterialTheme.shapes.large
    Box(
        Modifier.size(side.dp)
            .graphicsLayer { rotationY = turn; cameraDistance = 12f * density; alpha = if (solved) 0.75f else 1f }
            .clip(shape)
            .semantics { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        if (turn > 90f) {
            // the back of the turning card would be mirrored, so it is turned once more
            CardArtView(
                card, targetPx = PLAY_IMAGE_PX,
                modifier = Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }
                    .border(if (solved) 5.dp else 1.dp, if (solved) Brand.StatusGreen else MaterialTheme.colorScheme.outline, shape)
            )
        } else {
            Box(Modifier.fillMaxSize().background(Brand.SurpriseBrush), contentAlignment = Alignment.Center) {
                AppLogo(Modifier.size((side * 0.6f).dp))
            }
        }
    }
}
