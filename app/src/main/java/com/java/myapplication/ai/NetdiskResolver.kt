package com.java.myapplication.ai

import org.json.JSONObject

/**
 * 网盘 / 付费墙页面的直链解析。
 *
 * 设计原则：
 * 1. 纯客户端。不去请求第三方「解析接口」，那类服务既不稳定也不安全（会拿到你的分享链接）。
 *    这里做的是「把页面上本来就存在、只是被弹窗和按钮藏起来的地址挖出来」。
 * 2. 两级策略。先用 [RESOLVE_JS] 在页内做一次全面扫描（链接 / data-* / 隐藏表单 / JS 变量），
 *    再由 [DirectLinkProbe] 用 HEAD 探测筛掉死链与 HTML 页，只留真正的文件响应。
 * 3. 不改 DOM 结构做危险操作。清弹窗（[CLEAR_POPUPS_JS]）只移除「明确是遮罩/浮层」的元素，
 *    不会动正文容器，避免把页面清成白板。
 */
object NetdiskResolver {

    /** 常见网盘与下载站域名，用于在结果里做标注（不做特殊逻辑，仅供模型参考） */
    private val NETDISK_HOSTS = listOf(
        "pan.baidu.com" to "百度网盘",
        "aliyundrive.com" to "阿里云盘",
        "alipan.com" to "阿里云盘",
        "cloud.189.cn" to "天翼云盘",
        "pan.xunlei.com" to "迅雷云盘",
        "pan.quark.cn" to "夸克网盘",
        "115.com" to "115",
        "weiyun.com" to "微云",
        "lanzou" to "蓝奏云",
        "123pan.com" to "123 云盘",
        "caiyun.139.com" to "移动云盘",
        "drive.uc.cn" to "UC 网盘",
    )

    /** 页面所属网盘的名字；不是已知网盘则返回空串 */
    fun labelOf(url: String): String {
        val u = url.lowercase()
        return NETDISK_HOSTS.firstOrNull { u.contains(it.first) }?.second ?: ""
    }

    /**
     * 页内扫描脚本。
     *
     * 返回 JSON：
     * {
     *   host, label,
     *   items: [ {u, t, src} ]   // u=地址 t=文字 src=来源(link/data/form/js)
     *   blocked: N               // 识别到的遮罩/弹窗数量
     * }
     *
     * [keyword] 只在「文字或地址包含它」时保留；空串则不过滤。
     */
    fun resolveJs(keyword: String, limit: Int): String = """
        (function(){
          var KW = __KW__, LIMIT = __LIMIT__;
          var out = [], seen = {};
          var FILE_RE = /\.(zip|rar|7z|tar|gz|bz2|xz|apk|ipa|exe|msi|dmg|pkg|deb|rpm|iso|img|bin|pdf|epub|mobi|azw3|mp4|mkv|avi|mov|wmv|flv|webm|mp3|flac|wav|ape|aac|jpg|jpeg|png|gif|webp|svg|txt|md|csv|json|xml|doc|docx|xls|xlsx|ppt|pptx|torrent)(\?|#|${'$'})/i;

          function push(u, t, src){
            if(!u) return;
            u = (u + '').trim();
            if(u.indexOf('//') === 0) u = location.protocol + u;
            if(u.indexOf('http') !== 0 && u.charAt(0) !== '/') return;
            if(u.indexOf('javascript:') === 0 || u.indexOf('data:image') === 0) return;
            if(u === '#' || u.length < 6) return;
            if(KW && (u + ' ' + t).toLowerCase().indexOf(KW.toLowerCase()) < 0) return;
            if(seen[u]) return;
            seen[u] = 1;
            out.push({u: u.slice(0, 900), t: ((t||'')+'').replace(/\s+/g,' ').trim().slice(0,90), src: src});
          }

          // 1) 所有 a[href]
          var as = document.querySelectorAll('a[href]');
          for(var i=0;i<as.length;i++){
            var a = as[i], href = a.getAttribute('href') || '';
            push(a.href || href, a.innerText || a.getAttribute('title') || a.getAttribute('aria-label'), FILE_RE.test(href) ? 'file' : 'link');
          }

          // 2) data-* 属性里藏着的地址（网盘的下载接口常放这里）
          var all = document.querySelectorAll('*[data-url],*[data-href],*[data-src],*[data-link],*[data-download],*[data-downurl],*[data-real-url]');
          for(var j=0;j<all.length && j<1200;j++){
            var e = all[j];
            ['data-url','data-href','data-src','data-link','data-download','data-downurl','data-real-url'].forEach(function(k){
              var v = e.getAttribute(k);
              if(v) push(v, (e.innerText||e.getAttribute('title')||k), 'data');
            });
          }

          // 3) video / audio / source 的直接 src
          var ms = document.querySelectorAll('video[src],audio[src],source[src],iframe[src]');
          for(var k2=0;k2<ms.length;k2++){
            var m = ms[k2];
            push(m.getAttribute('src'), m.getAttribute('title') || m.tagName.toLowerCase(), 'media');
          }

          // 4) 内联脚本 / 全局变量里的直链字面量
          var html = document.documentElement ? document.documentElement.innerHTML : '';
          var re = /https?:\/\/[^\s"'<>\\]+?\.(?:zip|rar|7z|tar|gz|apk|ipa|exe|msi|dmg|pkg|deb|iso|img|bin|pdf|epub|mp4|mkv|avi|mov|wmv|flv|webm|mp3|flac|wav|ape|aac|torrent)(?:\?[^\s"'<>\\]*)?/gi;
          var mm, guard = 0;
          while((mm = re.exec(html)) !== null && guard++ < 400){
            push(mm[0], 'inline-script', 'js');
          }

          // 5) 统计可能的遮罩层，供 clear_popups 参考
          var blocked = document.querySelectorAll(
            '[class*=mask],[class*=overlay],[class*=modal],[class*=dialog],[class*=paywall],[class*=vip-guide]'
          ).length;

          return JSON.stringify({
            host: location.host,
            url: location.href,
            items: out.slice(0, LIMIT),
            total: out.length,
            blocked: blocked
          });
        })();
    """.trimIndent()
        .replace("__KW__", JSONObject.quote(keyword))
        .replace("__LIMIT__", limit.coerceIn(5, 60).toString())

