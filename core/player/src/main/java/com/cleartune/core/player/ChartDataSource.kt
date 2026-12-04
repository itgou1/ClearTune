package com.cleartune.core.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.cleartune.core.datastore.ChartPreferences
import com.cleartune.core.model.MusicSource
import com.cleartune.core.network.ChartApi
import okhttp3.OkHttpClient
import java.io.IOException

@UnstableApi
internal fun chartDataSource(context: Context): DataSource.Factory {
    val api = ChartApi()
    val upstream = OkHttpDataSource.Factory(OkHttpClient()).setUserAgent("ClearTune/1.6")
    return ResolvingDataSource.Factory(upstream) { spec ->
        try {
            val uri = spec.uri
            val account = requireNotNull(uri.host)
            require(uri.scheme == "ctchart" && account.matches(Regex("[0-9a-f]{64}")) && uri.pathSegments.size == 2)
            val source = MusicSource.valueOf(uri.pathSegments.first())
            val settings = ChartPreferences(context, account).read()
            if (!settings.accepts(source)) throw IOException("音源已关闭")
            val link = api.stream(source, uri.pathSegments.last(), settings.keyFor(source))
            val resolved = spec.withUri(Uri.parse(link))
            if (source == MusicSource.BILI) {
                resolved.withAdditionalHeaders(mapOf("Referer" to "https://www.bilibili.com/"))
            } else resolved
        } catch (error: IllegalArgumentException) {
            throw IOException("音源数据不可用", error)
        }
    }
}
