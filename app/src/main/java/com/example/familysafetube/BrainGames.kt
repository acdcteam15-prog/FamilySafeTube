package com.example.familysafetube

import kotlin.random.Random

/** The Thinking games. Everything is drawn or an emoji, so they work with no downloads. */
enum class BrainKind {
    /** Hear a colour, tap it. */
    COLORS,
    /** Hear a shape, tap it. */
    SHAPES,
    /** Count the things, tap the number. */
    HOW_MANY,
    /** Three things belong together, one does not. */
    ODD_ONE_OUT,
    /** Continue the row. */
    WHATS_NEXT,
    /** Turn two cards over and find the pairs (rules in [MemoryState]). */
    MEMORY
}

enum class ShapeKind { CIRCLE, SQUARE, TRIANGLE, STAR, HEART, RECTANGLE, DIAMOND }

/**
 * One question. [show] is what stands above the choices (a row to continue, things to count); a null in it is the empty
 * place with the question mark. [ask] is spoken; after a right answer the name of [answer] is said.
 */
data class BrainQuestion(
    val kind: BrainKind,
    val askAr: String,
    val askEn: String,
    val options: List<QuizCard>,
    val answer: QuizCard,
    val show: List<QuizCard?> = emptyList()
) {
    fun ask(lang: QuizLang): String = if (lang == QuizLang.AR) askAr else askEn
}

/** The words, colours and groups. Arabic is written with vowel marks so the phone voice says it correctly. */
object BrainContent {
    private fun card(id: String, ar: String, en: String, art: CardArt) = QuizCard(
        id = id, picturePath = "", labelEn = en, nameAr = ar, nameEn = en, enabled = true, needsArabicName = false,
        builtInSoundKey = null, soundFile = null, voiceArFile = null, voiceEnFile = null, art = art
    )

    /** [family]: colours a small child mixes up share a family and are never offered together. */
    class Colour(val key: String, val rgb: Long, val ar: String, val en: String, val family: Int)

    val colours = listOf(
        Colour("red", 0xFFE53935, "أَحْمَر", "Red", 1), Colour("pink", 0xFFF48FB1, "وَرْدِيّ", "Pink", 1),
        Colour("orange", 0xFFFB8C00, "بُرْتُقالِيّ", "Orange", 2), Colour("brown", 0xFF6D4C41, "بُنِّيّ", "Brown", 2),
        Colour("yellow", 0xFFFDD835, "أَصْفَر", "Yellow", 3), Colour("green", 0xFF43A047, "أَخْضَر", "Green", 4),
        Colour("blue", 0xFF1E88E5, "أَزْرَق", "Blue", 5), Colour("purple", 0xFF8E24AA, "بَنَفْسَجِيّ", "Purple", 5),
        Colour("black", 0xFF212121, "أَسْوَد", "Black", 6), Colour("white", 0xFFFFFFFF, "أَبْيَض", "White", 7)
    )
    /** The first colours a baby learns. */
    val easyColours = setOf("red", "yellow", "green", "blue")

    fun colourCard(c: Colour) = card("color_${c.key}", c.ar, c.en, CardArt.Shape(ShapeKind.CIRCLE, c.rgb))

    private val shapeNames = mapOf(
        ShapeKind.CIRCLE to ("دائِرَة" to "Circle"), ShapeKind.SQUARE to ("مُرَبَّع" to "Square"),
        ShapeKind.TRIANGLE to ("مُثَلَّث" to "Triangle"), ShapeKind.STAR to ("نَجْمَة" to "Star"),
        ShapeKind.HEART to ("قَلْب" to "Heart"), ShapeKind.RECTANGLE to ("مُسْتَطيل" to "Rectangle"),
        ShapeKind.DIAMOND to ("مُعَيَّن" to "Diamond")
    )
    /** Shapes too alike to stand in one question. */
    private val alike = listOf(setOf(ShapeKind.SQUARE, ShapeKind.RECTANGLE), setOf(ShapeKind.SQUARE, ShapeKind.DIAMOND))
    fun areAlike(a: ShapeKind, b: ShapeKind): Boolean = a != b && alike.any { a in it && b in it }

