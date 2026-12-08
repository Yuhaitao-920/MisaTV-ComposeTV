package com.kniephos.misatv.spider

import com.kniephos.misatv.model.Vod

interface SpiderEngine {
    val name: String
    suspend fun discover(): List<Vod>
    suspend fun detail(id: String): Vod?
    suspend fun playUrl(id: String, episode: Int): String?
}

class JarSpiderEngine : SpiderEngine {
    override val name = "JAR Spider (JVM)"
    override suspend fun discover(): List<Vod> = emptyList()
    override suspend fun detail(id: String): Vod? = null
    override suspend fun playUrl(id: String, episode: Int): String? = null
}

class JsSpiderEngine : SpiderEngine {
    override val name = "JS Spider"
    override suspend fun discover(): List<Vod> = emptyList()
    override suspend fun detail(id: String): Vod? = null
    override suspend fun playUrl(id: String, episode: Int): String? = null
}

class PySpiderEngine : SpiderEngine {
    override val name = "Python Spider"
    override suspend fun discover(): List<Vod> = emptyList()
    override suspend fun detail(id: String): Vod? = null
    override suspend fun playUrl(id: String, episode: Int): String? = null
}

object SpiderManager {
    val engines: List<SpiderEngine> = listOf(JarSpiderEngine(), JsSpiderEngine(), PySpiderEngine())
}
