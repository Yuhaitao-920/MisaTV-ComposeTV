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
)
