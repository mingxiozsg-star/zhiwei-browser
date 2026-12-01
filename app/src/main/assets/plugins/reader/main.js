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
    else if (s > 0 && s === bestScore && best && best !== cands[i] && best.contains(cands[i])) {
      // 分数相同但更内层：选更精确的容器，避免把外层包裹（可能含侧栏/评论）当成正文
      best = cands[i];
    }
  }
  if (!best) { zw.toast('这页没找到正文'); return; }
  window.__zw_reader_on = true;
  var root = best;

  // 记录原始位置，退出时原样放回（用注释节点占位，移动后仍能找回原位）
  var marker = document.createComment('zw-reader-anchor');
  if (root.parentNode) root.parentNode.insertBefore(marker, root);
  var touched = [];
  function setImp(el, prop, val) {
    if (!el || !el.style) return;
    if (touched.indexOf(el) < 0) {
      // 首次改动前存一份原始内联样式，退出时原样还原，不能整条 style 抹掉
      touched.push(el);
      el.__zw_origStyle = el.getAttribute('style');
    }
    el.style.setProperty(prop, val, 'important');
  }

  document.documentElement.setAttribute('data-zw-reader', '1');
  zw.style(
    'html[data-zw-reader] body{background:#fbfbfd;color:#1a1a1c;margin:0' + ' !important;}' +
    'html[data-zw-reader] body > *{display:none !important;}' +
    'html[data-zw-reader] [data-zw-reader-host]{display:block !important;}'
  );
  root.setAttribute('data-zw-reader-host', '1');
  // 真正把正文搬到 body 顶层：否则祖先被 display:none 连坐，页面会一片空白
  try { document.body.appendChild(root); } catch (e) {}

  // 顺带清掉自身沿路遗留的布局限制（现在它已经是 body 的直接子节点，不再需要动祖先）
  setImp(root, 'display', 'block');
  setImp(root, 'overflow', 'visible');
  setImp(root, 'height', 'auto');
  setImp(root, 'max-height', 'none');
  setImp(root, 'position', 'static');
  setImp(root, 'max-width', maxW + 'px');
  setImp(root, 'margin', '0 auto');
  setImp(root, 'padding', '24px 18px 80px');
  setImp(root, 'font-size', font + 'px');
  setImp(root, 'line-height', '1.85');
  setImp(root, 'box-sizing', 'border-box');
  setImp(root, 'width', '100%');

  zw.menu('退出阅读模式', function () {
    document.documentElement.removeAttribute('data-zw-reader');
    root.removeAttribute('data-zw-reader-host');
    // 放回原位
    try {
      if (marker.parentNode) marker.parentNode.replaceChild(root, marker);
      else document.body.appendChild(root);
    } catch (e) {}
    // 只还原自己改过的节点：有原始样式就写回，没有才移除 style 属性
    touched.forEach(function (el) {
      try {
        var orig = el.__zw_origStyle;
        if (orig === null) el.removeAttribute('style');
        else if (orig !== undefined) el.setAttribute('style', orig);
        el.__zw_origStyle = null;
      } catch (e) {}
    });
    touched = [];
    window.__zw_reader_on = false;
    zw.toast('已退出阅读模式');
  });
  zw.toast('已进入阅读模式');
})();