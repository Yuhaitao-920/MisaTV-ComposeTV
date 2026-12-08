package com.kniephos.misatv.data

import com.kniephos.misatv.model.Vod

object AppRepositories {
    fun homeRows() = homeRows

    fun detail(id: String): Vod? = sampleVods.find { it.id == id }

    fun search(query: String): List<Vod> {
        if (query.isBlank()) return emptyList()
        return sampleVods.filter {
            it.title.contains(query, true) || it.category.contains(query, true)
        }
    }

    fun byCategory(category: String): List<Vod> =
        if (category == "全部") sampleVods else sampleVods.filter { it.category == category }

    fun sites() = sampleSites

    fun history(): List<Vod> = sampleVods.take(10)

    fun favorites(): List<Vod> = sampleVods.filter { it.id.hashCode() % 3 == 0 }

    fun downloads(): List<Vod> = sampleVods.filter { it.id.hashCode() % 5 == 0 }
}
