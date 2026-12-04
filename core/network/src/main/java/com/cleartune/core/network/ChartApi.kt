package com.cleartune.core.network

import com.cleartune.core.model.ChartEntry
import com.cleartune.core.model.ChartVersion
import com.cleartune.core.model.MusicChart
import com.cleartune.core.model.MusicSource
import kotlinx.serialization.json.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

private fun JsonObject.chartText(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()
private fun JsonObject.chartNumber(key: String) = chartText(key).toLongOrNull() ?: 0L
private fun JsonObject.chartObject(key: String) = get(key) as? JsonObject ?: JsonObject(emptyMap())
private fun JsonObject.chartRows(key: String) = (get(key) as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

/** Safe to display. Platform error bodies can contain the supplied credential or request URL. */
class ChartPlatformException(val source: MusicSource, val code: Int) : IOException(when (source to code) {
    MusicSource.JAMENDO to 5 -> "Jamendo Client ID 无效，请检查平台接口配置"
    MusicSource.JAMENDO to 11 -> "Jamendo 应用已暂停，请检查开发者账号或更换 Client ID"
    MusicSource.LAST to 10 -> "Last.fm API Key 无效，请检查平台接口配置"
    MusicSource.LAST to 26 -> "Last.fm API Key 已暂停，请检查开发者账号"
    MusicSource.JAMENDO to 6, MusicSource.LAST to 29 -> "${source.label} 请求过于频繁，请稍后重试"
    else -> "${source.label} 请求失败（错误码 $code）"
})

private fun JsonObject.checked(source: MusicSource): JsonObject {
    val code = when (source) {
        MusicSource.JAMENDO -> chartObject("headers").chartText("code")
        MusicSource.LAST -> chartText("error")
        else -> ""
    }.toIntOrNull()
    if (code != null && code != 0) throw ChartPlatformException(source, code)
    return this
}
private fun String.image(): String? {
    val url = if (startsWith("//")) "https:$this" else replaceFirst("http://", "https://")
    return url.takeIf { it.startsWith("https://") }
}

class ChartApi(private val request: (String) -> JsonObject = ::publicMusicRequest) {
    private val bili = "https://api.bilibili.com/x"
    private val audius = "https://api.audius.co/v1/tracks"
    private val jamendo = "https://api.jamendo.com/v3.0/tracks/"

    fun load(board: MusicChart, key: String = ""): List<ChartEntry> {
        val result = when (board) {
            MusicChart.HOT, MusicChart.REMIX -> {
                val base = "$bili/copyright-music-publicity/toplist"
                val type = if (board == MusicChart.HOT) 1 else 3
                val periods = request("$base/all_period?list_type=$type").chartObject("data").chartObject("list")
                val period = periods.keys.flatMap { periods.chartRows(it) }.maxByOrNull { it.chartNumber("publish_time") }
                val id = period?.chartNumber("ID")?.takeIf { it > 0 } ?: throw IOException("榜单期数不可用")
                request("$base/music_list?list_id=$id").chartObject("data").chartRows("list")
                    .sortedBy { it.chartNumber("rank") }.mapNotNull { biliEntry(board, it) }
            }
            MusicChart.TRENDING -> request("$audius/trending?time=week&limit=50&app_name=ClearTune")
                .chartRows("data").map { audiusEntry(it) }
            MusicChart.WEEK, MusicChart.MONTH -> {
                val period = if (board == MusicChart.WEEK) "week" else "month"
                jamendoRows(key, "order", "popularity_$period").map { jamendoEntry(board, it) }
            }
            MusicChart.GLOBAL -> request("https://api.listenbrainz.org/1/stats/sitewide/recordings?range=week&count=50")
                .chartObject("payload").chartRows("recordings").map {
                    val title = it.chartText("track_name")
                    val artist = it.chartText("artist_name")
                    val key = it.chartText("recording_mbid").ifBlank { "name:${artist.length}:$artist$title" }
                    ChartEntry(board, key, title, artist, album = it.chartText("release_name"))
                }
            MusicChart.TOP -> {
                require(key.isNotBlank()) { "请在排行榜设置中填写 Last.fm API Key" }
                val url = "https://ws.audioscrobbler.com/2.0/?method=chart.gettoptracks&format=json&limit=50"
                request(query(url, "api_key", key)).checked(MusicSource.LAST).chartObject("tracks").chartRows("track").map {
                    ChartEntry(board, it.chartText("mbid").ifBlank { it.chartText("url") }, it.chartText("name"),
                        it.chartObject("artist").chartText("name"), it.chartNumber("duration"))
                }
            }
        }
        return result.filter { it.key.isNotBlank() && it.title.isNotBlank() }.distinctBy { it.key }
            .ifEmpty { throw IOException("榜单暂无可用数据") }
    }

    private fun biliEntry(board: MusicChart, item: JsonObject): ChartEntry? {
        val key = item.chartText("music_id")
        if (key.isBlank()) return null
        val video = item.chartRows("arc_list").firstOrNull()
        val bvid = video?.chartText("bvid") ?: item.chartText("creation_bvid")
        val cid = video?.chartNumber("first_cid") ?: item.chartNumber("creation_first_cid")
        val title = video?.chartText("title") ?: item.chartText("creation_title")
        val song = item.chartText("music_title")
        val artist = item.chartText("singer")
        val ref = if (bvid.startsWith("BV") && cid > 0) "$bvid:$cid" else null
        // The chart points at a creator's video, which can be a cover or an unrelated clip.
        val entry = ChartEntry(board, key, song, artist, item.chartNumber("creation_duration"),
            item.chartText("mv_cover").image() ?: video?.chartText("cover")?.image() ?: item.chartText("creation_cover").image(),
            ref, item.chartText("album"), title, video?.chartText("up_name") ?: item.chartText("creation_nickname"))
        return entry
    }

    private fun audiusEntry(item: JsonObject): ChartEntry {
        val id = item.chartText("id")
        val allowed = item.chartText("is_streamable") != "false" && item.chartText("is_stream_gated") != "true" &&
            item.chartText("is_available") != "false" && item.chartText("is_delete") != "true"
        return ChartEntry(MusicChart.TRENDING, id, item.chartText("title"), item.chartObject("user").chartText("name"),
            item.chartNumber("duration"), item.chartObject("artwork").chartText("480x480").image(), id.takeIf { allowed })
    }

    private fun jamendoEntry(board: MusicChart, item: JsonObject): ChartEntry {
        val id = item.chartText("id")
        return ChartEntry(board, id, item.chartText("name"), item.chartText("artist_name"), item.chartNumber("duration"),
            item.chartText("image").image(), id.takeIf { item.chartText("audio").isNotBlank() }, item.chartText("album_name"))
    }

    private fun jamendoRows(key: String, param: String, value: String): List<JsonObject> {
        require(key.isNotBlank()) { "请在排行榜设置中填写 Jamendo Client ID" }
        val url = query("$jamendo?format=json&limit=50&audioformat=mp32", "client_id", key)
        return request(query(url, param, value)).checked(MusicSource.JAMENDO).chartRows("results")
    }

    fun search(entry: ChartEntry, source: MusicSource, key: String): List<ChartVersion> {
        val term = "${entry.title} ${entry.artist}".trim()
        val result = when (source) {
            MusicSource.BILI -> request(query("$bili/web-interface/search/type?search_type=video", "keyword", term))
                .chartObject("data").chartRows("result").filter { it.chartNumber("is_pay") == 0L }.mapNotNull {
                    val id = it.chartText("bvid").takeIf { id -> id.startsWith("BV") } ?: return@mapNotNull null
                    val title = it.chartText("title").replace(Regex("<[^>]*>"), "")
                    val duration = it.chartText("duration").split(':').fold(0L) { total, part -> total * 60 + (part.toLongOrNull() ?: 0) }
                    ChartVersion(entry, source, id, title, it.chartText("author"), duration, it.chartText("pic").image())
                }
            MusicSource.AUDIUS -> request(query("$audius/search?limit=6&app_name=ClearTune", "query", term))
                .chartRows("data").mapNotNull { audiusEntry(it).direct()?.copy(entry = entry) }
            MusicSource.JAMENDO -> jamendoRows(key, "search", term)
                .mapNotNull { jamendoEntry(MusicChart.WEEK, it).direct()?.copy(entry = entry) }
            else -> emptyList()
        }
        return result.take(5)
    }

    /** Called by Media3 on its loading thread, including after an expired URL or a seek. */
    fun stream(source: MusicSource, id: String, key: String): String {
        val result = when (source) {
            MusicSource.AUDIUS -> {
                require(id.matches(Regex("[a-zA-Z0-9_-]+")))
                "$audius/$id/stream?app_name=ClearTune"
            }
            MusicSource.JAMENDO -> jamendoRows(key, "id", id).firstOrNull { it.chartText("id") == id }?.chartText("audio")
            MusicSource.BILI -> {
                val bv = id.substringBefore(':')
                require(bv.matches(Regex("BV[a-zA-Z0-9]+")))
                val cid = id.substringAfter(':', "").toLongOrNull()
                    ?: request("$bili/web-interface/view?bvid=$bv").chartObject("data").chartNumber("cid")
                if (cid <= 0) throw IOException("找不到对应分 P")
                val data = request("$bili/player/playurl?bvid=$bv&cid=$cid&fnval=16").chartObject("data")
                data.chartObject("dash").chartRows("audio").filter { it.chartText("mimeType").startsWith("audio/") }
                    .maxByOrNull { it.chartNumber("bandwidth") }?.let { it.chartText("baseUrl").ifBlank { it.chartText("base_url") } }
            }
            else -> null
        }
        return result?.takeIf { it.startsWith("https://") } ?: throw IOException("未提供可播放音轨")
    }

    /** Verify that the public stream actually returns bytes before replacing a playing item. */
    fun checkStream(source: MusicSource, id: String, key: String) {
        val probe = Request.Builder().url(stream(source, id, key)).header("Range", "bytes=0-0")
            .header("User-Agent", "ClearTune/1.6")
            .apply { if (source == MusicSource.BILI) header("Referer", "https://www.bilibili.com/") }.build()
        chartHttp.newCall(probe).execute().use {
            if (!it.isSuccessful || it.body.contentType()?.type in setOf("text", "image") ||
                it.body.source().exhausted()) throw IOException("音源暂时不可用")
        }
    }

    private fun query(base: String, key: String, value: String) =
        base.toHttpUrl().newBuilder().addQueryParameter(key, value).build().toString()
}

private val chartHttp by lazy {
    OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build()
}

private fun publicMusicRequest(url: String): JsonObject {
    val request = Request.Builder().url(url).header("User-Agent", "ClearTune/1.6 (https://github.com/itgou1/ClearTune)")
        .apply { if (url.startsWith("https://api.bilibili.com/")) header("Referer", "https://www.bilibili.com/") }
        .build()
    return chartHttp.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            val source = when (request.url.host) {
                "ws.audioscrobbler.com" -> MusicSource.LAST
                "api.jamendo.com" -> MusicSource.JAMENDO
                else -> null
            }
            if (source != null) {
                val body = response.peekBody(8192).string()
                runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull()?.checked(source)
            }
            throw IOException("平台响应 ${response.code}")
        }
        Json.parseToJsonElement(response.body.string()).jsonObject
    }
}
