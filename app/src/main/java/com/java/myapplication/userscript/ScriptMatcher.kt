package com.java.myapplication.userscript

/**
 * @match / @include / @exclude 匹配。
 * @match 遵循 Tampermonkey 的子集语法：`<scheme>://<host><path>`，支持 `*` 通配与 `*.` 前缀。
 * @include 按「含通配符的字符串」处理；@exclude 命中就跳过。
 */
object ScriptMatcher {

    fun appliesTo(script: Userscript, url: String): Boolean {
        if (!script.enabled) return false
        if (!com.java.myapplication.Settings.userscriptsEnabled) return false
        return matchUrl(script, url)
    }

    /**
     * 纯规则匹配，不读任何总开关与启用状态。
     * 给插件等其他扩展体系复用（它们有自己的总开关）。
     */
    fun matchUrl(script: Userscript, url: String): Boolean {
        if (!url.startsWith("http://") && !url.startsWith("https://") && !url.startsWith("file://")) return false
        if (script.excludes.any { wildcard(it, url) }) return false
        val inc = script.includes.any { wildcard(it, url) }
        if (inc) return true
        if (script.matches.isEmpty() && script.includes.isEmpty()) return false
        return script.matches.any { match(it, url) }
    }

    /** @include 风格：整串通配 */
    private fun wildcard(pattern: String, url: String): Boolean {
        val p = pattern.trim()
        if (p.isEmpty()) return false
        if (p.startsWith("/") && p.endsWith("/") && p.length > 2) {
            return runCatching { Regex(p.substring(1, p.length - 1)).containsMatchIn(url) }.getOrDefault(false)
        }
        return globToRegex(p).containsMatchIn(url)
    }

    /** @match 风格 */
    fun match(pattern: String, url: String): Boolean {
        val p = pattern.trim()
        if (p.isEmpty()) return false
        // 不支持 @match 的写法时退回 @include 语义，宽容一点
        if (!p.contains("://")) return wildcard(p, url)
        val schemeEnd = p.indexOf("://")
        val scheme = p.substring(0, schemeEnd)
        val rest = p.substring(schemeEnd + 3)
        val slash = rest.indexOf('/')
        val host = if (slash < 0) rest else rest.substring(0, slash)
        val path = if (slash < 0) "/" else rest.substring(slash)

        val uSchemeEnd = url.indexOf("://")
        if (uSchemeEnd < 0) return false
        val uScheme = url.substring(0, uSchemeEnd)
        val uRest = url.substring(uSchemeEnd + 3)
        val uSlash = uRest.indexOf('/')
        val uHostRaw = (if (uSlash < 0) uRest else uRest.substring(0, uSlash)).substringBefore('?')
        val uPath = (if (uSlash < 0) "/" else uRest.substring(uSlash)).ifEmpty { "/" }

        if (!schemeMatch(scheme, uScheme)) return false
        if (!hostMatch(host, uHostRaw)) return false
        return globToRegex(path, anchored = true).containsMatchIn(uPath.substringBefore('#'))
    }

    private fun schemeMatch(pat: String, actual: String): Boolean {
        if (pat == "*") return actual == "http" || actual == "https" || actual == "file" || actual == "ftp"
        if (pat == "http*") return actual.startsWith("http")
        return pat.equals(actual, true)
    }

    private fun hostMatch(pat: String, actual: String): Boolean {
        val p = pat.lowercase()
        val a = actual.lowercase()
        if (p == "*") return true
        if (p == "*.") return false
        if (p.startsWith("*.")) {
            val base = p.substring(2)
            return a == base || a.endsWith(".$base")
        }
        return p == a
    }

    private fun globToRegex(pattern: String, anchored: Boolean = false): Regex {
        val sb = StringBuilder()
        if (anchored) sb.append('^')
        var i = 0
        while (i < pattern.length) {
            when (val c = pattern[i]) {
                '*' -> {
                    // `*` 在 host 段不跨 `/`，这里统一用贪婪匹配即可
                    sb.append(".*")
                }
                '.', '(', ')', '+', '|', '^', '$', '\\', '[', ']', '{', '}', '?' -> sb.append('\\').append(c)
                else -> sb.append(c)
            }
            i++
        }
        if (anchored) sb.append('$')
        return runCatching { Regex(sb.toString()) }.getOrElse { Regex("""\b\B""") }
    }
}