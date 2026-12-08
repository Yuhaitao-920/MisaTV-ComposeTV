package com.kniephos.misatv.data

import com.kniephos.misatv.model.Episode
import com.kniephos.misatv.model.HomeRow
import com.kniephos.misatv.model.LiveChannel
import com.kniephos.misatv.model.SiteConfig
import com.kniephos.misatv.model.Vod

private const val STREAM = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

private val titles = listOf(
    "星际漫游", "深海回声", "山野来信", "霓虹之城", "时间边缘", "无声证明",
    "荒原列车", "夏日航线", "雾中灯塔", "第七封信", "南方的雨", "最后的信号",
)

private val desc = "这是一段用于演示原生 Compose TV 重写版的示例内容。完整数据源接口已经预留，接入真实 TVBox Spider 或 CMS 订阅后即可替换为线上数据。"

val sampleVods: List<Vod> = (0 until 36).map { i ->
    Vod(
        id = "vod-$i",
        title = titles[i % titles.size],
        subtitle = "更新至第 ${12 + i % 20} 集 · ${2018 + i % 8}",
        cover = "https://picsum.photos/seed/misatv$i/400/600",
        category = listOf("电影", "剧集", "综艺", "动漫")[i % 4],
        year = (2018 + i % 8).toString(),
        rating = "${(6 + (i % 35) / 10.0).toString().take(3)}",
        description = desc,
        episodes = (1..12).map { ep ->
            Episode(ep, "第 $ep 集", STREAM)
        },
    )
}

val homeRows: List<HomeRow> = listOf(
    HomeRow("继续观看", sampleVods.take(12)),
    HomeRow("今日推荐", sampleVods.drop(2).take(12)),
    HomeRow("热播剧集", sampleVods.filter { it.category == "剧集" }.take(12)),
    HomeRow("最新电影", sampleVods.filter { it.category == "电影" }.take(12)),
    HomeRow("综艺精选", sampleVods.filter { it.category == "综艺" }.take(12)),
    HomeRow("动漫专区", sampleVods.filter { it.category == "动漫" }.take(12)),
)

val liveChannels: List<LiveChannel> = (1..24).map { i ->
    LiveChannel(
        id = "live-$i",
        name = "频道 $i",
        group = listOf("央视", "卫视", "地方", "影视")[i % 4],
        url = STREAM,
    )
}

val sampleSites: List<SiteConfig> = listOf(
    SiteConfig("示例资源站 A", "https://example.com/a", true),
    SiteConfig("示例资源站 B", "https://example.com/b", true),
    SiteConfig("示例资源站 C", "https://example.com/c", false),
)
