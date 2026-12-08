package com.kniephos.misatv.spider

import android.content.Context
import dalvik.system.DexClassLoader
import com.kniephos.misatv.data.HttpClient
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.data.SiteRepository
import com.kniephos.misatv.model.Episode
import com.kniephos.misatv.model.HomeRow
import com.kniephos.misatv.model.SiteSource
import com.kniephos.misatv.model.SpiderConfig
import com.kniephos.misatv.model.Vod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/** TVBox 蜘蛛统一接口：home / category / detail / search / play */
interface SpiderEngine {
    val name: String
    val type: String
    val config: SpiderConfig
    suspend fun home(): List<Vod>
    suspend fun category(kind: String, page: Int): List<Vod> = emptyList()
    suspend fun detail(id: String): Vod?
    suspend fun search(keyword: String, page: Int): List<Vod>
    suspend fun playUrl(id: String, flag: String): String?
}

/** 把蜘蛛返回的原始 JSON 文本映射为统一 Vod 模型 */
internal fun decodeSpiderVods(raw: Any?, engine: SpiderEngine): List<Vod> {
    val text = when (raw) {
        null -> return emptyList()
        is String -> raw
        else -> raw.toString()
    }
    val site = SiteSource(engine.config.id, engine.name, engine.config.url, "spider")
    return SiteRepository.parseList(text, site).map { it.copy(id = "spider::${engine.config.id}::${SiteRepository.splitId(it.id).second}") }
}

internal fun decodeSpiderVod(raw: Any?, engine: SpiderEngine): Vod? = decodeSpiderVods(raw, engine).firstOrNull()

internal fun decodePlayUrl(raw: Any?): String? {
    val text = raw?.toString()?.trim().orEmpty()
    if (text.isBlank()) return null
    return when {
        text.startsWith("{") -> runCatching {
            val o = JSONObject(text)
            val urls = o.optJSONArray("url") ?: return null
            (0 until urls.length()).mapNotNull { urls.optString(it).ifBlank { null } }.firstOrNull()
        }.getOrNull()
        text.startsWith("[") -> runCatching {
            val arr = org.json.JSONArray(text)
            (0 until arr.length()).mapNotNull { arr.optString(it).ifBlank { null } }.firstOrNull()
        }.getOrNull()
        else -> SiteRepository.parsePlayUrl(text).firstOrNull()?.url ?: text.substringBefore(',')
    }
}

