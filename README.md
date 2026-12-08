# MisaTV-ComposeTV

MisaTV 的原生 Kotlin + Jetpack Compose TV 重写版。

> 该仓库是独立架构重写，**不是** `yagami-hue/MisaTV` 的 1:1 镜像。严格 1:1 镜像见 `Yuhaitao-920/MisaTV-Complete`。

## 架构

- Kotlin 2.3 + Jetpack Compose TV (tv-material 1.1.0 / tv-foundation 1.0.0)
- Media3 ExoPlayer 1.9.2（HLS / DASH）
- Navigation Compose，支持首页 → 分类 → 详情 → 选集 → 播放的多级路由，以及设置的多级子页面
- 数据层：Repository + SharedPreferences 设置存储；SpiderEngine 接口预留 jar/js/py 三类引擎

## 构建

GitHub Actions 云端构建，本地零工具链。也可执行 `./gradlew :app:assembleDebug`。
