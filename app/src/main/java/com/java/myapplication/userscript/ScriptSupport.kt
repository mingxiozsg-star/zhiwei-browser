package com.java.myapplication.userscript

import androidx.compose.runtime.mutableStateListOf

/** 读取 assets 里的脚本模板 */
object Assets {
    private var appContext: android.content.Context? = null

    fun init(context: android.content.Context) {
        appContext = context.applicationContext
    }

    private val cache = HashMap<String, String>()

    fun read(path: String): String {
        cache[path]?.let { return it }
        val c = appContext ?: return ""
        val text = runCatching {
            c.assets.open(path).bufferedReader().use { it.readText() }
        }.getOrDefault("")
        if (text.isNotEmpty()) cache[path] = text
        return text
    }
}

/** 用户脚本菜单命令：scriptId -> 命令名列表（顺序即展示顺序） */
object ScriptMenu {
    val items = mutableStateListOf<Pair<String, String>>()

    fun add(scriptId: String, name: String) {
        if (scriptId.isBlank() || name.isBlank()) return
        if (items.contains(scriptId to name)) return
        items.add(scriptId to name)
    }

    fun remove(scriptId: String, name: String) {
        items.remove(scriptId to name)
    }

    fun forCurrent(): List<Pair<String, String>> = items.toList()

    fun clearPage() {
        items.clear()
    }
}

/** 用户脚本 console.log / GM_log，只保留最近 200 条供开发者页查看 */
object ScriptLog {
    data class Entry(val scriptId: String, val message: String, val time: Long = System.currentTimeMillis())

    val entries = mutableStateListOf<Entry>()

    fun add(scriptId: String, message: String) {
        if (message.isBlank()) return
        entries.add(Entry(scriptId, message.take(2000)))
        while (entries.size > 200) entries.removeAt(0)
    }

    fun clear() = entries.clear()

    fun recent(scriptId: String? = null, limit: Int = 50): List<Entry> {
        val src = if (scriptId.isNullOrBlank()) entries.toList() else entries.filter { it.scriptId == scriptId }
        return src.takeLast(limit)
    }
}

/** 宿主 → 浏览器能力回调，由 MainActivity/BrowserViewModel 在初始化时挂上 */
object ScriptCallback {
    /** (url, active) */
    var onOpenTab: ((String, Boolean) -> Unit)? = null
    /** (url, name) */
    var onDownload: ((String, String) -> Unit)? = null
}

/** 用户脚本发起的系统通知 */
object ScriptNotify {
    private const val CHANNEL_ID = "zw_userscript"
    private const val CHANNEL_NAME = "用户脚本通知"

    fun show(context: android.content.Context, title: String, text: String) {
        if (text.isBlank()) return
        runCatching {
            val mgr = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE)
                as android.app.NotificationManager
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val ch = android.app.NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, android.app.NotificationManager.IMPORTANCE_DEFAULT
                )
                mgr.createNotificationChannel(ch)
            }
            val n = android.app.Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title.ifBlank { "用户脚本" })
                .setContentText(text)
                .setAutoCancel(true)
                .build()
            mgr.notify((System.currentTimeMillis() and 0xffff).toInt(), n)
        }
    }
}