    /**
     * 只列「像文件」的地址，速度快，不探测。
     * 返回每行一条：`地址 || 文字`。
     */
    fun directLinksJs(limit: Int, includeBlob: Boolean): String = """
        (function(){
          var LIMIT = __LIMIT__, BLOB = __BLOB__;
          var FILE_RE = /\.(zip|rar|7z|tar|gz|bz2|xz|apk|ipa|exe|msi|dmg|pkg|deb|rpm|iso|img|bin|pdf|epub|mobi|azw3|mp4|mkv|avi|mov|wmv|flv|webm|mp3|flac|wav|ape|aac|torrent)(\?|#|${'$'})/i;
          var out = [], seen = {};
          // 性能保护：单页最多扫 2500 个节点
          var scan = document.querySelectorAll('a[href],video[src],audio[src],source[src],*[data-url],*[data-download]');
          for(var i=0;i<scan.length && i<2500 && out.length<LIMIT;i++){
            var e = scan[i];
            var cands = [
              e.getAttribute('href'), e.getAttribute('src'),
              e.getAttribute('data-url'), e.getAttribute('data-download')
            ];
            for(var c=0;c<cands.length;c++){
              var u = cands[c];
              if(!u) continue;
              if(u.indexOf('//') === 0) u = location.protocol + u;
              var ok = FILE_RE.test(u);
              if(!ok && BLOB && (u.indexOf('blob:') === 0 || u.indexOf('data:') === 0)) ok = true;
              if(!ok) continue;
              var abs = u;
              try { abs = new URL(u, location.href).href; } catch(err) { continue; }
              if(seen[abs]) continue;
              seen[abs] = 1;
              out.push(abs.slice(0,900) + ' || ' + ((e.innerText||e.tagName)+'').replace(/\s+/g,' ').trim().slice(0,70));
            }
          }
          return JSON.stringify({url: location.href, items: out});
        })();
    """.trimIndent()
        .replace("__LIMIT__", limit.coerceIn(5, 100).toString())
        .replace("__BLOB__", if (includeBlob) "true" else "false")

