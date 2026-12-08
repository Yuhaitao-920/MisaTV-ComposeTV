# MisaTV-ComposeTV

MisaTV 的原生 Kotlin + Jetpack Compose TV 重写版（v2.1.0）。

> 该仓库是独立架构重写，**不是** `yagami-hue/MisaTV` 的 1:1 镜像。严格 1:1 镜像见 `Yuhaitao-920/MisaTV-Complete`。

## 架构

- Kotlin 2.3 + Jetpack Compose TV（tv-material 1.1.0 / tv-foundation 1.0.0）
- Media3 ExoPlayer 1.9.2：HLS / DASH / RTSP，自定义 UA 与 Referer，续播、倍速、音轨与字幕轨、外挂 SRT、滚动弹幕、失败重试
- Navigation Compose：首页 → 搜索/分类 → 详情 → 选集 → 播放；直播、历史/收藏/下载、设置 13 个分组子页、站点订阅、直播源、网盘登录、蜘蛛管理
- OkHttp 网络层 + org.json 解析，SharedPreferences 持久化，结果落盘缓存，离线可浏览

## 已接入能力

| 模块 | 说明 |
|---|---|
| CMS / 订阅 | 添加 TVBox `api.php`（`vod_play_url` 支持 `第1集$url#第2集$url`）或普通 JSON 列表；支持自定义请求头、启用开关、编辑删除、首页缓存 |
| Jar 蜘蛛 | `DexClassLoader` 加载 dex 化 jar，反射调用 `init/home/category/detail/search/play`，可自动探测实现类，支持 http/content/本地路径 |
| JS 蜘蛛 | Rhino 引擎执行标准 TVBox JS 脚本，注入 `js.get` / `js.post` / `js.getWithHeaders` 桥接 |
| Python 蜘蛛 | 通过可配置远程 HTTP 服务（`POST /spider`，method + script + params）调用 py 脚本 |
| 直播 EPG | M3U 频道解析（tvg-id / group-title / tvg-logo）+ XMLTV 节目单，展示当前节目与后续节目 |
| 网盘登录 | WebView 扫码登录夸克/百度/阿里/天翼，Cookie 持久化并自动注入播放请求；支持手动粘贴 Cookie |
| 播放增强 | UA/Referer、进度续播、±10 秒、倍速、音轨切换、字幕开关、弹幕开关、遥控器按键、错误重试 |

首次使用：设置 → 站点订阅 添加资源站（或 蜘蛛 添加引擎），设置 → 直播源 填写 M3U/XMLTV 地址，设置 → 网盘 扫码登录。未配置站点时首页使用内置示例内容。

## 构建

GitHub Actions 云端构建，本地零工具链；也可执行 `./gradlew :app:assembleDebug`。
