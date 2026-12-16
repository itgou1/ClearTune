# 界面图片说明

## 1.7.0 界面截图

[本版截图](v1.7.0/)来自同一版本的 Android Debug 构建。首页、发现、我的和流派由实际应用连接设备本地的演示服务器生成。封面由测试代码用 Android Canvas 绘制，曲目、歌单、音乐人和账号均为虚构数据。下载与缓存截图由界面测试直接截取，文件信息和容量设置只截取了对话框。

| 页面 | 截图 | 测试场景 |
| --- | --- | --- |
| 首页和我的 | [首页](v1.7.0/home.png) · [发现音乐](v1.7.0/discovery.png) · [我的](v1.7.0/mine.png) | 24 首曲目、虚构收听记录和共享歌单 |
| 流派 | [浅色](v1.7.0/genres.png) · [深色](v1.7.0/genres-dark.png) | 同一组歌曲按流派汇总 |
| 播放器 | [正在播放](v1.7.0/player.png) · [同步歌词](v1.7.0/lyrics.png) | 使用虚构歌曲和原创示例歌词，在 1 分 26 秒对比两种视图 |
| 我的下载 | [下载任务](v1.7.0/tasks.png) · [已下载](v1.7.0/downloaded.png) · [文件信息](v1.7.0/file-info.png) | 30 首批量下载，以及单独的文件详情示例 |
| 缓存管理 | [占用情况](v1.7.0/cache.png) · [自定义上限](v1.7.0/capacity.png) | 分项清理和重新打开容量设置 |

## 重新生成

使用空白专用模拟器，按实际情况替换设备序列号。不同场景独立使用测试数据，页面间的歌曲数量无须一致。请勿在已登录个人账号的手机上运行这些测试。

在仓库根目录用 PowerShell 执行以下命令，图片输出到 `build/docs-preview`，检查后再更新对应版本目录。

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
$device = 'emulator-5554'
$runner = 'com.cleartune.app.test/androidx.test.runner.AndroidJUnitRunner'
$dest = 'build/docs-preview'
New-Item -ItemType Directory -Force -Path $dest
adb -s $device install -t -r app/build/outputs/apk/debug/app-debug.apk
adb -s $device install -t -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s $device shell am instrument -w -e class com.cleartune.app.DocumentationScreenshotsTest -e documentationScreenshots true $runner
adb -s $device shell am instrument -w -e class com.cleartune.app.PlayerMenusValidationTest#capturePlayerForDocumentation -e documentationScreenshots true $runner
adb -s $device pull /sdcard/Android/data/com.cleartune.app/files/documentation/. $dest

$classes = 'com.cleartune.app.CacheManagementUiTest,com.cleartune.app.RecentUiChangesTest#fileInfoShowsReadableLocationAndKeepsTechnicalDetailsCollapsed,com.cleartune.app.download.DownloadPipelineTest#largeBatchKeepsOrderAndDownloadsEachSongOnceWithThreeTransfers'
adb -s $device shell am instrument -w -e class $classes -e captureBatch true $runner
$images = @{
  'batch-30-queue' = 'tasks'
  'batch-30-files' = 'downloaded'
  'file-info-available' = 'file-info'
  'cache-ui-overview' = 'cache'
  'cache-ui-custom' = 'capacity'
}
foreach ($name in $images.Keys) {
  $path = Join-Path $dest ($images[$name] + '.png')
  python -c "import pathlib,subprocess,sys; pathlib.Path(sys.argv[1]).write_bytes(subprocess.check_output(['adb','-s',sys.argv[2],'exec-out','run-as','com.cleartune.app','cat','cache/'+sys.argv[3]+'.png']))" $path $device $name
}
```

## 历史图片与概念图

保留旧图片以便查阅历史版本和设计记录。带 `v1.3.3` 的图片为旧版实拍，`my-downloads/` 记录了下载功能的开发过程。`ui-library-redesign-*` 和 `product-overview.png` 为设计稿，`private-library.png` 为服务器关系示意图。