    fun shapeCard(s: ShapeKind, rgb: Long): QuizCard {
        val (ar, en) = shapeNames.getValue(s)
        return card("shape_${s.name.lowercase()}", ar, en, CardArt.Shape(s, rgb))
    }

    private const val SUN_LETTERS = "تثدذرزسشصضطظلن"

    /** "دائِرَة" -> "الدّائِرَة", "قَلْب" -> "القَلْب": the article, with the doubled sound a sun letter gets. */
    fun withArticle(word: String): String {
        val first = word.firstOrNull() ?: return word
        return if (first in SUN_LETTERS) "ال$first\u0651" + word.drop(1) else "ال$word"
    }

    // Groups for "which one is different?" and things to count and to put in a row
    private fun t(key: String, emoji: String, ar: String, en: String) = Thing(key, emoji, ar, en)
    val groups: Map<String, List<Thing>> = linkedMapOf(
        "animals" to listOf(
            t("dog", "🐶", "كَلْب", "Dog"), t("cat", "🐱", "قِطَّة", "Cat"), t("cow", "🐮", "بَقَرَة", "Cow"),
            t("rabbit", "🐰", "أَرْنَب", "Rabbit"), t("lion", "🦁", "أَسَد", "Lion"), t("elephant", "🐘", "فيل", "Elephant"),
            t("horse", "🐴", "حِصان", "Horse"), t("monkey", "🐵", "قِرْد", "Monkey")
        ),
        "fruit" to listOf(
            t("apple", "🍎", "تُفّاحَة", "Apple"), t("banana", "🍌", "مَوْز", "Banana"), t("grapes", "🍇", "عِنَب", "Grapes"),
            t("orange", "🍊", "بُرْتُقالَة", "Orange"), t("strawberry", "🍓", "فَراوْلَة", "Strawberry"), t("watermelon", "🍉", "بَطّيخ", "Watermelon")
        ),
        "vehicles" to listOf(
            t("car", "🚗", "سَيّارَة", "Car"), t("bus", "🚌", "حافِلَة", "Bus"), t("train", "🚂", "قِطار", "Train"),
            t("airplane", "✈️", "طائِرَة", "Airplane"), t("ship", "🚢", "سَفينَة", "Ship"), t("bicycle", "🚲", "دَرّاجَة", "Bicycle")
        ),
        "clothes" to listOf(
            t("shirt", "👕", "قَميص", "Shirt"), t("trousers", "👖", "بَنْطَلون", "Trousers"), t("dress", "👗", "فُسْتان", "Dress"),
            t("shoe", "👟", "حِذاء", "Shoe"), t("cap", "🧢", "قُبَّعَة", "Cap")
        ),
        "toys" to listOf(
            t("ball", "⚽", "كُرَة", "Ball"), t("balloon", "🎈", "بالون", "Balloon"), t("trumpet", "🎺", "بوق", "Trumpet"),
            t("robot", "🤖", "روبوت", "Robot"), t("drum", "🥁", "طَبْلَة", "Drum")
        )
    )
    val things: List<Thing> = groups.values.flatten()

    /** The same picture card the Connect quiz makes, so a sticker won in one game counts in the other. */
    fun thingCard(thing: Thing): QuizCard = ConnectContent.card(thing, emptyList())
}

/** Builds questions. Pure and deterministic for a given [Random], so every rule is unit-tested. */
object BrainEngine {
    fun optionCount(level: QuizLevel): Int = when (level) { QuizLevel.BABY -> 2; QuizLevel.TODDLER -> 3; QuizLevel.OLDER -> 4 }
    fun countingMax(level: QuizLevel): Int = when (level) { QuizLevel.BABY -> 3; QuizLevel.TODDLER -> 5; QuizLevel.OLDER -> 10 }
    fun memoryPairs(level: QuizLevel): Int = when (level) { QuizLevel.BABY -> 2; QuizLevel.TODDLER -> 4; QuizLevel.OLDER -> 6 }

