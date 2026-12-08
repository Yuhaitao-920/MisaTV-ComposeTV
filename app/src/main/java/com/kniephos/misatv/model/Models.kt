package com.kniephos.misatv.model

data class Episode(
    val index: Int,
    val title: String,
    val url: String,
)

data class Vod(
    val id: String,
    val title: String,
    val subtitle: String,
    val cover: String,
    val category: String,
    val year: String,
    val rating: String,
    val description: String,
    val episodes: List<Episode>,
)

data class HomeRow(
    val title: String,
    val items: List<Vod>,
)

data class SiteConfig(
    val name: String,
    val url: String,
    val enabled: Boolean,
)

data class LiveChannel(
    val id: String,
    val name: String,
    val group: String,
    val url: String,
    val logo: String = "",
) : java.io.Serializable

/** XMLTV 节目条目 */
data class EpgProgram(
    val channelId: String,
    val title: String,
    val start: Long,
    val end: Long,
    val description: String = "",
) : java.io.Serializable

/** 用户添加的资源站点 */
data class SiteSource(
    val id: String,
    val name: String,
    val api: String,
    val type: String = "cms",
    val enabled: Boolean = true,
    val headers: String = "",
) : java.io.Serializable

/** 蜘蛛引擎配置 */
data class SpiderConfig(
    val id: String,
    val name: String,
    val type: String,
    val url: String,
    val className: String = "",
    val enabled: Boolean = true,
) : java.io.Serializable

/** 网盘账户 */
data class DriveAccount(
    val id: String,
    val name: String,
    val loginUrl: String,
    val cookie: String = "",
) : java.io.Serializable

/** 播放进度 */
data class PlayProgress(
    val vodId: String,
    val episode: Int,
    val position: Long,
    val duration: Long,
    val updatedAt: Long,
) : java.io.Serializable
