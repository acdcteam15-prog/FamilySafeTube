package com.example.familysafetube

import android.content.Context
import kotlin.random.Random

/** Which offline videos there are, and in what order they play (the ordering is pure and unit-tested). */
object OfflinePlaylist {
    private val EXTENSIONS = setOf("mp4", "mkv", "mov", "webm")

    data class Playlist(val paths: List<String>, val start: Int)

    /** A finished, non-empty video file (not an interrupted ".tmp" download). */
    fun isPlayable(name: String, length: Long): Boolean =
        name.substringAfterLast('.', "").lowercase() in EXTENSIONS && length > 1024L

    /** Local videos synced from Drive, sorted by name. */
    fun localVideos(context: Context): List<String> =
        SyncEngine.getLocalFiles(context, "videos")
            .filter { isPlayable(it.name, it.length()) }
            .sortedBy { it.name }
            .map { it.absolutePath }

    /** "videos_happy_song.mp4" is shown as "Happy song". */
    fun title(path: String): String =
        path.substringAfterLast('/').substringBeforeLast('.').substringAfter("_")
            .replace("_", " ").replaceFirstChar { it.uppercase() }

    /**
     * Shuffle off: name order, starting at [first] (or the beginning).
     * Shuffle on: a new random order each time, with [first] (if given) in front.
     */
    fun build(paths: List<String>, shuffle: Boolean, first: String? = null, random: Random = Random.Default): Playlist {
        if (!shuffle) return Playlist(paths, paths.indexOf(first).coerceAtLeast(0))
        if (first == null || first !in paths) return Playlist(paths.shuffled(random), 0)
        return Playlist(listOf(first) + (paths - first).shuffled(random), 0)
    }
}
