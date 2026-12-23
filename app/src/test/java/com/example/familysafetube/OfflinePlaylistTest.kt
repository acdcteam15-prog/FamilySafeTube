package com.example.familysafetube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OfflinePlaylistTest {
    private val videos = (1..8).map { "/files/videos_song_$it.mp4" }

    @Test fun shuffleOffKeepsNameOrderAndStartsAtTheChosenVideo() {
        assertEquals(OfflinePlaylist.Playlist(videos, 0), OfflinePlaylist.build(videos, shuffle = false))
        assertEquals(OfflinePlaylist.Playlist(videos, 3), OfflinePlaylist.build(videos, shuffle = false, first = videos[3]))
        assertEquals(0, OfflinePlaylist.build(videos, shuffle = false, first = "/gone.mp4").start)
    }

    @Test fun shuffleOnPlaysEveryVideoOnceWithTheChosenOneFirst() {
        val list = OfflinePlaylist.build(videos, shuffle = true, first = videos[5], random = Random(1))
        assertEquals(0, list.start)
        assertEquals(videos[5], list.paths.first())
        assertEquals(videos.sorted(), list.paths.sorted())
    }

    @Test fun shuffleOnChangesTheOrder() {
        val list = OfflinePlaylist.build(videos, shuffle = true, random = Random(1))
        assertFalse(list.paths == videos)
        assertEquals(videos.sorted(), list.paths.sorted())
    }

    @Test fun onlyFinishedVideoFilesArePlayable() {
        assertTrue(OfflinePlaylist.isPlayable("videos_a.MP4", 5_000))
        assertFalse(OfflinePlaylist.isPlayable("videos_a.mp4.tmp", 5_000))
        assertFalse(OfflinePlaylist.isPlayable("videos_a.mp4", 10))
        assertFalse(OfflinePlaylist.isPlayable("videos_notes.txt", 5_000))
    }

    @Test fun titleDropsPrefixAndExtension() {
        assertEquals("Happy song", OfflinePlaylist.title("/files/videos_happy_song.mp4"))
    }
}
