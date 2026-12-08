package com.kniephos.misatv.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.kniephos.misatv.util.AppLog
import java.util.concurrent.TimeUnit

/**
 * 全局网络客户端。所有订阅、蜘蛛、EPG 与网盘取流共用，
 * 统一超时、重定向与请求头解析规则。
 */
object HttpClient {
    const val DEFAULT_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /** 解析 UI 中多行 "Key: Value" 格式的自定义请求头 */
    fun parseHeaders(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.lineSequence()
            .mapNotNull { line ->
                val idx = line.indexOf(':')
                if (idx <= 0) null
                else line.substring(0, idx).trim() to line.substring(idx + 1).trim()
            }
            .filter { it.first.isNotEmpty() }
            .toMap()
    }

    private fun build(url: String, headers: Map<String, String>, ua: String): Request.Builder {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", ua)
            .header("Accept", "*/*")
        headers.forEach { (k, v) -> builder.header(k, v) }
        return builder
    }

    fun get(url: String, headers: Map<String, String> = emptyMap(), ua: String = DEFAULT_UA): String {
        return try {
            val response = client.newCall(build(url, headers, ua).get().build()).execute()
            response.use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: $url")
                resp.body?.string().orEmpty()
            }
        } catch (e: Exception) {
            AppLog.e("HttpClient", "GET 失败：$url", e)
            throw e
        }
    }

    fun post(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        ua: String = DEFAULT_UA,
        mediaType: String = "application/json; charset=utf-8",
    ): String {
        return try {
            val payload = body.toRequestBody(mediaType.toMediaType())
            val response = client.newCall(build(url, headers, ua).post(payload).build()).execute()
            response.use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: $url")
                resp.body?.string().orEmpty()
            }
        } catch (e: Exception) {
            AppLog.e("HttpClient", "POST 失败：$url", e)
            throw e
        }
    }

    /** 仅探测可达性，返回状态码；不可达返回 -1 */
    fun probe(url: String, headers: Map<String, String> = emptyMap()): Int = try {
        val response = client.newCall(build(url, headers, DEFAULT_UA).head().build()).execute()
        response.use { it.code }
    } catch (_: Exception) {
        -1
    }
}
