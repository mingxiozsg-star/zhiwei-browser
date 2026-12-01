/*
 * 知微浏览器 · 用户脚本注入调度器（document-start 阶段执行）
 * 依据页面生命周期向宿主索要对应 runAt 的脚本，避免一次性全塞导致文档树未就绪。
 */
(function () {
  if (window.__zw_bootstrapped) return;
  window.__zw_bootstrapped = true;
  var fired = {};
  function req(phase) {
    if (fired[phase]) return;
    fired[phase] = 1;
    try {
      if (window.__zw_host && window.__zw_host.call) {
        window.__zw_host.call('inject', JSON.stringify({ runAt: phase }));
      }
    } catch (e) {}
  }
  function headReady() {
    if (document.head) { req('document-start'); return true; }
    return false;
  }
  try {
    if (!headReady()) {
      var mo = new MutationObserver(function () { if (headReady()) mo.disconnect(); });
      mo.observe(document.documentElement || document, { childList: true, subtree: true });
    }
  } catch (e) {}
  try {
    if (document.readyState === 'loading') {
      document.addEventListener('DOMContentLoaded', function () { req('document-end'); });
    } else { req('document-end'); }
  } catch (e) {}
  try {
    if (document.readyState === 'complete') { req('document-idle'); }
    else { window.addEventListener('load', function () { req('document-idle'); }); }
  } catch (e) {}
})();
