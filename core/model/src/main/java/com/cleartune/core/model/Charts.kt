package com.cleartune.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.abs

enum class MusicSource(val label: String) {
    BILI("哔哩哔哩"), AUDIUS("Audius"), JAMENDO("Jamendo"),
    LISTEN("ListenBrainz"), LAST("Last.fm"), LIBRARY("私人曲库");

    companion object {
        val streaming = listOf(BILI, AUDIUS, JAMENDO)
    }
}

enum class MusicChart(val source: MusicSource, val title: String) {
    HOT(MusicSource.BILI, "热歌榜"),
    TRENDING(MusicSource.AUDIUS, "趋势榜"),
    WEEK(MusicSource.JAMENDO, "本周热门"),
    REMIX(MusicSource.BILI, "二创榜"),
    MONTH(MusicSource.JAMENDO, "本月热门"),
    GLOBAL(MusicSource.LISTEN, "全球周榜"),
    TOP(MusicSource.LAST, "热门单曲");

    val label get() = "${source.label} · $title"
}

/** Only stable recording identifiers belong in the queue. Stream URLs expire. */
@Serializable
data class ChartEntry(
    val board: MusicChart,
    val key: String,
    val title: String,
    val artist: String,
    val duration: Long = 0,
    val artwork: String? = null,
    val directId: String? = null,
    val album: String = "",
    val videoTitle: String = "",
    val uploader: String = "",
) {
    val identity get() = "${board.name}:$key"
    fun direct() = directId?.takeIf { board.source in MusicSource.streaming && it.isNotBlank() }?.let {
        ChartVersion(this, board.source, it, videoTitle.ifBlank { title }, uploader.ifBlank { artist }, duration, artwork)
    }
}

@Serializable
data class ChartVersion(
    val entry: ChartEntry,
    val source: MusicSource,
    val sourceId: String,
    val title: String,
    val artist: String,
    val seconds: Long,
    val artwork: String? = null,
) {
    val external get() = source != MusicSource.LIBRARY
    fun encode(): String = Json.encodeToString(serializer(), this)
    fun externalSong(): Song {
        require(source in MusicSource.streaming && sourceId.isNotBlank())
        return Song(
            id = "ct-chart:${entry.identity}:${source.name}:$sourceId",
            title = title, artistName = artist, albumName = entry.board.label,
            durationSeconds = seconds, chart = this,
        )
    }

    companion object {
        fun decode(value: String?): ChartVersion? = value?.let {
            runCatching { Json.decodeFromString(serializer(), it) }.getOrNull()
        }

    }
}

fun Song.fromChart(entry: ChartEntry): Song {
    require(!external && !isRadio && !id.startsWith("device:"))
    return copy(chart = ChartVersion(entry, MusicSource.LIBRARY, id, title, artistName, durationSeconds))
}

private fun normalized(value: String) = value.trim().lowercase(Locale.ROOT)
fun ChartEntry.matches(name: String, performer: String, seconds: Long): Boolean =
    artist.isNotBlank() && normalized(title) == normalized(name) && normalized(artist) == normalized(performer) &&
        (duration <= 0 || seconds <= 0 || abs(duration - seconds) <= 3)

fun ChartEntry.libraryMatches(songs: List<Song>): List<Song> = songs.filter {
    !it.external && !it.isRadio && !it.id.startsWith("device:") && matches(it.title, it.artistName, it.durationSeconds)
}.map { it.fromChart(this) }

enum class MusicQueue { LIBRARY, CHART }

val Song.musicQueue get() = if (chart != null || external) MusicQueue.CHART else MusicQueue.LIBRARY
val Song.queueForActions: MusicQueue? get() = musicQueue.takeUnless { isRadio || id.startsWith("device:") }
val Song?.nextSongQueue: MusicQueue? get() = if (this == null || isRadio) MusicQueue.LIBRARY else queueForActions
fun List<Song>.allowsServerQueue(): Boolean = none { it.musicQueue == MusicQueue.CHART || it.isRadio || it.id.startsWith("device:") }
