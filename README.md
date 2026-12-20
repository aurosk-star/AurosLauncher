![Auros Launcher 标志](docs/assets/lightlauncher-logo.svg)

# Auros Launcher

**一款简洁、低干扰的液态玻璃 Android 主屏幕**

[基本操作](#基本操作) · [主题与个性化](#主题与个性化) · [桌面设置](#桌面设置) · [权限引导](#权限引导) · [常见问题](#常见问题) · [开发指南](#开发指南)

Auros Launcher 是一款基于 Android 原生开发的启动器应用，采用 Material 3 设计语言与液态玻璃视觉效果，将时钟、天气、音乐控制与应用入口整合在简洁的主屏幕中。

> [!NOTE]
> 当前版本为 0.0.4，功能与交互可能随版本更新继续调整。应用需要 Android 12 及以上系统。

## 界面预览

| 主屏幕 | 应用抽屉 | 抽屉过渡（整屏模糊 + 遮罩） |
| :---: | :---: | :---: |
| ![主屏幕](docs/assets/screenshots/home.webp) | ![应用抽屉](docs/assets/screenshots/drawer.webp) | ![抽屉过渡](docs/assets/screenshots/drawer-transition.webp) |

## 核心功能

| 功能 | 说明 |
| --- | --- |
| 时钟与天气 | 展示日期、时间与天气；支持长按拖动并吸附到 5 行 × 3 列停靠分区，顶部与状态栏保持约 16dp 间距，位置自动保存 |
| 快捷入口 | 点击时间打开闹钟，点击日期打开日历，点击天气打开天气应用 |
| 音乐卡片 | 显示歌曲信息、封面、歌词与播放控制；仅在存在活动媒体会话时显示，可长按拖动并吸附到 5 个垂直分区 |
| 首屏导航 | 底部极简线条图标栏，最多 4 个自选应用（内置 Lucide 图标，可逐槽更换图标）；右侧 AI 按钮可更换 Lucide 图标与目标应用，也可在设置中关闭隐藏 |
| 主屏通知 | 极简玻璃胶囊堆叠（最多 3 层，播放音乐时收紧为 2 层并避让），支持展开列表、单组上滑清除与全部清除；Dock 图标可显示未读角标 |
| 液态玻璃 | 提供标准、厚实、毛玻璃、纯色四种玻璃样式，支持 Material You 动态取色 |
| 壁纸管理 | 支持系统原生壁纸、氛围渐变壁纸与自定义裁剪壁纸 |
| 应用抽屉 | 90% 高度面板，上滑打开、点击上方暴露区域或返回键关闭；整屏壁纸与前景模糊并叠加遮罩；支持搜索、4 列网格、右侧 A-Z 字母索引与匹配应用面板、应用快捷方式、应用信息与卸载 |
| 主题编辑器 | 实时预览卡片，自定义外观模式、配色、图标、字体、壁纸裁剪，并支持主题导入导出 |

## 基本操作

### 主屏幕

| 操作 | 效果 |
| --- | --- |
| 点击时间 / 日期 / 天气 | 分别打开系统闹钟 / 日历 / 天气应用 |
| 长按日期时间或天气并拖动 | 移动时钟组件，松手后自动吸附 |
| 长按音乐卡片并拖动 | 移动音乐卡片，松手后自动吸附 |
| 从屏幕底部向上滑动 | 打开应用抽屉 |
| 长按主屏幕空白处 | 进入「桌面设置」 |
| 点击首屏导航应用 / AI 按钮 | 启动对应应用；长按应用可查看快捷方式、应用信息或卸载 |
| 长按 AI 按钮 | 进入「桌面设置」配置 AI 入口应用与按钮图标 |

时钟组件可停靠在 5 个垂直分区与左、中、右 3 列的任意组合，拖动与吸附时顶部始终与状态栏保持约 16dp 间距；音乐卡片可停靠在 5 个垂直分区并保持水平居中。

首屏底部导航由左侧 4 个自选应用图标（仅显示内置 Lucide 极简线条图标，不显示应用原图标，可点击槽位更换应用与图标）和最右侧可选的 AI 按钮组成。AI 按钮与其他导航图标使用一致的前景线条配色，默认使用 `sparkles` 图标，可在「桌面设置 → 首屏导航」中更换打开的应用与内置 Lucide 图标，也可通过「显示 AI 按钮」开关隐藏；首次使用时自动识别已安装的 AI 应用，未识别到则点击后弹出选择器。

### 应用抽屉与音乐卡片

- 应用抽屉为 90% 高度面板，打开时整屏壁纸与前景模糊并叠加暗色遮罩；点击抽屉上方暴露区域或按返回键可关闭。
- 应用抽屉顶部支持按应用名称或包名实时搜索，带清空按钮。
- 右侧 A-Z 字母索引支持点击与滑动定位；选中字母后原网格区域直接显示右对齐的匹配应用面板，点击应用即可打开，按返回键先退出匹配面板再关闭抽屉。
- 在应用抽屉中点击图标启动应用，长按图标可使用应用快捷方式、查看应用信息或卸载应用。
- 音乐卡片提供上一首、下一首、播放 / 暂停与播放模式（随机 / 循环）按钮，底部显示进度时间。
- 音乐卡片在暂停时保持显示，仅在系统无活动媒体会话时隐藏。
- 歌词与封面均来自系统媒体会话；歌词解析支持标准 LRC、逐字标签、JSON 包装（如网易云 `lyricInfo`）、逐行 JSON 与 KRC/QRC 等常见格式；缺失时回退显示歌手名称或占位图标。

## 主题与个性化

在「桌面设置 → 主题编辑器」中可进行以下调整：

| 项目 | 可选项 |
| --- | --- |
| 外观模式 | 跟随系统 / 浅色 / 深色 |
| 动态取色 | Material You（跟随系统壁纸取色） |
| 主题配色 | 月白 / 海盐 / 暮紫 / 晚霞 |
| 玻璃样式 | 标准 / 厚实 / 毛玻璃 / 纯色 |
| 壁纸 | 系统原生 / 氛围玻璃 / 自定义裁剪 / 更换系统壁纸 |
| 图标风格 | 原色 / 单色 / Anycons |
| 图标形状 | 圆形 / 圆角方形 |
| 图标来源 | ColorOS 系统图标风格 / 应用原图标 / 第三方图标包 / 单应用自定义图标 |
| 字体 | 系统字体 / 自定义 TTF、OTF 字体 |
| 主题分享 | 导出 / 导入主题配置文件 |

自定义壁纸支持拖动平移与双指缩放裁剪，保存为 1080 宽壁纸；自定义应用图标会自动居中裁剪为 168×168，可随时重置。

## 桌面设置

长按主屏幕空白区域进入「桌面设置」，可完成以下操作：

- 打开主题编辑器；
- 设为默认桌面或进入系统桌面设置；
- 切换「时钟居中显示」与「隐藏状态栏」（隐藏状态栏时抽屉、设置与主题编辑器仍显示状态栏）；
- 配置首屏导航：左侧 4 个应用槽位（点击槽位选择 / 更换应用，并可从内置的全部 Lucide 图标中更换线条图标）；右侧 AI 入口可开关显示、选择打开的应用，并可从内置 Lucide 图标中更换 AI 按钮图标；
- 配置主屏通知：主屏通知预览、Dock 通知圆点、隐藏常驻通知、隐藏通知内容（隐私模式）、展示静默通知；
- 打开权限引导；
- 查看调试 · 性能面板（本应用 CPU、内存 PSS、Java 堆、系统 CPU、系统内存）。

点击「完成」或按返回键退出设置。

## 权限引导

首次使用时，建议在「桌面设置 → 权限引导」中按步骤完成授权：

1. 壁纸与照片权限：读取系统壁纸用于液态玻璃采样。未授权时玻璃会使用壁纸主色调回退。若 Android 13+ 系统未授予存储权限（`READ_EXTERNAL_STORAGE`），可在该步骤点击「开启所有文件访问权限（真实壁纸模糊）」跳转系统设置打开 `MANAGE_EXTERNAL_STORAGE` 开关，返回桌面后自动刷新为真实壁纸模糊。
2. 定位权限：获取所在城市用于天气信息。未授权时天气按缓存显示，可手动刷新。
3. 通知使用权与系统通知权限：通知使用权用于读取系统媒体会话与通知，以显示音乐卡片和主屏通知胶囊；同时需要允许 Auros Launcher 发送系统通知。若系统通知圆点未开启，Dock 未读角标可能无法显示，可在该步骤前往系统通知设置开启。

## 安装与默认桌面

安装应用后，可在「桌面设置」中点击「设为默认桌面」，在系统弹窗中选择「Auros Launcher」；也可以点击「系统桌面设置」进入系统默认应用页面进行设置。

## 常见问题

**天气数据为什么与系统天气应用不完全一致？**
Auros Launcher 会优先尝试读取系统天气数据。ColorOS 系统天气接口仅对部分系统应用开放，第三方应用无法读取时会自动使用 Open-Meteo 天气服务并获取城市名称。天气每 5 分钟自动刷新。

**音乐卡片不显示怎么办？**
请确认已在「权限引导」中开启通知使用权，并在音乐播放器中播放歌曲。系统没有任何活动媒体会话时，音乐卡片会自动隐藏。

**音乐卡片没有封面或歌词？**
封面与歌词均来自系统媒体会话。若播放器未提供相关数据，卡片会显示占位图标或歌手名称；封面在播放器加载完成后会自动补齐。

**如何降低应用资源占用？**
液态玻璃渲染与全屏壁纸会占用一定内存。可在「主题编辑器 → 玻璃样式」中选择「纯色」，以降低资源占用。

## 开发指南

### 环境要求

- JDK 17
- Android SDK Platform 36
- Android SDK Build-Tools 36

### 调试构建

```bash
JAVA_HOME="<JDK 17 路径>" ./gradlew :app:assembleDebug
```

构建产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

### 发布构建

Release 构建启用 R8 代码混淆与资源压缩。签名信息从项目根目录的 `keystore.properties` 读取（该文件已列入 `.gitignore`，不会提交到仓库）：

```properties
storeFile=keystore/your-release.jks
storePassword=******
keyAlias=******
keyPassword=******
```

```bash
JAVA_HOME="<JDK 17 路径>" ./gradlew :app:assembleRelease
```

### 安装到设备

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 技术栈

| 类别 | 选型 |
| --- | --- |
| 语言 | Kotlin 2.3.20 |
| 构建 | AGP 9.0.1，JVM 17 |
| UI | Jetpack Compose（BOM `2026.03.01`）、Material 3 |
| 玻璃效果 | `io.github.kyant0:backdrop:1.0.6` |
| 组件库 | AndroidX Core、Lifecycle、Activity Compose |
| 网络与数据 | `HttpURLConnection`、`org.json`（无第三方网络库） |

### 源码结构

| 路径 | 内容 |
| --- | --- |
| `app/src/main/kotlin/com/zmszm/lightlauncher/MainActivity.kt` | 应用入口，管理主题模式状态 |
| `config/LauncherConfig.kt` | 调色板、氛围主题、玻璃样式与常量 |
| `model/LauncherModels.kt` | `AppEntry`、`LoadedWallpaper` 等数据模型 |
| `data/AppRepository.kt` | 应用列表加载与图标解析 |
| `data/DockConfig.kt` | Dock 默认应用、AI 应用识别与图标序列化 |
| `data/IconPackRepository.kt` | 图标包动态发现与 `appfilter.xml` 解析 |
| `data/WallpaperRepository.kt` | 系统壁纸解码、亮度判断与主色调回退 |
| `data/WeatherRepository.kt` | 天气数据加载、缓存与解析 |
| `data/MusicRepository.kt` | 媒体会话监听、状态缓存与歌词解析 |
| `data/MediaListenerService.kt` | 通知监听服务 |
| `data/NotificationRepository.kt` | 系统通知读取、分组与清除 |
| `data/ThemeFiles.kt` | 壁纸、字体、图标及主题配置持久化 |
| `data/LauncherPrefs.kt` | 主题偏好读取与单键写入工具 |
| `data/BitmapUtils.kt` | 位图缩放、裁剪等工具 |
| `ui/LauncherScreen.kt` | 主屏幕布局、手势与页面切换 |
| `ui/WallpaperLayer.kt` | 壁纸绘制与可读性遮罩 |
| `ui/WallpaperState.kt` | 壁纸加载与缓存状态 |
| `ui/DockState.kt` | 首屏导航槽位、图标、AI 入口状态与持久化 |
| `ui/HomeSystemBars.kt` | 状态栏 / 导航栏显隐与图标明暗控制 |
| `ui/components/GlassCapsules.kt` | 液态玻璃音乐卡片、天气行与玻璃参数 |
| `ui/components/HomeClockBlock.kt` | 日期、时间、天气组件与拖动吸附 |
| `ui/components/HomeDock.kt` | 首屏底部导航与可选 AI 按钮 |
| `ui/components/AppDrawerSheet.kt` | 应用抽屉容器、搜索与字母索引手势 |
| `ui/components/AppGridCanvas.kt` | 单 Canvas 4 列应用网格 |
| `ui/components/AlphabetIndex.kt` | 右侧 A-Z 字母索引绘制 |
| `ui/components/MatchedLetterGrid.kt` | 字母匹配应用面板与命中几何 |
| `ui/components/AppLabels.kt` | 网格应用标签测量 |
| `ui/components/IconDrawing.kt` | 网格图标绘制 |
| `ui/components/IconVisuals.kt` | 图标风格与配色解析 |
| `ui/components/NotificationStack.kt` | 主屏通知胶囊堆叠与展开列表 |
| `ui/components/AppLongPressDialog.kt` | 应用长按菜单与快捷方式 |
| `ui/components/ThemeEditorScreen.kt` | 主题编辑器主页面 |
| `ui/components/ThemePreviewCard.kt` | 主题编辑器实时预览卡片 |
| `ui/components/WallpaperCropScreen.kt` | 自定义壁纸裁剪界面 |
| `ui/components/AppPickerOverlay.kt` | 自定义应用图标选择器 |
| `ui/components/SettingsSheet.kt` | 桌面设置页 |
| `ui/components/DockSettings.kt` | 首屏导航与 AI 入口配置 |
| `ui/components/SettingsPerfPanel.kt` | 性能调试面板 |
| `ui/components/PermissionGuideScreen.kt` | 权限引导页 |
| `ui/components/LauncherPermissionGuide.kt` | 权限引导步骤配置 |
| `ui/components/SheetComponents.kt` | 底部弹层、开关与通用控件 |
| `ui/components/LucideIcons.kt` | 内置 Lucide 图标资源与映射 |
| `util/LauncherActions.kt` | 应用启动、闹钟、日历、卸载等 Intent 操作 |
| `util/AppShortcuts.kt` | 应用快捷方式加载与启动 |
| `util/AppLetters.kt` | 应用首字母归并 |
| `util/Clock.kt` | 时间与日期刷新 |
| `util/ClockSnap.kt` | 时钟拖动吸附与状态栏间距常量 |
| `util/PerfStats.kt` | 应用与系统 CPU、内存采样 |

### 开发注意事项

- 液态玻璃通过 `Modifier.drawBackdrop` 采样 `rememberLayerBackdrop` 捕获的壁纸层；样式参数集中在 `GlassCapsules.kt` 的 `glassParamsFor`。
- 音乐状态由 `MusicRepository` 通过 `MediaSessionManager` 会话监听与 `MediaController.Callback` 缓存，`snapshot()` 不做高频 Binder 查询；新增播放器能力时优先走回调。
- 天气接口顺序为 ColorOS 系统 provider（受白名单限制）→ Open-Meteo；修改解析逻辑时需保留未授权/无网络时的缓存回退。
- 性能面板由 `PerfSampler` 每秒采样 `/proc/self/stat`、`Debug.MemoryInfo` 与 `ActivityManager.MemoryInfo`；`/proc/stat` 在应用 UID 下不可读，系统 CPU 会显示不可用。
- 主屏幕长按判定依赖 `clockBounds` / `musicBounds`（`boundsInRoot()`），调整组件布局时需保持这两个区域上报正确，以免长按组件误触发设置页。

## 开源协议

本项目采用 [Apache License 2.0](LICENSE) 协议开源。

## 应用信息

| 项目 | 内容 |
| --- | --- |
| 应用名称 | Auros Launcher |
| 应用包名 | `com.zmszm.lightlauncher` |
| 当前版本 | 0.0.4 |
| 系统要求 | Android 12 及以上 |
