package com.cleartune.app.player

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.cleartune.core.datastore.ChartPreferences
import com.cleartune.core.datastore.ChartSettings
import com.cleartune.core.model.MusicChart
import com.cleartune.core.model.accountStorageKey
import com.cleartune.core.network.ChartApi
import com.cleartune.core.player.PlaybackStatus
import com.cleartune.core.player.PlayerConnection
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt in with instrumentation argument liveCharts=true. Default regression runs stay offline. */
class PublicChartPlaybackTest {
    @Test fun bilibiliChartAudioAdvancesInPlaybackService() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveCharts") == "true")
        val instrument = InstrumentationRegistry.getInstrumentation()
        val context = instrument.targetContext
        val account = accountStorageKey("https://example.invalid/", UUID.randomUUID().toString())
        val prefs = ChartPreferences(context, account)
        val tag = ChartApi().load(MusicChart.HOT).firstNotNullOf { it.direct() }
        val song = tag.externalSong()
        val url = Uri.Builder().scheme("ctchart").authority(account).appendPath(tag.source.name).appendPath(tag.sourceId).build()
        var connection: PlayerConnection? = null
        try {
            prefs.save(ChartSettings(enabled = true))
            instrument.runOnMainSync {
                connection = PlayerConnection(context).apply { setQueue(listOf(song), 0, mapOf(song.id to url.toString())) }
            }
            runBlocking { withTimeout(45_000) {
                while (true) {
                    val state = connection!!.state.value
                    check(state.status != PlaybackStatus.ERROR) { state.errorMessage.orEmpty() }
                    if (state.positionMs > 1000 && state.status == PlaybackStatus.PLAYING) {
                        assertEquals(tag, state.currentSong?.chart)
                        break
                    }
                    delay(100)
                }
            } }
        } finally {
            instrument.runOnMainSync { connection?.clear(); connection?.release() }
            context.deleteSharedPreferences("charts_$account")
        }
    }
}