    /**
     * 清弹窗。只移除明确的遮罩 / 浮层 / 付费引导，不动正文容器。
     *
     * [aggressive] = true 时连带清掉「position:fixed 且覆盖面积大」的元素。
     * 同时恢复被锁的滚动（很多付费墙靠 body{overflow:hidden} 禁止滚动）。
     */
    fun clearPopupsJs(aggressive: Boolean): String = """
        (function(){
          var AGGR = __AGGR__;
          var killed = 0, kept = 0;

          // 正文容器白名单：命中它们的绝不删
          function isContent(el){
            var t = (el.tagName||'').toLowerCase();
            if(t === 'html' || t === 'body' || t === 'main' || t === 'article') return true;
            var id = (el.id||'') + ' ' + (el.className||'');
            return /(^|\s)(content|main|article|post|detail|player|video-wrap)(\s|${'$'})/i.test(id);
          }

          var sel = [
            '[class*=paywall]','[class*=vip-guide]','[class*=vip-tip]','[class*=vipMask]','[class*=vip-mask]',
            '[class*=buy-tip]','[class*=charge]','[class*=recharge]','[class*=purchase]',
            '[class*=mask]','[class*=overlay]','[class*=modal]','[class*=dialog]','[class*=popup]',
            '[class*=pop-box]','[class*=guide-layer]','[class*=login-guide]',
            '[id*=paywall]','[id*=vipmask]','[id*=mask]','[id*=overlay]'
          ].join(',');

          var els = document.querySelectorAll(sel);
          for(var i=0;i<els.length && i<300;i++){
            var el = els[i];
            if(isContent(el)) { kept++; continue; }
            var r;
            try { r = el.getBoundingClientRect(); } catch(e) { continue; }
            // 太小的多半是图标 / 文字片段，不动
            if(r.width < 60 || r.height < 40) { kept++; continue; }
            try { el.remove(); killed++; } catch(e2){}
          }

          if(AGGR){
            var fixed = document.querySelectorAll('body *');
            for(var j=0;j<fixed.length && j<1500;j++){
              var e3 = fixed[j];
              if(isContent(e3)) continue;
              var cs;
              try { cs = getComputedStyle(e3); } catch(e4) { continue; }
              if(cs.position !== 'fixed' && cs.position !== 'absolute') continue;
              var z = parseInt(cs.zIndex, 10);
              if(isNaN(z) || z < 100) continue;
              var rr;
              try { rr = e3.getBoundingClientRect(); } catch(e5) { continue; }
              // 覆盖大半个屏幕的浮层才清
              if(rr.width >= window.innerWidth * 0.7 && rr.height >= window.innerHeight * 0.5){
                try { e3.remove(); killed++; } catch(e6){}
              }
            }
          }

          // 恢复被付费墙锁住的滚动
          var unlocked = 0;
          [document.documentElement, document.body].forEach(function(n){
            if(!n) return;
            try {
              var cs = getComputedStyle(n);
              if(cs.overflow === 'hidden' || cs.overflowY === 'hidden'){
                n.style.setProperty('overflow', 'auto', 'important');
                n.style.setProperty('overflow-y', 'auto', 'important');
                n.style.setProperty('position', 'static', 'important');
                unlocked++;
              }
            } catch(e7){}
          });

          return JSON.stringify({killed: killed, kept: kept, unlocked: unlocked});
        })();
    """.trimIndent().replace("__AGGR__", if (aggressive) "true" else "false")

    /**
     * 给候选地址打分，排在前面的更可能是「真直链」。
     * 不做网络请求，纯字符串启发式，速度是 0 成本。
     */
    fun score(url: String, text: String, src: String): Int {
        var s = 0
        val u = url.lowercase()
        val t = text.lowercase()
        if (Regex("\\.(zip|rar|7z|tar|gz|apk|ipa|exe|msi|dmg|pkg|deb|iso|img|bin|pdf|epub|mp4|mkv|avi|mov|wmv|flv|webm|mp3|flac|wav|ape|aac|torrent)(\\?|#|${'$'})")
                .containsMatchIn(u)) s += 60
        if (u.contains("download") || u.contains("/dl/") || u.contains("down?")) s += 25
        if (u.contains("direct") || u.contains("origin") || u.contains("raw")) s += 12
        if (t.contains("下载") || t.contains("原画") || t.contains("原文件") || t.contains("直链")) s += 20
        if (t.contains("vip") || t.contains("会员") || t.contains("开通") || t.contains("充值") || t.contains("购买")) s -= 45
        if (u.contains("vip") || u.contains("pay") || u.contains("buy") || u.contains("upgrade")) s -= 40
        if (u.contains("login") || u.contains("passport") || u.contains("signin")) s -= 30
        if (u.contains(".html") || u.contains(".htm")) s -= 18
        if (src == "js") s += 8
        if (src == "data") s += 6
        if (src == "file") s += 10
        // 网盘自身的预览 / 分享页不是下载直链
        if (u.contains("/s/") || u.contains("/share/")) s -= 12
        return s
    }

    /** 候选去重并按分数排序，返回前 n 条 */
    fun rank(candidates: List<Triple<String, String, String>>, n: Int): List<Triple<String, String, String>> =
        candidates
            .distinctBy { it.first }
            .sortedByDescending { score(it.first, it.second, it.third) }
            .take(n)
}
