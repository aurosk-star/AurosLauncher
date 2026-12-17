# LightLauncher

LightLauncher（轻桌面）是一款面向 Android 平台的原生启动器应用，基于 Kotlin 与 Jetpack Compose 开发，采用 Material 3 设计语言与液态玻璃视觉效果，提供简洁、低干扰的主屏幕交互体验。

## 项目信息

| 项目 | 内容 |
| --- | --- |
| 应用名称 | 轻桌面（LightLauncher） |
| 应用包名 | `com.zmszm.lightlauncher` |
| 最低系统版本 | Android 12（API 31） |
| 目标 / 编译 SDK | Android 16（API 36） |
| 开发语言 | Kotlin |
| UI 框架 | Jetpack Compose、Material 3 |
| 构建工具 | Gradle、Android Gradle Plugin 9.0.1 |

## 功能概述

### 主屏幕

- **时钟与天气组件**：展示日期、时间及当前天气；长按可拖动，支持吸附至 5 个垂直分区与左、中、右 3 个水平位置，共 15 个停靠区域，位置自动持久化。
- **快捷入口**：点击时间打开系统闹钟，点击日期打开系统日历，点击天气打开系统天气应用。
- **天气服务**：优先尝试读取 ColorOS 系统天气数据；不可用时自动回退至 Open-Meteo 公共服务，并结合系统定位与 Geocoder 获取城市名称。天气数据每 5 分钟自动刷新。
- **音乐卡片**：在系统存在活动媒体会话时显示（暂停状态保持显示）。支持随机播放、上一首、播放 / 暂停、下一首、循环播放控制；长按可拖动，吸附至 5 个垂直分区并保持水平居中。
- **液态玻璃渲染**：基于 `io.github.kyant0:backdrop` 实现模糊、折射、提亮、高光与阴影效果，提供标准、厚实、毛玻璃、纯色四种玻璃样式。
- **壁纸支持**：支持系统原生壁纸、氛围渐变壁纸（4 套预设配色）及自定义裁剪壁纸（输出为 1080 宽 JPEG，支持拖动平移与双指缩放）。
- **应用抽屉**：自主屏幕底部上滑打开；应用网格使用单个 Canvas 绘制，以减少首帧合成开销。长按应用可打开应用快捷方式、应用信息及卸载入口。

### 主题与个性化

- **外观模式**：支持跟随系统、浅色、深色三种模式，并支持 Material You 动态取色。
- **图标风格**：提供原色、单色、Anycons 三种风格，以及圆形、圆角方形两种图标形状。
- **图标来源**：
  - 跟随 ColorOS 系统 UX 图标（反射调用 `com.oplus.icon.OplusUxIconManager`）；
  - 应用默认图标；
  - 动态发现已安装图标包（支持 ADW / GO / Nova 等格式，解析 `appfilter.xml`）；
  - 单应用自定义图标（自动居中裁剪为 168×168，可重置）。
- **字体与主题分享**：支持导入 TTF / OTF 自定义字体，支持主题配置导出与导入（JSON 格式，Base64 内嵌壁纸与字体）。

### 设置与权限

- 长按主屏幕空白区域（时钟与音乐卡片区域除外）进入独立的「桌面设置」页面。
- 设置页面包含主题编辑器入口、默认桌面设置、系统桌面设置、权限引导及实时性能调试面板。
- 权限引导按以下步骤进行：壁纸与照片权限、定位权限、通知使用权（用于读取系统媒体会话）。
- 调试面板实时展示：本应用 CPU 占用、本应用内存（PSS）、Java 堆、系统 CPU 占用、系统内存。

### 音乐与歌词

- 通过 `NotificationListenerService` 与 `MediaSessionManager` 监听活动媒体会话，并通过 `MediaController.Callback` 缓存状态，避免高频 Binder 轮询。
- 封面从 `ALBUM_ART`、`ART`、`DISPLAY_ICON` 字段读取，支持封面延迟下发时自动补齐；无封面时显示渐变占位与播放图标。
- 歌词仅从系统媒体会话（`MediaMetadata` 自定义字段或 `extras`）读取，支持 LRC 时间戳同步；播放器未提供歌词时回退显示歌手信息。

## 技术架构

### 技术栈

