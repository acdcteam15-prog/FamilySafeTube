package com.example.familysafetube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BrainGamesTest {
    private val questionKinds = BrainKind.values().filter { it != BrainKind.MEMORY }

    @Test fun everyQuestion_hasItsAnswerOnce_andNoChoiceTwice() {
        for (kind in questionKinds) for (level in QuizLevel.values()) repeat(300) { seed ->
            val q = BrainEngine.question(kind, level, random = Random(seed))
            assertEquals(1, q.options.count { it.id == q.answer.id })
            assertEquals("$kind $level", q.options.size, q.options.map { it.id }.distinct().size)
            assertTrue(q.options.size in 2..4)
            for (lang in QuizLang.values()) assertTrue(q.ask(lang).isNotBlank())
        }
    }

    @Test fun sameAnswer_neverTwiceInARow() {
        for (kind in questionKinds) for (level in QuizLevel.values()) {
            var last: String? = null
            repeat(200) { seed ->
                val q = BrainEngine.question(kind, level, last, Random(seed))
                assertTrue("$kind $level", q.answer.id != last)
                last = q.answer.id
            }
        }
    }

    @Test fun colours_thatLookAlike_areNeverTogether() {
        val family = BrainContent.colours.associate { "color_${it.key}" to it.family }
        repeat(500) { seed ->
            val q = BrainEngine.question(BrainKind.COLORS, QuizLevel.OLDER, random = Random(seed))
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.map { family.getValue(it.id) }.distinct().size)
        }
    }

    @Test fun shapes_haveDifferentColours_andNoLookAlikes() {
        repeat(500) { seed ->
            val shapes = BrainEngine.question(BrainKind.SHAPES, QuizLevel.OLDER, random = Random(seed)).options.map { it.art as CardArt.Shape }
            assertEquals(4, shapes.size)
            assertEquals(4, shapes.map { it.rgb }.distinct().size)
            for (a in shapes) for (b in shapes) assertFalse(BrainContent.areAlike(a.kind, b.kind))
        }
    }

    @Test fun howMany_showsExactlyThatMany_withinTheLevel() {
        for (level in QuizLevel.values()) repeat(300) { seed ->
            val q = BrainEngine.question(BrainKind.HOW_MANY, level, random = Random(seed))
            assertEquals((q.answer.art as CardArt.Glyph).text.toInt(), q.show.size)
            assertTrue(q.show.size in 1..BrainEngine.countingMax(level))
            assertEquals(BrainEngine.optionCount(level), q.options.size)
        }
    }

    private fun groupOf(card: QuizCard) =
        BrainContent.groups.entries.first { g -> g.value.any { BrainContent.thingCard(it).id == card.id.substringBefore('#') } }.key

    @Test fun oddOneOut_onlyTheAnswerIsFromAnotherGroup() {
        for (level in QuizLevel.values()) repeat(300) { seed ->
            val q = BrainEngine.question(BrainKind.ODD_ONE_OUT, level, random = Random(seed))
            assertTrue(q.options.size >= 3)
            val others = q.options.filter { it.id != q.answer.id }.map { groupOf(it) }.distinct()
            assertEquals(1, others.size)
            assertTrue(groupOf(q.answer) != others.single())
        }
    }

    @Test fun whatsNext_continuesTheRow_andTheAnswerIsNotAlwaysTheFirst() {
        for (level in QuizLevel.values()) {
            val places = HashSet<Int>()
            repeat(400) { seed ->
                val q = BrainEngine.question(BrainKind.WHATS_NEXT, level, random = Random(seed))
                assertEquals(null, q.show.last())
                val ids = q.show.dropLast(1).map { it!!.id }
                // the row repeats with some period, and the answer keeps that period going
                val full = ids + q.answer.id
                val period = (2..3).first { p -> full.indices.all { it < p || full[it] == full[it - p] } && full.size > p }
                places.add(ids.size % period)
                assertTrue(ids.size + 1 <= 7)
                assertTrue(ids.toSet().all { id -> q.options.any { it.id == id } } || q.options.size == 3)
            }
            assertTrue("$level $places", places.size >= 2)
        }
    }

    @Test fun article_doublesSunLetters() {
        assertEquals("ال" + "أَحْمَر", BrainContent.withArticle("أَحْمَر"))
        assertEquals("القَلْب", BrainContent.withArticle("قَلْب"))
        assertEquals("الد\u0651ائِرَة", BrainContent.withArticle("دائِرَة"))
    }

    // ── memory ──
    private fun pic(id: String) = QuizCard(id, "/p/$id.png", id.substringAfter('_'), id, id.substringAfter('_'), true, false, null, null, null, null)

    @Test fun memoryBoard_hasEveryPictureTwice() {
        for (level in QuizLevel.values()) for (pictures in listOf(emptyList(), listOf(pic("animals_lion")), (1..20).map { pic("animals_a$it") })) {
            val b = BrainEngine.memoryBoard(level, pictures, Random(3))
            assertEquals(BrainEngine.memoryPairs(level) * 2, b.cards.size)
            assertTrue(b.cards.groupBy { it.id }.values.all { it.size == 2 })
        }
    }

    @Test fun memoryBoard_usesTheParentsPicturesFirst_fromDifferentFolders() {
        val pictures = (1..5).map { pic("animals_a$it") } + (1..5).map { pic("fruit_f$it") }
        val b = BrainEngine.memoryBoard(QuizLevel.BABY, pictures, Random(1))
        assertEquals(setOf("animals", "fruit"), b.cards.map { it.category }.toSet())
    }

    @Test fun memory_flipMatchMissDone() {
        val a = pic("x_a"); val b = pic("x_b")
        var s = MemoryState(listOf(a, b, a, b))
        s = s.flip(0).let { assertEquals(MemoryEvent.FIRST, it.second); it.first }
        assertEquals(MemoryEvent.IGNORED, s.flip(0).second)
        s = s.flip(1).let { assertEquals(MemoryEvent.MISS, it.second); it.first }
        assertTrue(s.isFaceUp(0) && s.isFaceUp(1))
        assertEquals("no third card while two are open", MemoryEvent.IGNORED, s.flip(2).second)
        s = s.close()
        assertFalse(s.isFaceUp(0))
        s = s.flip(0).first.flip(2).let { assertEquals(MemoryEvent.MATCH, it.second); it.first }
        assertTrue(s.isFaceUp(0) && s.isFaceUp(2))
        assertEquals(MemoryEvent.IGNORED, s.flip(0).second)
        s = s.flip(1).first.flip(3).let { assertEquals(MemoryEvent.DONE, it.second); it.first }
        assertTrue(s.isDone); assertEquals(3, s.turns)
        assertEquals(MemoryEvent.IGNORED, s.flip(9).second)
    }

    @Test fun everyThing_isInTheStickerAlbum() {
        val album = ConnectContent.allCards(emptyList()).map { it.id }.toSet()
        for (t in BrainContent.things) assertTrue(t.key, BrainContent.thingCard(t).id in album)
    }
}
