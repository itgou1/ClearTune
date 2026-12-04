package com.cleartune.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cleartune.app.charts.ChartController
import com.cleartune.core.model.*
import androidx.activity.compose.BackHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.input.PasswordVisualTransformation

private fun Set<MusicSource>.toggle(source: MusicSource) = if (source in this) this - source else this + source

@Composable
private fun ChartToggle(label: String, detail: String, checked: Boolean, change: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        supportingContent = if (detail.isBlank()) null else {{ Text(detail) }},
        trailingContent = { Switch(checked, onCheckedChange = null) },
        modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = change),
    )
}

@Composable
internal fun ChartManagement(controller: ChartController, back: () -> Unit) {
    val settings = controller.settings
    var priorities by rememberSaveable { mutableStateOf(false) }
    var keys by rememberSaveable { mutableStateOf(false) }
    val goBack = { if (priorities) priorities = false else back() }
    BackHandler(priorities) { priorities = false }
    Scaffold(topBar = {
        ClearTuneTopAppBar(if (priorities) "播放音源与顺序" else "排行榜与音源", onBack = goBack)
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!priorities) {
                item {
                    Card {
                        ChartToggle("启用第三方排行榜", "开启后仅在使用榜单时向所选平台查询歌曲", settings.enabled) {
                            controller.update(settings.copy(enabled = it))
                        }
                    }
                }
                if (settings.enabled) {
                    item { Text("展示的榜单", color = MaterialTheme.colorScheme.primary) }
                    item {
                        Card {
                            MusicChart.entries.map { it.source }.distinct().forEach { source ->
                                val names = MusicChart.entries.filter { it.source == source }.joinToString("、") { it.title }
                                ChartToggle(source.label, names, source in settings.visible) {
                                    controller.update(settings.copy(visible = settings.visible.toggle(source)))
                                }
                            }
                        }
                    }
                    item {
                        Card {
                            ListItem(headlineContent = { Text("播放音源与顺序") },
                                supportingContent = { Text("私人曲库与 ${settings.providers.size} 个在线音源") },
                                leadingContent = { Icon(Icons.Rounded.Headphones, null) },
                                trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                                modifier = Modifier.clickable { priorities = true })
                            ListItem(headlineContent = { Text("平台接口配置") },
                                supportingContent = { Text("Jamendo Client ID · Last.fm API Key") },
                                trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                                modifier = Modifier.clickable { keys = true })
                        }
                    }
                    item { Text("隐藏榜单只影响发现页。第三方音频只在本机排队，切换到私人曲库版本后可喜欢、添加到歌单。",
                        style = MaterialTheme.typography.bodySmall) }
                }
            } else {
                item {
                    Card {
                        ChartToggle("自动查找其他音源", "按曲名和歌手查找，版本不确定时手动选择", settings.automatic) {
                            controller.update(settings.copy(automatic = it))
                        }
                        ChartToggle("记住手动选择", "仅保存在本机当前账号", settings.rememberChoice) {
                            controller.update(settings.copy(rememberChoice = it))
                        }
                    }
                }
                item { Text("查找顺序", color = MaterialTheme.colorScheme.primary) }
                item {
                    Card {
                        ListItem(headlineContent = { Text("私人曲库") }, supportingContent = { Text("优先匹配") })
                        settings.order.forEachIndexed { i, source ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                                Box(Modifier.weight(1f)) {
                                    ChartToggle(source.label, "", source in settings.providers) {
                                        controller.update(settings.copy(providers = settings.providers.toggle(source)))
                                    }
                                }
                                for (delta in listOf(-1, 1)) {
                                    IconButton(enabled = i+delta in settings.order.indices, onClick = {
                                        val order = settings.order.toMutableList()
                                        order.add(i+delta, order.removeAt(i))
                                        controller.update(settings.copy(order = order))
                                    }) {
                                        Icon(if (delta < 0) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                            (if (delta < 0) "上移" else "下移") + source.label)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Text("榜单自带音轨时优先使用原版本。缺少音轨时先查私人曲库，再按顺序查询在线平台。关闭音源后停止新的取流。",
                    style = MaterialTheme.typography.bodySmall) }
                item { TextButton(onClick = { controller.update(settings.copy(order = MusicSource.streaming)) }) { Text("恢复默认顺序") } }
            }
        }
    }
    if (keys) {
        var client by remember { mutableStateOf(settings.jamendoClient) }
        var last by remember { mutableStateOf(settings.lastFmKey) }
        AlertDialog(onDismissRequest = { keys = false }, title = { Text("平台接口配置") }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("填写对应平台的开发者标识。留空时该平台榜单不可用。")
                OutlinedTextField(client, { client = it }, singleLine = true, label = { Text("Jamendo Client ID") })
                OutlinedTextField(last, { last = it }, singleLine = true, label = { Text("Last.fm API Key") },
                    visualTransformation = PasswordVisualTransformation())
            }
        }, confirmButton = { TextButton(onClick = {
            controller.update(settings.copy(jamendoClient = client.trim(), lastFmKey = last.trim()))
            keys = false
        }) { Text("保存") } }, dismissButton = { TextButton(onClick = { keys = false }) { Text("取消") } })
    }
}