    /** [lastAnswer]: the id asked just before, so the same answer never comes twice in a row. */
    fun question(kind: BrainKind, level: QuizLevel, lastAnswer: String? = null, random: Random = Random.Default): BrainQuestion {
        var q = build(kind, level, random)
        repeat(20) { if (q.answer.id == lastAnswer) q = build(kind, level, random) }
        return q
    }

    private fun build(kind: BrainKind, level: QuizLevel, random: Random): BrainQuestion = when (kind) {
        BrainKind.COLORS -> colours(level, random)
        BrainKind.SHAPES -> shapes(level, random)
        BrainKind.HOW_MANY -> howMany(level, random)
        BrainKind.ODD_ONE_OUT -> oddOneOut(level, random)
        BrainKind.WHATS_NEXT -> whatsNext(level, random)
        BrainKind.MEMORY -> error("Memory has no questions, see MemoryState")
    }

    private fun colours(level: QuizLevel, random: Random): BrainQuestion {
        val pool = BrainContent.colours.filter { level != QuizLevel.BABY || it.key in BrainContent.easyColours }
        val picked = pool.shuffled(random).distinctBy { it.family }.take(optionCount(level))
        val answer = picked[random.nextInt(picked.size)]
        return BrainQuestion(
            BrainKind.COLORS, "أَيْنَ اللَّوْنُ ${BrainContent.withArticle(answer.ar)}؟", "Where is ${answer.en.lowercase()}?",
            picked.map { BrainContent.colourCard(it) }, BrainContent.colourCard(answer)
        )
    }

    private fun shapes(level: QuizLevel, random: Random): BrainQuestion {
        val pool = if (level == QuizLevel.BABY) listOf(ShapeKind.CIRCLE, ShapeKind.SQUARE, ShapeKind.STAR, ShapeKind.HEART)
                   else ShapeKind.values().toList()
        val picked = ArrayList<ShapeKind>()
        for (s in pool.shuffled(random)) {
            if (picked.size < optionCount(level) && picked.none { BrainContent.areAlike(it, s) }) picked.add(s)
        }
        // every shape gets its own colour, so the colour gives nothing away
        val colours = BrainContent.colours.filter { it.key != "white" && it.key != "black" }.shuffled(random)
        val cards = picked.mapIndexed { i, s -> BrainContent.shapeCard(s, colours[i].rgb) }
        val answer = cards[random.nextInt(cards.size)]
        return BrainQuestion(
            BrainKind.SHAPES, "أَيْنَ ${BrainContent.withArticle(answer.nameAr)}؟", "Where is the ${answer.nameEn.lowercase()}?", cards, answer
        )
    }

    private fun howMany(level: QuizLevel, random: Random): BrainQuestion {
        val max = countingMax(level)
        val count = random.nextInt(1, max + 1)
        val thing = BrainContent.things[random.nextInt(BrainContent.things.size)]
        val numbers = QuizDecks.deck(DeckId.NUMBERS)
        // the choices are neighbours of the right number, so it has to be counted
        val options = (1..max).filter { it != count }.shuffled(random).sortedBy { kotlin.math.abs(it - count) }
            .take(optionCount(level) - 1).plus(count).sorted().map { numbers[it - 1] }
        return BrainQuestion(
            BrainKind.HOW_MANY, "كَمْ عَدَدُها؟", "How many are there?", options, numbers[count - 1],
            show = List(count) { BrainContent.thingCard(thing) }
        )
    }

    private fun oddOneOut(level: QuizLevel, random: Random): BrainQuestion {
        val names = BrainContent.groups.keys.shuffled(random)
        val same = BrainContent.groups.getValue(names[0]).shuffled(random)
        val odd = BrainContent.thingCard(BrainContent.groups.getValue(names[1]).random(random))
        // with two pictures there is no "different one", so this game always shows at least three
        val n = maxOf(3, optionCount(level))
        val cards = if (level == QuizLevel.BABY) List(n - 1) { i -> BrainContent.thingCard(same[0]).let { it.copy(id = it.id + "#$i") } }
                    else same.take(n - 1).map { BrainContent.thingCard(it) }
        return BrainQuestion(BrainKind.ODD_ONE_OUT, "أَيُّها مُخْتَلِف؟", "Which one is different?", (cards + odd).shuffled(random), odd)
    }