| 类别 | 选型 |
| --- | --- |
| 语言 | Kotlin 2.3.20 |
| 构建 | AGP 9.0.1，JVM 17 |
| UI | Jetpack Compose（BOM `2026.03.01`）、Material 3 |
| 玻璃效果 | `io.github.kyant0:backdrop:1.0.6` |
| 组件库 | AndroidX Core、Lifecycle、Activity Compose |
| 网络与数据 | `HttpURLConnection`、`org.json`（无第三方网络库） |

### 目录结构

```text
app/src/main/kotlin/com/zmszm/lightlauncher/
├── MainActivity.kt                  # 应用入口，管理主题模式状态
├── config/
│   └── LauncherConfig.kt            # 调色板、氛围主题、玻璃样式与常量
├── data/
│   ├── AppRepository.kt             # 应用列表加载与图标解析
│   ├── IconPackRepository.kt        # 图标包动态发现与 appfilter.xml 解析
│   ├── WallpaperRepository.kt       # 系统壁纸解码与亮度判断
│   ├── WeatherRepository.kt         # 天气数据加载、缓存与解析
│   ├── MusicRepository.kt           # 媒体会话监听、状态缓存与歌词解析
│   ├── MediaListenerService.kt      # 通知监听服务
│   └── ThemeFiles.kt                # 壁纸、字体、图标及主题配置持久化
├── model/
│   └── LauncherModels.kt            # 数据模型定义
├── ui/
│   ├── LauncherScreen.kt            # 主屏幕布局、手势与页面切换
│   ├── WallpaperLayer.kt            # 壁纸绘制与可读性遮罩
│   └── components/
│       ├── GlassCapsules.kt         # 液态玻璃音乐卡片与天气行
│       ├── AppDrawerSheet.kt        # Canvas 应用抽屉
│       ├── AppLongPressDialog.kt    # 应用长按菜单与快捷方式
│       ├── ThemeEditorScreen.kt     # 主题编辑器、壁纸裁剪与应用图标选择
│       ├── SettingsSheet.kt         # 桌面设置页与性能调试面板
│       ├── PermissionGuideScreen.kt # 权限引导页
│       ├── SheetComponents.kt       # 通用按钮与胶囊组件
│       ├── IconPrimitives.kt        # 天气图标与 SVG Path 绘制
│       └── IconVisuals.kt           # 图标配色处理
└── util/
    ├── LauncherActions.kt           # 应用启动、闹钟、日历、卸载等操作
    ├── AppShortcuts.kt              # 应用快捷方式加载与启动
    ├── PerfStats.kt                 # CPU 与内存采样
    └── Clock.kt                     # 时间与日期刷新
```

## 构建与发布

### 环境要求

- JDK 17
- Android SDK Platform 36
- Android SDK Build-Tools 36

### 调试版本

```bash
JAVA_HOME="<JDK 17 路径>" ./gradlew :app:assembleDebug
```

构建产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

### 发布版本

Release 构建启用 R8 代码混淆与资源压缩。签名信息从项目根目录的 `keystore.properties` 读取（该文件已列入 `.gitignore`）：

```properties
storeFile=keystore/your-release.jks
storePassword=******
keyAlias=******
keyPassword=******
```

```bash
JAVA_HOME="<JDK 17 路径>" ./gradlew :app:assembleRelease
```

### 安装

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

安装完成后，可在系统设置中将本应用设为默认主屏幕应用，或在「桌面设置」中点击「设为默认桌面」。

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `INTERNET` | 获取天气数据 |
| `ACCESS_COARSE_LOCATION` | 获取城市位置，用于天气查询 |
| `READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE` | 读取系统壁纸，用于液态玻璃采样 |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | 读取系统媒体会话，驱动音乐卡片 |
| 通知使用权、定位权限、照片权限 | 通过应用内「权限引导」按需申请，未授权时自动降级处理 |

## 兼容性与已知限制

- ColorOS 系统天气 Provider 对调用方包名存在白名单校验，第三方应用查询返回空结果，因此天气数据默认使用 Open-Meteo。
- 应用 UID 下无权限读取 `/proc/stat`，调试面板中「系统 CPU」显示为不可用；应用 CPU、内存（PSS）、Java 堆及系统内存数据正常可用。
- 网易云音乐未通过系统媒体会话提供歌词与部分封面，缺失时回退显示歌手名或占位图标。
- 液态玻璃渲染与全屏壁纸位图是主要内存占用来源（Native Heap）。如需降低资源占用，可在主题编辑器中将玻璃样式设置为「纯色」。
