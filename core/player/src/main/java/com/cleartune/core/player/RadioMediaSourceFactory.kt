package com.cleartune.core.player

import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource

/** Live manifests and segments must use the network directly, never the song cache. */
@UnstableApi
internal class RadioMediaSourceFactory private constructor(
    private val songFactory: DefaultMediaSourceFactory,
    private val radioFactory: DefaultMediaSourceFactory,
    private val chartFactory: DefaultMediaSourceFactory?,
) : MediaSource.Factory by songFactory {
    constructor(songDataSourceFactory: DataSource.Factory, radioDataSourceFactory: DataSource.Factory,
        charts: DataSource.Factory? = null) :
        this(DefaultMediaSourceFactory(songDataSourceFactory), DefaultMediaSourceFactory(radioDataSourceFactory),
            charts?.let { DefaultMediaSourceFactory(it) })

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        if (mediaItem.localConfiguration?.uri?.scheme == "ctchart") {
            return requireNotNull(chartFactory).createMediaSource(mediaItem)
        }
        return if (mediaItem.isRadioStream()) {
            // HLS rejects a custom cache key. Selecting the direct factory also keeps
            // all child requests (playlist refreshes, segments, keys) out of the cache.
            radioFactory.createMediaSource(mediaItem.buildUpon().setCustomCacheKey(null).build())
        } else {
            songFactory.createMediaSource(mediaItem)
        }
    }
}

@UnstableApi
internal fun MediaItem.isRadioStream(): Boolean =
    mediaMetadata.extras?.getBoolean("com.cleartune.song.is_radio", false) == true ||
        localConfiguration?.customCacheKey?.startsWith("cleartune:radio:") == true
