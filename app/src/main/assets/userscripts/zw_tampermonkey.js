/*
 * 知微浏览器 · Tampermonkey 探测伪装
 * 部分站点会通过 window.external.Tampermonkey 判断是否装了脚本管理器，这里给出最小可用外壳。
 */
(function () {
  if (window.__zw_tm_facade) return;
  window.__zw_tm_facade = true;
  var host = window.__zw_host;
  function installed(name, ns) {
    if (!host || !host.call) return false;
    try {
      var r = JSON.parse(host.call('isInstalled', JSON.stringify({ name: String(name || ''), namespace: String(ns || '') })));
      return !!(r && r.value);
    } catch (e) { return false; }
  }
  try {
    window.external = window.external || {};
    window.external.Tampermonkey = {
      getVersion: function (cb) { if (typeof cb === 'function') cb({ version: '4.19.0', id: 'zhiwei' }); },
      isInstalled: function (name, ns, cb) {
        var v = installed(name, ns);
        if (typeof cb === 'function') cb(v);
        return v;
      }
    };
  } catch (e) {}
})();
