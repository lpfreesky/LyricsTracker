# LyricsTracker MVP 实施计划

## Summary
目标是做一个 Android 原生 MVP：当用户开启通知监听授权、并在前台打开 App 时，应用读取当前活动媒体会话里的歌曲信息与播放进度，调用在线歌词源获取带时间轴的歌词，计算当前句并在应用内页面展示。

本次计划已锁定：
- 仅支持应用前台运行时跟踪
- 仅做应用内页面展示，不做悬浮窗
- 仅依赖通用 `MediaSession`，不做播放器专属适配
- 歌词来源采用 `LyricsProvider` 抽象，首个真实实现选用 [LRCLIB](https://lrclib.net/docs)
- 用户必须手动开启通知监听权限
- 找到非同步歌词时，只展示“不可同步”状态，不做自动补时间轴

## Key Changes
### 1. 前置环境与工程基线
- 先修正 Gradle/Android Studio 的运行 JDK 到 Java 17；本机已装 `17.0.17`，但当前 `JAVA_HOME` 仍指向 Java 8，导致 AGP 8.13.2 无法启动。
- 保持现有 `minSdk 26 + Compose + Material 3`，首版不引入后台服务、数据库、悬浮窗权限。
- 增加 MVP 必需依赖：Lifecycle/ViewModel、协程、HTTP 客户端、JSON 解析、媒体会话访问支持。

### 2. 播放状态获取
- 在 `AndroidManifest` 中声明通知监听服务，并提供跳转系统授权页的入口。
- 增加媒体会话访问层，职责是：
  - 获取当前活动媒体会话列表
  - 选出当前“正在播放”的单一会话
  - 建立 `MediaController`
  - 监听 metadata、playback state、session 销毁等回调
- 统一输出 `PlaybackSnapshot`：
  - `playerPackage`
  - `title`
  - `artist`
  - `isPlaying`
  - `positionMs`
  - `durationMs`
- 没有授权、没有活动会话、metadata 不完整时，都返回明确的上层状态，不让 UI 自己猜。

### 3. 歌词查询与同步
- 定义 `LyricsProvider.fetch(title: String, artist: String): Result<LyricsTrack?>`
- 首个实现使用 LRCLIB，优先读取同步歌词字段；仅当返回可解析时间轴内容时，才进入同步展示流程。
- 定义标准歌词模型：
  - `LyricsTrack(source, title, artist, lines)`
  - `LyricLine(timestampMs, text)`
- 增加歌词同步器 `LyricSyncEngine`：
  - 根据 `positionMs` 计算当前歌词行
  - 明确处理首行前、行间、最后一行后、空歌词四类结果
- 歌曲切换时重新请求歌词；相同 `title + artist` 在进程内做简单内存缓存，避免重复请求。

### 4. 页面状态与交互
- 首页由单一 ViewModel 驱动，至少支持这些 `MainUiState`：
  - 未授权通知监听
  - 正在检测当前播放
  - 没有活动播放
  - 正在加载歌词
  - 已显示同步歌词
  - 找到歌词但不可同步
  - 歌词加载失败
- 页面至少展示：
  - 歌曲名、歌手名
  - 当前播放器名称或包名
  - 当前进度
  - 歌词列表与当前句高亮
- 未授权状态提供明确引导按钮；首版不做悬浮窗、不做后台持续监听、不做歌词搜索历史、不做手动校正。

## Public Interfaces / Types
实现阶段需要先稳定这些接口，再按 TDD 推进：
- `PlaybackSnapshot`
- `LyricsProvider`
- `LyricsTrack`
- `LyricLine`
- `LyricSyncEngine.currentLineIndex(...)`
- `MainUiState`

这些接口的目标是把媒体层、歌词层、UI 层隔离开，后续即使更换歌词源，也不需要重写主界面。

## Test Plan
- 单元测试先行，严格执行“先写失败测试，再写最小实现”：
  - `LyricSyncEngine`：首行前、命中某行、最后一行后、单行歌词、空歌词
  - LRC 解析：标准标签、非法标签、重复时间、空文本
  - LRCLIB Provider：正常结果、无结果、接口异常、返回非同步歌词
  - ViewModel：未授权、无活动会话、歌曲切换重拉取、歌词缺失、加载失败
- UI 测试覆盖关键静态状态：
  - 权限引导页
  - 无播放空状态
  - 歌词展示页
  - 不可同步提示页
- 手动验收场景：
  - 未授权时首页能正确提示并跳系统设置
  - 授权后能识别一个正在播放的媒体会话
  - 切歌后页面元数据和歌词会刷新
  - 播放推进时高亮歌词跟随变化
  - 找不到同步歌词时页面显示明确兜底文案

## Assumptions
- 实施前先修复 Java 环境，让 Gradle 使用 Java 17；当前阻塞是配置问题，不是机器缺少 Java 17。
- 首版歌词服务固定为 LRCLIB；若后续增加备用源，只新增 `LyricsProvider` 实现，不改同步逻辑。
- 首版不做持久化缓存，只做进程内缓存。
- 当前工作区不是 Git 仓库，所以实现阶段默认不包含提交步骤，除非先初始化仓库。
- 读取其他播放器活动媒体会话依赖通知监听授权，依据 Android 官方文档中的 [MediaController](https://developer.android.com/reference/kotlin/android/media/session/MediaController) 与 [NotificationListenerService](https://developer.android.com/reference/android/service/notification/NotificationListenerService)。
