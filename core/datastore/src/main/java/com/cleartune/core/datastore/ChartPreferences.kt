package com.cleartune.core.datastore

import android.content.Context
import com.cleartune.core.model.ChartEntry
import com.cleartune.core.model.ChartVersion
import com.cleartune.core.model.MusicChart
import com.cleartune.core.model.MusicSource

data class ChartSettings(
    val enabled: Boolean = false,
    val visible: Set<MusicSource> = MusicChart.entries.map { it.source }.toSet(),
    val providers: Set<MusicSource> = MusicSource.streaming.toSet(),
    val order: List<MusicSource> = MusicSource.streaming,
    val automatic: Boolean = true,
    val rememberChoice: Boolean = true,
    val jamendoClient: String = "",
    val lastFmKey: String = "",
) {
    fun accepts(source: MusicSource) = source == MusicSource.LIBRARY || (enabled && source in providers)
    fun keyFor(source: MusicSource) = when (source) {
        MusicSource.JAMENDO -> jamendoClient
        MusicSource.LAST -> lastFmKey
        else -> ""
    }
}

class ChartPreferences(context: Context, val account: String) {
    private val store = context.getSharedPreferences("charts_$account", Context.MODE_PRIVATE)
    init { if (store.contains("queueMode")) store.edit().remove("queueMode").apply() }

    fun read(): ChartSettings {
        val defaults = ChartSettings()
        fun sources(key: String, fallback: Collection<MusicSource>): List<MusicSource> {
            val saved = store.getString(key, null) ?: return fallback.toList()
            return saved.split(',').mapNotNull { value -> fallback.find { it.name == value } }.distinct()
        }
        return ChartSettings(
            enabled = store.getBoolean("enabled", false),
            visible = sources("visible", defaults.visible).toSet(),
            providers = sources("providers", defaults.providers).toSet(),
            order = (sources("order", defaults.order) + defaults.order).distinct(),
            automatic = store.getBoolean("auto", true),
            rememberChoice = store.getBoolean("remember", true),
            jamendoClient = store.getString("jamendo", "").orEmpty(),
            lastFmKey = store.getString("lastfm", "").orEmpty(),
        )
    }

    fun save(settings: ChartSettings) {
        store.edit()
            .putBoolean("enabled", settings.enabled)
            .putString("visible", settings.visible.joinToString(",") { it.name })
            .putString("providers", settings.providers.joinToString(",") { it.name })
            .putString("order", settings.order.joinToString(",") { it.name })
            .putBoolean("auto", settings.automatic)
            .putBoolean("remember", settings.rememberChoice)
            .putString("jamendo", settings.jamendoClient)
            .putString("lastfm", settings.lastFmKey)
            .apply()
    }

    fun choice(entry: ChartEntry) = ChartVersion.decode(store.getString("choice:${entry.identity}", null))
        ?.takeIf { it.entry.identity == entry.identity }
    fun remember(version: ChartVersion) {
        store.edit().putString("choice:${version.entry.identity}", version.encode()).apply()
    }
}
