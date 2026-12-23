package com.example.familysafetube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ConnectTest {
    private fun build(kind: MatchKind, n: Int, seed: Int, pictures: List<QuizCard> = emptyList()) =
        MatchBuilder.build(kind, pictures, emptyList(), emptyList(), emptyList(), QuizLang.AR, n, Random(seed))

    private fun face(card: QuizCard) = card.art

    @Test fun everyConnectGame_buildsBoards_withNothingDoubled() {
        for (kind in MatchKind.CONNECT) repeat(200) { seed ->
            val b = build(kind, 4, seed)
            assertNotNull(kind.name, b); b!!
            assertEquals(4, b.pairs.size)
            assertEquals(4, b.pairs.map { it.id }.distinct().size)
            assertEquals("$kind left", 4, b.pairs.map { face(it.left) }.distinct().size)
            assertEquals("$kind right", 4, b.pairs.map { face(it.right) }.distinct().size)
        }
    }

    @Test fun everyPair_hasASentenceInBothLanguages() {
        for (kind in MatchKind.CONNECT) {
            for (pair in ConnectContent.pairs(kind, emptyList(), 100, Random(1))) {
                for (lang in QuizLang.values()) assertTrue(!ConnectContent.sentence(kind, pair.id, lang).isNullOrBlank())
            }
        }
        assertNull(ConnectContent.sentence(MatchKind.ANIMAL_FOOD, "p_nothing", QuizLang.EN))
    }

    @Test fun parentsPicture_replacesTheEmoji_butNeverInAShadow() {
        val photo = QuizCard("animals_cow", "/p/cow.png", "Cow", "بقرة", "Cow", true, false, "cow", null, "me.snd", null)
        val cow = Thing("cow", "🐮", "بَقَرَة", "Cow")
        val shown = ConnectContent.card(cow, listOf(photo))
        assertEquals(CardArt.Picture("/p/cow.png"), shown.art)
        assertEquals("me.snd", shown.voiceArFile)
        assertTrue(ConnectContent.card(cow, listOf(photo), shadow = true).art is CardArt.Emoji)
        assertTrue(ConnectContent.card(cow, listOf(photo.copy(enabled = false))).art is CardArt.Emoji)
    }

    @Test fun classicGame_neverPicksAConnectKind() {
        assertTrue(MatchBuilder.possibleKinds(emptyList(), emptyList(), QuizLang.AR).none { it in MatchKind.CONNECT })
    }

    @Test fun drawnLine_matches_missesAndIgnoresSameSide() {
        val state = MatchState(build(MatchKind.ANIMAL_FOOD, 3, 5)!!)
        val (a, b) = state.board.pairs.map { it.id }
        assertEquals(MatchEvent.MATCHED, state.connect(MatchSide.LEFT to a, MatchSide.RIGHT to a).second)
        assertEquals(MatchEvent.MATCHED, state.connect(MatchSide.RIGHT to a, MatchSide.LEFT to a).second)
        assertEquals(MatchEvent.WRONG, state.connect(MatchSide.LEFT to a, MatchSide.RIGHT to b).second)
        assertEquals(MatchEvent.IGNORED, state.connect(MatchSide.LEFT to a, MatchSide.LEFT to b).second)
    }

    @Test fun layout_fitsTheScreen_andFindsTiles() {
        for ((w, h) in listOf(328f to 520f, 360f to 640f, 800f to 1100f, 900f to 320f)) for (n in 2..4) {
            val l = ConnectLayout.of(w, h, n)
            assertTrue(l.leftX >= 0f && l.rightX + l.side <= w + 0.5f)
            assertTrue(l.rightX - (l.leftX + l.side) >= 60f)
            assertTrue(l.y(n - 1) + l.side <= h + 0.5f)
            assertEquals(MatchSide.LEFT to 0, l.tileAt(l.leftX + 1, l.y(0) + 1))
            assertEquals(MatchSide.RIGHT to n - 1, l.tileAt(l.rightX + l.side / 2, l.y(n - 1) + l.side / 2))
            assertNull(l.tileAt(l.leftX + l.side + 10, l.y(0) + 1))
        }
    }
}
