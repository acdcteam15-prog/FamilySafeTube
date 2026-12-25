package com.example.familysafetube

import kotlin.random.Random

data class CardStats(val shown: Int = 0, val correct: Int = 0, val wrong: Int = 0) {
    fun record(correct: Boolean) = copy(
        shown = shown + 1,
        correct = this.correct + if (correct) 1 else 0,
        wrong = wrong + if (correct) 0 else 1
    )
}

data class QuizQuestion(
    /** The correct answer (always one of [options]). */
    val target: QuizCard,
    val options: List<QuizCard>,
    val mode: QuizMode = QuizMode.HEAR_NAME,
    /** LETTER_TO_WORD: the letter being asked about (shown and spoken; the answer is an object that starts with it). */
    val promptCard: QuizCard? = null,
    /** WORD_TO_LETTER: the object shown and spoken (the answer is the letter it starts with). */
    val stimulus: QuizCard? = null
) {
    /** The card the child "learns" from a correct answer (used for stickers): the object, not the letter. */
    val learnedCard: QuizCard get() = stimulus ?: target
}

/**
 * Picks questions. Pure and deterministic given a [Random], so it is fully unit-tested.
 *
 *  - Only enabled cards, and never two pictures with the same label in one question.
 *  - Picture choices come from DIFFERENT folders (an animal, a fruit, a shape), and the next question starts
 *    from another folder. Letter and number tiles keep choices from their own deck, or they would be too easy.
 *  - Words the child gets wrong come back more often; words just asked are skipped.
 *  - After several misses in a row the question gets easier (2 pictures instead of 3).
 */
object QuizEngine {
    const val MAX_OPTIONS = 3
    const val MIN_OPTIONS = 2
    private const val MISSES_BEFORE_EASIER = 3
    const val RECENT_SIZE = 3
    /** A starred "word of the week" is this many times more likely to be asked. */
    const val FOCUS_BOOST = 3.0

    fun playableCards(cards: List<QuizCard>): List<QuizCard> =
        cards.filter { it.enabled }.distinctBy { it.labelEn.lowercase() }

    fun isPlayable(cards: List<QuizCard>): Boolean = playableCards(cards).size >= MIN_OPTIONS

    fun optionCount(consecutiveMisses: Int): Int =
        if (consecutiveMisses >= MISSES_BEFORE_EASIER) MIN_OPTIONS else MAX_OPTIONS

    /** Pictures per question for a level: Baby always 2; others drop to 2 after enough misses in a row. */
    fun optionCount(consecutiveMisses: Int, level: QuizLevel): Int =
        if (consecutiveMisses >= level.missesBeforeEasier) MIN_OPTIONS else level.options.coerceIn(MIN_OPTIONS, MAX_OPTIONS)

    /** Unseen cards weigh 1; each miss adds, each success subtracts a little (never below 0.3). */
    fun weight(stats: CardStats?): Double {
        val s = stats ?: CardStats()
        return (1.0 + 1.5 * s.wrong - 0.3 * s.correct).coerceAtLeast(0.3)
    }

    fun pick(
        cards: List<QuizCard>,
        stats: Map<String, CardStats>,
        recentIds: List<String>,
        optionCount: Int,
        random: Random = Random.Default,
        /** Chance (0..1) that a card WITH a sound is asked as a sound-only question. 0 = never. */
        soundOnlyChance: Double = 0.0
    ): QuizQuestion? {
        val pool = playableCards(cards)
        if (pool.size < MIN_OPTIONS) return null

        val targets = pool.filter { it.id !in recentIds }.ifEmpty { pool }
        val lastFolder = recentIds.lastOrNull()?.substringBefore('_')
        val fromOtherFolders = targets.filter { it.category != lastFolder }.ifEmpty { targets }
        val target = weightedPick(pickFolder(fromOtherFolders, stats, random), stats, random)

        val wanted = optionCount.coerceIn(MIN_OPTIONS, MAX_OPTIONS)
        val distractors = distractors(pool, target, wanted - 1, random)
        val mode = if (soundOnlyChance > 0.0 && target.hasSound && random.nextDouble() < soundOnlyChance) QuizMode.HEAR_SOUND
                   else QuizMode.HEAR_NAME
        return QuizQuestion(target, (distractors + target).shuffled(random), mode)
    }

    private fun cardWeight(card: QuizCard, stats: Map<String, CardStats>) =
        weight(stats[card.id]) * (if (card.focus) FOCUS_BOOST else 1.0)

    /** Every folder gets its turn, however many pictures it has (a big folder no longer takes over). */
    private fun pickFolder(cards: List<QuizCard>, stats: Map<String, CardStats>, random: Random): List<QuizCard> {
        val folders = cards.groupBy { it.category }.values.toList()
        if (folders.size <= 1) return cards
        val weights = folders.map { f -> f.sumOf { cardWeight(it, stats) } / f.size }
        var r = random.nextDouble() * weights.sum()
        for (i in folders.indices) {
            r -= weights[i]
            if (r <= 0) return folders[i]
        }
        return folders.last()
    }

    /**
     * True when both cards would be a right answer to the same question: the same spoken name ("hen" and "chicken" are
     * both "دجاجة", the letters B and P are both "بي") or the same animal sound (dog and puppy).
     */
    fun soundsLike(a: QuizCard, b: QuizCard): Boolean {
        fun norm(s: String) = Phonics.stripMarks(s).lowercase()
        val sound = a.soundFile ?: a.builtInSoundKey
        return norm(a.nameAr) == norm(b.nameAr) || norm(a.nameEn) == norm(b.nameEn) ||
            (sound != null && sound == (b.soundFile ?: b.builtInSoundKey))
    }

    private fun distractors(pool: List<QuizCard>, target: QuizCard, count: Int, random: Random): List<QuizCard> {
        val all = pool.filter { it.id != target.id }.shuffled(random)
        val others = all.filterNot { soundsLike(it, target) }.ifEmpty { all }
        // drawn tiles (letters, numbers, dots): choices from the same deck
        if (target.art !is CardArt.Picture) {
            val sameDeck = others.filter { it.category == target.category }
            if (sameDeck.size >= count) return sameDeck.take(count)
        }
        // pictures: one per folder first, then fill up from whatever is left
        val pictureFirst = others.sortedBy { if (it.art is CardArt.Picture) 0 else 1 }     // stable: keeps the shuffle
        val onePerFolder = pictureFirst.filter { it.category != target.category }.distinctBy { it.category }
        val rest = pictureFirst.filter { it !in onePerFolder }.sortedBy { if (it.category != target.category) 0 else 1 }
        return (onePerFolder + rest).take(count)
    }

    private fun weightedPick(cards: List<QuizCard>, stats: Map<String, CardStats>, random: Random): QuizCard {
        val weights = cards.map { cardWeight(it, stats) }
        var r = random.nextDouble() * weights.sum()
        for (i in cards.indices) {
            r -= weights[i]
            if (r <= 0) return cards[i]
        }
        return cards.last()
    }
}