    private fun whatsNext(level: QuizLevel, random: Random): BrainQuestion {
        val patterns = when (level) {
            QuizLevel.BABY -> listOf(listOf(0, 1))
            QuizLevel.TODDLER -> listOf(listOf(0, 1), listOf(0, 0, 1))
            QuizLevel.OLDER -> listOf(listOf(0, 0, 1), listOf(0, 1, 1), listOf(0, 1, 2))
        }
        val pattern = patterns[random.nextInt(patterns.size)]
        val things = BrainContent.things.shuffled(random).take(4).map { BrainContent.thingCard(it) }
        // at least one full turn and the start of the second; stopping anywhere in it keeps the answer unpredictable
        val length = pattern.size * 2 - random.nextInt(0, pattern.size)
        val full = List(length) { things[pattern[it % pattern.size]] }
        val answer = things[pattern[full.size % pattern.size]]
        val used = pattern.distinct().map { things[it] }
        val options = (used + things.filter { it !in used }).take(maxOf(used.size, optionCount(level).coerceAtMost(3)))
        return BrainQuestion(
            BrainKind.WHATS_NEXT, "ماذا يَأْتي بَعْدَ ذَلِك؟", "What comes next?", options.shuffled(random), answer, show = full + null
        )
    }

    /**
     * The cards of a memory board, each picture twice, shuffled. The parent's own pictures come first (one per folder in
     * turn, so they are easy to tell apart); emoji fill up when there are not enough.
     */
    fun memoryBoard(level: QuizLevel, pictures: List<QuizCard>, random: Random = Random.Default): MemoryState {
        val pairs = memoryPairs(level)
        val mine = ArrayList<QuizCard>()
        val folders = pictures.filter { it.enabled && it.art is CardArt.Picture }
            .distinctBy { it.labelEn.lowercase() }.shuffled(random).groupBy { it.category }.values.toList()
        var row = 0
        while (mine.size < pairs && folders.any { it.size > row }) {
            for (f in folders) if (mine.size < pairs && f.size > row) mine.add(f[row])
            row++
        }
        val taken = mine.map { it.nameEn.lowercase() }.toSet()
        val fill = BrainContent.things.filter { it.en.lowercase() !in taken }.shuffled(random).map { BrainContent.thingCard(it) }
        val faces = (mine + fill).take(pairs)
        return MemoryState((faces + faces).shuffled(random))
    }
}

enum class MemoryEvent { FIRST, MATCH, MISS, DONE, IGNORED }

/** A memory board: [cards] face down, up to two turned over ([open]), found ones stay visible ([solved] holds card ids). */
data class MemoryState(
    val cards: List<QuizCard>,
    val open: List<Int> = emptyList(),
    val solved: Set<String> = emptySet(),
    val turns: Int = 0
) {
    val isDone: Boolean get() = solved.size * 2 == cards.size
    fun isFaceUp(index: Int): Boolean = index in open || cards[index].id in solved

    fun flip(index: Int): Pair<MemoryState, MemoryEvent> {
        if (index !in cards.indices || open.size >= 2 || isFaceUp(index)) return this to MemoryEvent.IGNORED
        if (open.isEmpty()) return copy(open = listOf(index)) to MemoryEvent.FIRST
        val id = cards[index].id
        if (cards[open[0]].id != id) return copy(open = open + index, turns = turns + 1) to MemoryEvent.MISS
        val next = copy(open = emptyList(), solved = solved + id, turns = turns + 1)
        return next to (if (next.isDone) MemoryEvent.DONE else MemoryEvent.MATCH)
    }

    /** After a miss: both cards face down again. */
    fun close(): MemoryState = if (open.size == 2) copy(open = emptyList()) else this
}
