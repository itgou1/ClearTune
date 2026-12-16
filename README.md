# ClearTune（轻调）

用 Android 手机听自己的 **Navidrome / OpenSubsonic** 音乐库。按流派挑歌，跟着同步歌词听，出门前把整张专辑下载到手机。推荐来自你的曲库，无需注册 ClearTune 账号。

**[下载 Android 安装包](https://github.com/itgou1/ClearTune/releases/download/v1.7.0/ClearTune-v1.7.0.apk)** · [1.7.0 更新说明](release-notes/v1.7.0.md) · [所有版本](https://github.com/itgou1/ClearTune/releases) · [开发中更新](release-notes/unreleased.md)

支持 Android 8.0 及以上。使用前请准备可访问的音乐服务器和账号，应用不提供公共曲库。

## 从曲库里挑一首歌

<table>
  <tr>
    <th>今天听什么</th><th>按流派浏览</th><th>我的音乐与歌单</th>
  </tr>
  <tr>
    <td><img src="screenshots/v1.7.0/home.png" alt="首页的发现音乐、常听精选、网络电台和最近添加" width="260"></td>
    <td><img src="screenshots/v1.7.0/genres.png" alt="音乐库中的双列流派插画卡片和歌曲数量" width="260"></td>
    <td><img src="screenshots/v1.7.0/mine.png" alt="我的页面中的听歌画像、我喜欢的音乐、我的下载和歌单" width="260"></td>
  </tr>
</table>

- **首页**可以直接播放常听精选，或从最近添加的专辑开始听。曲库至少有 20 首歌曲时，还能进入[发现音乐](screenshots/v1.7.0/discovery.png)，重温久违的歌曲，或换个口味。
- **音乐库**支持按专辑、歌曲、艺术家、流派和文件夹浏览。流派卡片按歌曲数量从多到少排列，「其他」放在最后。点按卡片即可进入歌曲列表，也支持[深色主题](screenshots/v1.7.0/genres-dark.png)。Navidrome 用户同步后可通过本地索引浏览文件夹。
- **搜索**先显示本地结果，再补充服务器结果。长按音乐库中的歌曲可批量加入歌单，自动跳过重复歌曲。
- **我的**将听歌画像和「我喜欢的音乐」并排放在顶部，下方是「我的下载」和歌单。有分享记录时会在下载入口下方显示「我的分享」。

## 带上音乐离线听

<table>
  <tr>
    <th>已下载</th><th>下载任务</th><th>缓存管理</th>
  </tr>
  <tr>
    <td><img src="screenshots/v1.7.0/downloaded.png" alt="已完成下载的歌曲列表" width="260"></td>
    <td><img src="screenshots/v1.7.0/tasks.png" alt="30 首歌加入队列，3 首正在传输" width="260"></td>
    <td><img src="screenshots/v1.7.0/cache.png" alt="缓存占用、播放缓存上限和已下载歌曲快捷入口" width="260"></td>
  </tr>
</table>

在歌曲的更多菜单中选择「下载歌曲」。之后可以从「我的 → 我的下载」查看进度和离线歌曲。

| 我想做什么 | 去哪里 |
| --- | --- |
| 播放已下载的歌曲 | 打开默认的「已下载」，这里只统计已完成的歌曲。通过[文件信息](screenshots/v1.7.0/file-info.png)查看文件名、大小和保存位置。 |
| 继续中断的下载 | 进入「下载任务」，查看等待原因、暂停或恢复任务。批量下载最多同时传输 3 首。恢复时尝试复用有效片段，移除任务会清理对应片段。 |
| 释放手机空间 | 打开「我的 → 设置 → 缓存管理」，分别清理播放缓存或图片缓存。清理会保留主动下载的歌曲，点「已下载歌曲」可直接管理它们。 |
| 限制自动缓存 | 在「播放缓存上限」选择固定档位或[自定义容量](screenshots/v1.7.0/capacity.png)。默认为 512 MB，最高 32 GB。再次打开会保留自定义数值和单位。 |

开启「仅使用 Wi-Fi 下载」后，任务会等待系统认定的非计费网络。被标记为计费的 Wi-Fi 也会等待，修改设置对已有任务生效。

本页图片为 1.7.0 源码在 Android 模拟器中的界面截图，使用虚构曲库和测试数据。[查看截图来源与复现步骤](screenshots/README.md)

## 播放、歌词与音质

<p align="center">
  <img src="screenshots/v1.7.0/player.png" alt="无专辑封面时的主播放器" width="260">
  <img src="screenshots/v1.7.0/lyrics.png" alt="同一播放进度下，歌词视图高亮当前句" width="260">
</p>

- **同步歌词**随播放进度高亮。从封面切到歌词时直接定位当前句，下一句开始时平滑滚动。可从歌词页右下角手动刷新，联网失败时保留已有歌词。
- **播放队列**支持拖动排序、随机和循环。浏览列表时切歌会保留当前位置，当前歌曲缓冲充足时会预载下一首的开头。
- **离线播放**优先使用已下载文件，断网时也可使用完整的播放缓存。已保存的歌词和离线封面可在断网时查看。
- **音质**在 Wi-Fi 下默认使用原始格式。移动网络可选择原始音质或 128、192、320 kbps。支持 ReplayGain 音量平衡和十段均衡器。
- **网络电台**支持使用蓝牙耳机或系统媒体按键切换电台。

## 分享和整理曲库

**分享歌曲、专辑和歌单。** 服务器启用分享后，可生成有效期为 1、7 或 30 天的链接。接收者需要能访问你的音乐服务器。歌单分享保留生成链接时的曲目列表。在「我的分享」中可修改说明、调整有效期或取消分享。[分享功能说明](design/share-ui/design.md)

**编辑音乐标签。** 可选接入自行部署的 Music Tag Web，配置同一曲库的目录映射后，从歌曲菜单进入「编辑音乐标签」。支持读取原文件、刮削并选择要写入的字段。仅在保存时写入变更，已下载的音频副本需重新下载才能更新。支持直连和 [SSH 隧道](release-notes/music-tag-ssh.md)。

## 安装和升级

1. 在 [GitHub Releases](https://github.com/itgou1/ClearTune/releases/latest) 下载后缀为 `.apk` 的文件并安装。
2. 首次打开时填写音乐服务器地址、用户名和密码，建议使用 HTTPS。
3. 测试连接后等待首次同步。打开「音乐库」浏览歌曲，或在「我的」查看收藏和歌单。

从 1.6.3 正式版升级可直接覆盖安装，无需卸载。请保留原应用数据。若安装时提示签名不一致，请先确认是否使用了 Debug 版或第三方构建。

<details>
<summary>从 1.3.2 及更早版本升级</summary>

1.3.3 起启用账号隔离。无法确认归属的本地数据不会自动读取、迁移或删除。升级前请联网完成尚未同步的修改，升级后重新同步音乐库并下载离线歌曲。服务器上的音乐、收藏与歌单不受影响，旧本地队列、播放记录和搜索历史不会自动迁移。

</details>

## 数据与隐私

- 登录凭据由 Android Keystore 保护，保存在设备本地。音乐库、下载、队列和搜索历史按服务器与账号隔离。
- 不接入广告、用户行为统计 SDK 或大模型服务。开启更新检查后，应用通过公开的 GitHub Releases 接口查询版本。
- 退出账号时停止播放、清空当前队列并取消后台下载。

<details>
<summary>开发者构建信息</summary>

本项目使用 JDK 17 和 Android SDK 37，并通过 Gradle Wrapper 固定构建工具版本。

```bash
git clone https://github.com/itgou1/ClearTune.git
cd ClearTune
```

macOS / Linux

```bash
./gradlew :app:assembleDebug
```

Windows

```powershell
.\gradlew.bat :app:assembleDebug
```

运行本地单元测试

```bash
./gradlew testDebugUnitTest
```

Debug APK 输出到 `app/build/outputs/apk/debug/app-debug.apk`。正式版由仓库的 GitHub Actions 工作流签名并发布到 GitHub Releases；签名文件和密码不得提交到仓库。

</details>

## 许可与商标

ClearTune 源代码采用 [GNU General Public License v3.0](LICENSE) 发布。发布本项目或其修改版本的 APK 时，必须按照 GPL-3.0 向接收者提供完整对应源码。

`ClearTune`、`轻调`、猫头鹰耳机图形和应用图标属于项目标识，不因 GPL-3.0 自动获得商标使用许可。修改版应使用不同的名称、图标和包名，并清晰说明其基于 ClearTune。详情参见 [商标政策](TRADEMARKS.zh-CN.md)。

## 相关生态

- [Navidrome](https://www.navidrome.org/)
- [OpenSubsonic API](https://opensubsonic.netlify.app/)
