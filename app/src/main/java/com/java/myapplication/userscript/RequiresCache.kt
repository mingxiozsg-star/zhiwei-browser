package com.java.myapplication.userscript

import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * @require 依赖缓存：按 URL 抓一次源码，内存里留着给同页/后续页面复用。
 * 依赖不落盘——脚本一旦删掉就不该有残留，重装时重新取即可。
 */
object RequiresCache {
    private const val MAX_ENTRIES = 48
    private const val MAX_BYTES = 2 * 1024 * 1024

    private val cache = ConcurrentHashMap<String, String>()

    fun cached(url: String): String? = cache[url]

    /** 同步下载并缓存；失败返回 null（调用方负责记日志） */
    fun fetch(url: String): String? {
        cache[url]?.let { return it }
        if (url.isBlank()) return null
        val conn = runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull() ?: return null
        return try {
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/124.0.0.0 Safari/537.36")
            val bytes = conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > MAX_BYTES) break
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
            val code = String(bytes, Charsets.UTF_8)
            if (code.isBlank()) null else {
                if (cache.size >= MAX_ENTRIES) cache.clear()
                cache[url] = code
                code
            }
        } catch (e: Exception) {
            null
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    fun clear() = cache.clear()
}