/** JAR 蜘蛛：DexClassLoader 加载 dex 化 jar，反射调用 TVBox Spider 契约方法 */
class JarSpiderEngine(
    override val config: SpiderConfig,
    private val appContext: Context,
) : SpiderEngine {
    override val name get() = config.name
    override val type = "jar"

    private var instance: Any? = null
    private var loader: ClassLoader? = null

    private suspend fun ensureLoaded() = withContext(Dispatchers.IO) {
        if (instance != null) return@withContext
        val file = resolveJar(config.url) ?: error("JAR 文件不存在: ${config.url}")
        val dexDir = File(appContext.cacheDir, "dex/${config.id}").apply { mkdirs() }
        loader = DexClassLoader(file.absolutePath, dexDir.absolutePath, null, appContext.classLoader)
        val clazz = config.className.ifBlank { findSpiderClass(file, loader!!) }
            ?: error("未找到 Spider 实现类，请在配置中指定类名")
        val cls = Class.forName(clazz, true, loader!!)
        instance = cls.getDeclaredConstructor().newInstance().also { spider ->
            runCatching {
                cls.getMethod("init", Context::class.java).invoke(spider, appContext)
            }.onFailure {
                runCatching { cls.getMethod("init").invoke(spider) }
            }
        }
    }

    private fun resolveJar(url: String): File? {
        if (url.isBlank()) return null
        val target = File(appContext.cacheDir, "spiders/${config.id}.jar").apply { parentFile?.mkdirs() }
        when {
            url.startsWith("http", true) -> {
                HttpClient.get(url).toByteArray().let { target.writeBytes(it) }
            }
            url.startsWith("content://") -> {
                appContext.contentResolver.openInputStream(android.net.Uri.parse(url))?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
            else -> {
                val source = File(url.removePrefix("file://"))
                if (source.exists()) return source
            }
        }
        return if (target.exists()) target else null
    }

    private fun findSpiderClass(jar: File, loader: ClassLoader): String? {
        val candidates = mutableListOf<String>()
        java.util.zip.ZipFile(jar).use { zip ->
            zip.entries().asSequence()
                .map { it.name }
                .filter { it.endsWith(".class") && !it.contains('$') }
                .forEach { entry ->
                    val name = entry.removeSuffix(".class").replace('/', '.')
                    if (name.contains("spider", true) || name.contains("api", true)) candidates += name
                }
        }
        return candidates.firstOrNull { name ->
            runCatching {
                val c = Class.forName(name, false, loader)
                c.getMethod("home").declaringClass != null
            }.getOrDefault(false)
        } ?: candidates.firstOrNull()
    }

    private suspend fun call(method: String, vararg args: Any?): Any? {
        ensureLoaded()
        val target = instance ?: return null
        val types = args.map { arg -> arg?.javaClass ?: String::class.java }.toTypedArray()
        val m = runCatching { target.javaClass.getMethod(method, *types) }.getOrNull()
            ?: target.javaClass.methods.firstOrNull { it.name == method && it.parameterTypes.size == args.size }
            ?: return null
        return runCatching { m.invoke(target, *args) }.getOrNull()
    }

    private suspend fun callText(method: String, vararg args: Any?): String? = call(method, *args)?.toString()

    override suspend fun home(): List<Vod> = decodeSpiderVods(callText("home"), this)
    override suspend fun category(kind: String, page: Int): List<Vod> =
        decodeSpiderVods(callText("category", kind, page), this)
    override suspend fun detail(id: String): Vod? =
        decodeSpiderVod(callText("detail", SiteRepository.splitId(id).second), this)
    override suspend fun search(keyword: String, page: Int): List<Vod> =
        decodeSpiderVods(callText("search", keyword, page), this)
    override suspend fun playUrl(id: String, flag: String): String? =
        decodePlayUrl(callText("play", flag, SiteRepository.splitId(id).second))
}

/** JS 蜘蛛：Rhino 引擎，注入 js.get / js.post 网络桥接，执行标准 TVBox JS 脚本 */
class JsSpiderEngine(
    override val config: SpiderConfig,
) : SpiderEngine {
    override val name get() = config.name
    override val type = "js"

    private val headers by lazy { HttpClient.parseHeaders(SettingsStore.get("js_headers_${config.id}")) }
    private var script: String? = null

    class JsBridge(private val headers: Map<String, String>) {
        fun get(url: String): String = HttpClient.get(url, headers)
        fun post(url: String, body: String): String = HttpClient.post(url, body, headers, mediaType = "application/x-www-form-urlencoded")
        fun getWithHeaders(url: String, extra: String): String =
            HttpClient.get(url, headers + HttpClient.parseHeaders(extra))
    }

    private suspend fun prepare(): Pair<org.mozilla.javascript.Context, org.mozilla.javascript.Scriptable> {
        val source = script ?: withContext(Dispatchers.IO) {
            val text = if (config.url.startsWith("http", true)) HttpClient.get(config.url, headers)
            else File(config.url.removePrefix("file://")).readText()
            text.also { script = it }
        }
        val cx = org.mozilla.javascript.Context.enter()
        cx.optimizationLevel = -1
        val scope = cx.initStandardObjects()
        org.mozilla.javascript.ScriptableObject.putProperty(
            scope, "js", org.mozilla.javascript.Context.javaToJS(JsBridge(headers), scope)
        )
        cx.evaluateString(scope, source, config.name, 1, null)
        return cx to scope
    }

    private suspend fun call(name: String, vararg args: Any?): String? {
        val (cx, scope) = prepare()
        return try {
            val result = org.mozilla.javascript.ScriptableObject.callMethod(
                scope, name, args.map { it as Any? }.toTypedArray()
            )
            org.mozilla.javascript.Context.toString(result)
        } catch (_: Exception) {
            null
        } finally {
            org.mozilla.javascript.Context.exit()
        }
    }

    override suspend fun home(): List<Vod> = decodeSpiderVods(call("home"), this)
    override suspend fun category(kind: String, page: Int): List<Vod> =
        decodeSpiderVods(call("category", kind, page), this)
    override suspend fun detail(id: String): Vod? =
        decodeSpiderVod(call("detail", SiteRepository.splitId(id).second), this)
    override suspend fun search(keyword: String, page: Int): List<Vod> =
        decodeSpiderVods(call("search", keyword, page), this)
    override suspend fun playUrl(id: String, flag: String): String? =
        decodePlayUrl(call("play", flag, SiteRepository.splitId(id).second))
}

/** Python 蜘蛛：通过可配置的远程 HTTP 服务调用本地/局域网 Python 脚本 */
class PySpiderEngine(
    override val config: SpiderConfig,
) : SpiderEngine {
    override val name get() = config.name
    override val type = "py"

    private suspend fun call(method: String, vararg params: String): String? = withContext(Dispatchers.IO) {
        val base = config.url.trim().trimEnd('/')
        val body = JSONObject().apply {
            put("method", method)
            put("script", config.className)
            put("params", org.json.JSONArray(params.toList()))
        }.toString()
        runCatching { HttpClient.post("$base/spider", body) }.getOrNull()
    }

    override suspend fun home(): List<Vod> = decodeSpiderVods(call("home"), this)
    override suspend fun category(kind: String, page: Int): List<Vod> =
        decodeSpiderVods(call("category", kind, page.toString()), this)
    override suspend fun detail(id: String): Vod? =
        decodeSpiderVod(call("detail", SiteRepository.splitId(id).second), this)
    override suspend fun search(keyword: String, page: Int): List<Vod> =
        decodeSpiderVods(call("search", keyword, page.toString()), this)
    override suspend fun playUrl(id: String, flag: String): String? =
        decodePlayUrl(call("play", flag, SiteRepository.splitId(id).second))
}

/** 蜘蛛注册中心：配置持久化、实例管理、聚合数据 */
object SpiderManager {
    private const val PREFIX = "cfg_spider_"
    private var appContext: Context? = null

    fun init(context: Context) { appContext = context.applicationContext }

    fun configs(): List<SpiderConfig> = SettingsStore.list(PREFIX).mapNotNull {
        runCatching {
            val o = JSONObject(it)
            SpiderConfig(
                o.optString("id"), o.optString("name", "蜘蛛"), o.optString("type", "js"),
                o.optString("url"), o.optString("className"), o.optBoolean("enabled", true),
            )
        }.getOrNull()
    }

    fun save(config: SpiderConfig) = SettingsStore.putAt(
        PREFIX, config.id, JSONObject().apply {
            put("id", config.id); put("name", config.name); put("type", config.type)
            put("url", config.url); put("className", config.className); put("enabled", config.enabled)
        }.toString(),
    )

    fun delete(id: String) = SettingsStore.removeAt(PREFIX, id)

    fun toggle(id: String): Boolean {
        val c = configs().firstOrNull { it.id == id } ?: return false
        val next = !c.enabled
        save(c.copy(enabled = next))
        return next
    }

    fun engines(): List<SpiderEngine> = configs().filter { it.enabled }.mapNotNull { config ->
        runCatching {
            when (config.type) {
                "jar" -> JarSpiderEngine(config, appContext ?: error("SpiderManager 未初始化"))
                "py" -> PySpiderEngine(config)
                else -> JsSpiderEngine(config)
            }
        }.getOrNull()
    }

    suspend fun home(): List<HomeRow> = withContext(Dispatchers.IO) {
        engines().mapNotNull { engine ->
            runCatching { engine.home() }.getOrNull()?.takeIf { it.isNotEmpty() }
                ?.let { HomeRow(engine.name, it) }
        }
    }

    suspend fun search(query: String): List<Vod> = withContext(Dispatchers.IO) {
        engines().flatMap { engine -> runCatching { engine.search(query, 1) }.getOrDefault(emptyList()) }
    }

    suspend fun detail(id: String): Vod? {
        val parts = id.split("::")
        if (parts.size < 3 || parts[0] != "spider") return null
        val engine = engines().firstOrNull { it.config.id == parts[1] } ?: return null
        return engine.detail(id)
    }

    suspend fun playUrl(id: String, episode: Int): String? {
        val parts = id.split("::")
        if (parts.size < 3 || parts[0] != "spider") return null
        val engine = engines().firstOrNull { it.config.id == parts[1] } ?: return null
        return engine.playUrl(id, episode.toString())
    }
}
