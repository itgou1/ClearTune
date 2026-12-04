# Android 排行榜

在首页点「排行榜」，或从「发现音乐」切换到「排行榜」。首次使用时点「管理排行榜」启用第三方榜单。也可以从设置进入「排行榜与音源」。关闭总开关后不再发起新的线上榜单查询和取流。

## 平台与版本

| 平台 | 榜单 | 播放方式 |
| --- | --- | --- |
| 哔哩哔哩 | 热歌榜、二创榜 | 使用榜单关联视频的公开音轨。视频标题不能确认录音版本时，可在「选择音源」中查看标题和 UP 主并手动选择。 |
| Audius | 趋势榜 | 公开可播放的曲目可以直接排队。受限制的音轨不会作为可直接播放的候选。 |
| Jamendo | 本周热门、本月热门 | 在「平台接口配置」填写自己的 Client ID，使用平台返回的音轨。 |
| ListenBrainz | 全球周榜 | 榜单提供曲目元数据。优先匹配私人曲库，再根据用户启用的在线音源查找。 |
| Last.fm | 热门单曲 | 在「平台接口配置」填写自己的 API Key。播放方式与 ListenBrainz 相同。 |

榜单是否展示、平台是否可用于播放分别设置。隐藏一个榜单后，该平台仍可参与其他榜单的歌曲匹配。关闭自动查找后，仍然可以手动打开版本选择器。查不到版本的歌曲保留排名，播放全部时跳过。

## 主播放器和队列

| 操作 | 在线版本 | 匹配到的私人曲库版本 |
| --- | --- | --- |
| 播放、暂停、调进度、排队、均衡器 | 可用 | 可用 |
| 切换音源、查看榜单、歌曲详情 | 可用 | 可用 |
| 喜欢、加入私人歌单 | 不可用 | 沿用曲库功能 |
| 歌词、歌曲标签、服务器分享和下载 | 不可用 | 沿用曲库功能 |
| 队列 | 点榜单时按当次可播放曲目建立 | 从榜单点播的曲库录音也归入当前榜单队列 |

### 用户如何操作

播放器只有一个队列入口，显示当次播放的列表。

| 用户动作 | 播放器响应 |
| --- | --- |
| 进入排行榜总览，浏览曲库、专辑、歌单，或从播放器查看歌曲所属榜单 | 继续当前播放。 |
| 在总览点击一个具体榜单或封面的播放键 | 打开榜单详情，按排名重建队列，从第一首可播放歌曲开始。没有可用音源时保留原播放，可在详情手动选择。 |
| 在榜单或曲库点击歌曲 | 用当前列表重建队列，从选中歌曲的开头播放。再次点同一首也从头播放。曲库沿用其播放模式偏好。 |
| 在播放器点暂停或播放 | 保留当前队列和进度。 |
| 在播放器点上一曲、下一曲，或在播放队列点选歌曲 | 在现有队列中切歌，保留已经调整的曲目顺序和播放模式。 |
| 在相同来源设为下一首或加入队列 | 修改当前队列。另一个来源的歌曲不会混入。 |
| 队列为空或正在收听电台时，在曲库选择「下一首播放」 | 按曲库原有操作开始播放这首歌。榜单播放过程中，曲库菜单隐藏此操作。 |
| 刷新排名、切换标签、返回页面 | 不重新触发点播。 |
| 清空队列 | 停止播放，不切到其他列表。 |

榜单队列只在当前播放服务中有效，不保存进度或播放模式，也不会上传到私人服务器。切到榜单后删除上一份曲库队列。曲库原有的冷启动恢复和服务器同步只作用于当前曲库队列。升级时清理旧榜单队列、混合队列和备用队列，保留仍在使用的纯曲库队列。

主动登录私人服务器时，如果本机还没有曲库队列，可接回服务器上的队列。普通重启不会从服务器找回已因切到榜单而丢弃的队列。

## 回归测试

构建和 JVM 测试可在项目根目录运行。

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest testDebugUnitTest
```

模拟器接好后可指定与此功能相关的测试类。

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cleartune.app.PlayerMenusValidationTest,com.cleartune.app.player.PlaybackSourcePriorityTest,com.cleartune.app.player.DeferredQueueRestoreTest"
```

在空白测试模拟器上可以运行队列切换验收。用例通过本机测试音频服务器播放同一录音，验证打开音乐库不会打断榜单、点击歌曲会按当前列表从头播放，以及清空榜单后的撤销不能覆盖曲库队列。

```powershell
adb shell am instrument -w -e playbackAcceptance true -e class 'com.cleartune.app.player.PlaybackAcceptanceTest#chartAndLibrarySwitchWithoutMixingEvenForIdenticalRecordingIds' com.cleartune.app.test/androidx.test.runner.AndroidJUnitRunner
```

默认回归不依赖第三方站点。要验证 B 站实时播放，可在已安装测试 APK 的设备上运行以下命令。它会请求当前热歌榜，并检查后台播放器是否进入播放状态且进度超过一秒。

```powershell
adb shell am instrument -w -e liveCharts true -e class com.cleartune.app.player.PublicChartPlaybackTest com.cleartune.app.test/androidx.test.runner.AndroidJUnitRunner
```

### Jamendo 与 Last.fm 的在线验证

在电脑上设置环境变量 `JAMENDO_CLIENT_ID`、`LASTFM_API_KEY`，或在项目根目录已被 Git 忽略的 `local.properties` 中以同名属性保存。这两项只供下面的主机测试读取，不会写入 APK、BuildConfig 或测试报告。App 内仍由用户在「平台接口配置」中填写自己的凭据。

```powershell
$env:CLEARTUNE_LIVE_CHARTS = '1'
try {
    .\gradlew.bat :app:testDebugUnitTest --rerun --tests 'com.cleartune.app.charts.KeyedChartsLiveTest'
} finally {
    Remove-Item Env:CLEARTUNE_LIVE_CHARTS -ErrorAction SilentlyContinue
}
```

- Jamendo 测试分别读取周榜、月榜，从各榜选取一首带公开音轨的歌曲，检查音频可读，再通过曲名与歌手搜索核对录音 ID。它区分唯一匹配和需要手选的多个版本。
- Last.fm 测试读取热门单曲榜，对前三首通过 Audius 搜索，配置了 Jamendo 时也查 Jamendo。只有满足自动匹配规则的外部录音才检查音频可读性。报告分别记录抽样数与实际可播数，不要求热门单曲在其他曲库一定有同版本。曲库优先匹配另用测试歌曲验证。
- `invalidKeysAreReportedByTheLiveServices` 可单独执行，不需要真实凭据。这个用例仅验证平台拒绝无效凭据的响应。要确认成功加载和匹配，请分别运行 `jamendoLoadsBothBoardsAndMatchesAStream` 与 `lastFmLoadsMetadataAndResolvesSampledRows`。显式启用在线测试时，缺少对应凭据会令该用例失败。
