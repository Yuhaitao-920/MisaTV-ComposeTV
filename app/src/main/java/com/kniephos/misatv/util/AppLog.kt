package com.kniephos.misatv.util

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 轻量级本地运行日志。
 * - 每天一个文件：logs/yyyy-MM-dd.log
 * - 应用启动与打开日志页时清理 7 天前的日志
 * - 仅落盘必要诊断信息，不记录 Cookie 等敏感内容
 */
object AppLog {
    private const val LOG_TAG = "MisaTV"
    private const val RETENTION_DAYS = 7
    private const val MAX_READ_CHARS = 200_000

    @Volatile
    private var logDir: File? = null

    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.CHINA)
    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply { isLenient = false }
    private val logNameRegex = Regex("\\d{4}-\\d{2}-\\d{2}\\.log")

    fun init(context: Context) {
        logDir = File(context.applicationContext.filesDir, "logs").apply { mkdirs() }
        cleanup()
        i(LOG_TAG, "运行日志已启用，目录=${logDir?.absolutePath.orEmpty()}，保留 $RETENTION_DAYS 天")
    }

    fun i(tag: String, message: String) {
        Log.i(tag, message)
        write("I", tag, message, null)
    }

    fun w(tag: String, message: String) {
        Log.w(tag, message)
        write("W", tag, message, null)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
        write("E", tag, message, throwable)
    }

    @Synchronized
    private fun write(level: String, tag: String, message: String, throwable: Throwable?) {
        val dir = logDir ?: return
        runCatching {
            val now = Date()
            val file = File(dir, "${dayFormat.format(now)}.log")
            val stack = throwable?.let {
                StringWriter().use { sw ->
                    it.printStackTrace(PrintWriter(sw))
                    sw.toString()
                }
            }.orEmpty()
            val line = "${timeFormat.format(now)} $level/$tag $message\n${stack.ifBlank { "" }}\n"
            file.appendText(line, Charsets.UTF_8)
        }.onFailure { Log.w(LOG_TAG, "写入运行日志失败", it) }
    }

    @Synchronized
    fun cleanup() {
        val dir = logDir ?: return
        val cutoff = System.currentTimeMillis() - RETENTION_DAYS * 24L * 60L * 60L * 1000L
        dir.listFiles { file -> file.isFile && logNameRegex.matches(file.name) }
            ?.forEach { file ->
                val day = runCatching { dayFormat.parse(file.name.removeSuffix(".log"))?.time }.getOrNull()
                if (day != null && day < cutoff) {
                    runCatching {
                        if (file.delete()) Log.i(LOG_TAG, "删除过期日志：${file.name}")
                    }.onFailure { Log.w(LOG_TAG, "删除过期日志失败：${file.name}", it) }
                }
            }
    }

    @Synchronized
    fun todayFile(): File? = logDir?.let { File(it, "${dayFormat.format(Date())}.log") }

    @Synchronized
    fun readToday(): String {
        cleanup()
        val file = todayFile() ?: return "尚未初始化日志目录"
        if (!file.exists()) return "今日暂无运行日志"
        val text = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        return if (text.length > MAX_READ_CHARS) text.takeLast(MAX_READ_CHARS) else text
    }

    @Synchronized
    fun clearToday(): String {
        val file = todayFile() ?: return "尚未初始化日志目录"
        return runCatching {
            if (file.exists()) file.writeText("", Charsets.UTF_8)
            "今日日志已清空"
        }.getOrDefault("清空失败")
    }

    /** 通过系统分享面板导出今日日志文件。 */
    fun shareToday(context: Context): String {
        cleanup()
        val file = todayFile() ?: return "尚未初始化日志目录"
        if (!file.exists()) file.writeText("今日暂无运行日志", Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context.applicationContext,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "MisaTV 运行日志 ${dayFormat.format(Date())}")
            putExtra(Intent.EXTRA_TEXT, "日志文件：${file.name}")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "导出运行日志").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        return "已打开分享面板：${file.name}"
    }
}
