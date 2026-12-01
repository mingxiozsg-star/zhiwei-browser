/*
 * 知微插件 · 阅读模式
 * 由宿主在页面加载后注入，上下文里有 zw（插件 API）。
 * 思路：找出正文块（段落密度最高的容器），隐藏兄弟节点，套一套排版。
 */
(function () {
  var zw = window.__zw_plugin;
  if (!zw) return;
  if (window.__zw_reader_on) { zw.toast('阅读模式已开启'); return; }
  var maxW = zw.setting('max_width', 760);
  var font = zw.setting('font_size', 19);

  function score(el) {
    if (!el || el.nodeType !== 1) return 0;
    var tag = el.tagName;
    if (tag === 'BODY' || tag === 'HTML') return 0;
    var ps = el.getElementsByTagName('p');
    if (!ps.length) return 0;
    var chars = 0;
    for (var i = 0; i < ps.length; i++) {
      var t = (ps[i].textContent || '').trim();
      if (t.length > 24) chars += t.length;
    }
    if (chars < 220) return 0;
    // 链接文字占比高的是导航/列表，不是正文
    var linkLen = 0;
    var as = el.getElementsByTagName('a');
    for (var j = 0; j < as.length; j++) linkLen += (as[j].textContent || '').length;
    var penalty = chars ? (linkLen / chars) : 1;
    if (penalty > 0.5) return 0;
    return chars * (1 - penalty);
  }

  var best = null, bestScore = 0;
  var cands = document.querySelectorAll('article, main, [role=main], div, section');
  for (var i = 0; i < cands.length; i++) {
    var s = score(cands[i]);
    if (s > bestScore) { bestScore = s; best = cands[i]; }
  }
  if (!best) { zw.toast('这页没找到正文'); return; }

  window.__zw_reader_on = true;
  var root = best;
  document.documentElement.setAttribute('data-zw-reader', '1');
  zw.style(
    'html[data-zw-reader] body{background:#fbfbfd;color:#1a1a1c;}' +
    'html[data-zw-reader] body > *{display:none !important;}' +
    'html[data-zw-reader] [data-zw-reader-host]{display:block !important;}'
  );
  // 把正文节点搬到 body 顶层，其余全部隐藏
  root.setAttribute('data-zw-reader-host', '1');
  // 清掉沿路的 display 限制
  var p = root;
  while (p && p !== document.body) {
    p.style.setProperty('display', 'block', 'important');
    p.style.setProperty('overflow', 'visible', 'important');
    p.style.setProperty('height', 'auto', 'important');
    p.style.setProperty('max-height', 'none', 'important');
    p.style.setProperty('position', 'static', 'important');
    p = p.parentElement;
  }
  root.style.setProperty('max-width', maxW + 'px', 'important');
  root.style.setProperty('margin', '0 auto', 'important');
  root.style.setProperty('padding', '24px 18px 80px', 'important');
  root.style.setProperty('font-size', font + 'px', 'important');
  root.style.setProperty('line-height', '1.85', 'important');
  root.style.setProperty('box-sizing', 'border-box', 'important');
  root.style.setProperty('width', '100%', 'important');

  zw.menu('退出阅读模式', function () {
    document.documentElement.removeAttribute('data-zw-reader');
    root.removeAttribute('data-zw-reader-host');
    root.removeAttribute('style');
    var all = document.querySelectorAll('*');
    for (var i = 0; i < all.length; i++) {
      if (all[i].getAttribute && all[i].getAttribute('style') !== null) {
        // 只清理我们改过的
        if (all[i].style.position === 'static' && all[i].style.display === 'block') {
          all[i].removeAttribute('style');
        }
      }
    }
    window.__zw_reader_on = false;
    zw.toast('已退出阅读模式');
  });
  zw.toast('已进入阅读模式');
})();