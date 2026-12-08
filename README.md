# MisaTV-ComposeTV

MisaTV 的原生 Kotlin + Jetpack Compose + Media3 ExoPlayer 手机重写版（v3.0.0-phone），页面结构按上游 `yagami-hue/MisaTV` 对齐。

> 该仓库是独立架构重写，**不是** `yagami-hue/MisaTV` 的 1:1 镜像。严格 1:1 镜像见 `Yuhaitao-920/MisaTV-Complete`。

## 架构

- Kotlin 2.3 + Jetpack Compose TV（tv-material 1.1.0 / tv-foundation 1.0.0）
- Media3 ExoPlayer 1.9.2：HLS / DASH / RTSP，自定义 UA 与 Referer，续播、倍速、音轨与字幕轨、外挂 SRT、滚动弹幕、失败重试
- Navigation Compose：与上游一致的 6 个底部入口（首页 / 搜索 / 直播 / 追片 / 功能 / 设置），以及多级页面：详情 → 选集/目录/网盘目录 → 播放；媒体库、下载管理、视频下载与缓存、多端同步、设置 22 个分组子页、站点订阅、直播源、网盘登录、蜘蛛管理
- OkHttp 网络层 + org.json 解析，SharedPreferences 持久化，结果落盘缓存，离线可浏览

## 已接入能力

| 模块 | 说明 |
|---|---|
| CMS / 订阅 | 添加 TVBox `api.php`（`vod_play_url` 支持 `第1集$url#第2集$url`）或普通 JSON 列表；支持自定义请求头、启用开关、编辑删除、首页缓存 |
| TVBox 配置订阅 | 内置 `https://9280.kstore.vip/newwex.json`：解析 `sites` / `lives` / `parses` / `rules` / `headers`；站点管理页可查看导入结果与“测试 newwex”；`csp_*Guard` 导入为蜘蛛配置，配置加固壳 JAR 后可启用 |
| Jar 蜘蛛 | `DexClassLoader` 加载 dex 化 jar，反射调用 `init/home/category/detail/search/play`，可自动探测实现类，支持 http/content/本地路径 |
| JS 蜘蛛 | Rhino 引擎执行标准 TVBox JS 脚本，注入 `js.get` / `js.post` / `js.getWithHeaders` 桥接 |
| Python 蜘蛛 | 通过可配置远程 HTTP 服务（`POST /spider`，method + script + params）调用 py 脚本 |
| 直播 EPG | M3U 频道解析（tvg-id / group-title / tvg-logo）+ XMLTV 节目单，展示当前节目与后续节目 |
| 网盘登录 | WebView 扫码登录夸克/百度/阿里/天翼，Cookie 持久化并自动注入播放请求；支持手动粘贴 Cookie |
| 播放增强 | UA/Referer、进度续播、±10 秒、倍速、音轨切换、字幕开关、弹幕开关、遥控器按键、错误重试 |
| 运行日志 | `files/logs/yyyy-MM-dd.log` 按天写入，启动与打开日志页时清理 7 天前文件；设置 → 运行日志 可查看 / 刷新 / 长按选择 / 复制全部 / 分享导出文件 / 复制路径 / 清空今日 |
| 手机版适配 | 宽度 < 600dp 自动切换触摸布局；顶部栏标题与操作区分行，按钮组自动换行，网格列表限定高度避免溢出/无限测量；显式固定深色主题前景色，修复仅剩按钮/开关可见的黑屏 |
| 上游页面对齐 | 新增「功能」页（一起看/推送/接收流转/内容过滤/无痕/老板键/性能档位）、「追片」分段（历史/收藏）、用户协议、媒体库、WebDAV/局域网同步、aria2 下载、视频下载与边播缓存、目录/网盘目录浏览 |
| 详情页对齐 | 继续播放/从头播放、全源搜索、复制名称、换源、网盘目录、简介展开、演职员、选集定位、相关推荐 |
| 播放器对齐 | 上一集/下一集、选集、线路、换源、睡眠定时、跳过片头/片尾、画面比例、横屏/竖屏全屏、下载、详情、流转、倍速/音轨/字幕/弹幕 |

首次使用：首页会自动导入 newwex 配置；也可到 设置 → 站点订阅 手动导入 TVBox 配置订阅，设置 → 蜘蛛 填写加固壳 JAR 地址以启用 `csp_*Guard` 站点。直播源、网盘登录与未配置站点时的内置示例内容保持原有逻辑。

## 构建

GitHub Actions 云端构建，本地零工具链；也可执行 `./gradlew :app:assembleDebug`。
