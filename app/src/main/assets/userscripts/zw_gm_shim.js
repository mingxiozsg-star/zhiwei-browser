/*
 * 知微浏览器 · 用户脚本运行时（GM API 桥）
 * 宿主在注入每个用户脚本时，会把下面的占位符替换成真实值，再用该包装脚本包住用户代码：
 *   __ZW_SCRIPT_ID__     脚本 ID（字符串字面量）
 *   __ZW_SCRIPT_NAME__   脚本名（字符串字面量）
 *   __ZW_GRANTS__        @grant 列表（JSON 数组字面量，空数组表示不限制）
 *   __ZW_META__          GM_info 对象（JSON 字面量）
 * 约定：宿主对象挂在 window.__zw_host，call(action, jsonText) 返回 JSON 文本。
 */
(function () {
  var SCRIPT_ID = __ZW_SCRIPT_ID__;
  var SCRIPT_NAME = __ZW_SCRIPT_NAME__;
  var GRANTS = __ZW_GRANTS__;
  var INFO = __ZW_META__;

  if (window.__zw_scripts && window.__zw_scripts[SCRIPT_ID]) return;
  window.__zw_scripts = window.__zw_scripts || {};
  window.__zw_scripts[SCRIPT_ID] = true;
  window.__zw_menus = window.__zw_menus || {};
  var menus = window.__zw_menus[SCRIPT_ID] = window.__zw_menus[SCRIPT_ID] || {};

  var host = window.__zw_host;
  var stringify = JSON.stringify.bind(JSON);
  var parse = JSON.parse.bind(JSON);
  var defProp = Object.defineProperty;

  function callHost(action, obj) {
    if (!host || !host.call) return '';
    obj = obj || {};
    try { defProp(obj, 'toJSON', { value: undefined, enumerable: false, configurable: true, writable: true }); } catch (e) {}
    obj.scriptId = SCRIPT_ID;
    try { return host.call(action, stringify(obj)); } catch (e) { return ''; }
  }
  function val(res, def) {
    if (!res) return def;
    try {
      var p = parse(res);
      return (p && p.value !== undefined && p.value !== null) ? p.value : def;
    } catch (e) { return def; }
  }

  // ---------- 存储 ----------
  function setValue(k, v) { callHost('setValue', { name: String(k), value: v }); }
  function getValue(k, d) { return val(callHost('getValue', { name: String(k), defaultValue: d }), d); }
  function deleteValue(k) { callHost('deleteValue', { name: String(k) }); }
  function listValues() { try { return parse(callHost('listValues', {})) || []; } catch (e) { return []; } }
  function setValues(o) { if (o) for (var k in o) setValue(k, o[k]); }
  function getValues(keys) {
    var r = {};
    if (!keys) return r;
    if (Array.isArray(keys)) keys.forEach(function (k) { r[k] = getValue(k); });
    else for (var k in keys) r[k] = getValue(k, keys[k]);
    return r;
  }
  function deleteValues(keys) { if (keys && keys.length) for (var i = 0; i < keys.length; i++) deleteValue(keys[i]); }

  // 值变更监听：宿主侧重放 __zw_notify_value 时由页面回调
  var listeners = {}, lid = 0;
  function addValueChangeListener(name, cb) {
    if (typeof cb !== 'function') return 0;
    var id = ++lid;
    listeners[id] = { name: String(name), cb: cb };
    return id;
  }
  function removeValueChangeListener(id) { delete listeners[id]; }
  window.__zw_vc = window.__zw_vc || {};
  window.__zw_vc[SCRIPT_ID] = function (name, oldV, newV, remote) {
    for (var id in listeners) {
      var l = listeners[id];
      if (l.name === name) { try { l.cb(name, oldV, newV, !!remote); } catch (e) { console.error(e); } }
    }
  };

  // ---------- DOM ----------
  function addStyle(css) {
    if (!css) return null;
    var h = document.head || document.getElementsByTagName('head')[0] || document.documentElement;
    if (!h) return null;
    var st = document.createElement('style');
    st.type = 'text/css';
    st.textContent = css;
    h.appendChild(st);
    return st;
  }
  function addElement(parent, tag, attrs) {
    if (typeof parent === 'string') { attrs = tag; tag = parent; parent = undefined; }
    var el = document.createElement(tag || 'div');
    if (attrs) {
      for (var k in attrs) {
        if (k === 'textContent') el.textContent = attrs[k];
        else el.setAttribute(k, attrs[k]);
      }
    }
    (parent || document.body || document.documentElement).appendChild(el);
    return el;
  }

  // ---------- 系统 ----------
  function setClipboard(data) { callHost('setClipboard', { data: String(data == null ? '' : data) }); }
  function log() { callHost('log', { message: Array.prototype.join.call(arguments, ' ') }); }
  function notification(a, b) {
    var o = (typeof a === 'object' && a) ? a : { text: a, title: b };
    callHost('notification', { title: String(o.title || SCRIPT_NAME), text: String(o.text || '') });
  }
  function openInTab(url, opts) {
    var active = true;
    if (typeof opts === 'boolean') active = !opts;
    else if (opts && opts.active === false) active = false;
    else if (opts && typeof opts.background === 'boolean') active = !opts.background;
    callHost('openInTab', { url: String(url), active: active });
    return { close: function () {}, closed: false, onclose: null };
  }
  function download(url, name) {
    if (url && typeof url === 'object') { name = url.name; url = url.url; }
    callHost('download', { url: String(url), name: name ? String(name) : '' });
  }
  function getResourceText(n) { return val(callHost('getResourceText', { resource: String(n) }), null); }
  function getResourceURL(n) { return val(callHost('getResourceURL', { resource: String(n) }), null); }

  // ---------- 菜单 ----------
  function registerMenuCommand(name, fn) {
    if (!name || typeof fn !== 'function') return name;
    menus[name] = fn;
    callHost('menuAdd', { name: String(name) });
    return name;
  }
  function unregisterMenuCommand(name) {
    if (name) delete menus[name];
    callHost('menuRemove', { name: String(name) });
  }

  // ---------- 网络 ----------
  function xhr(details) {
    if (!details || !details.url) return { abort: function () {} };
    var id = '__zw_xhr_' + Math.random().toString(36).slice(2, 12);
    var names = ['onload', 'onerror', 'ontimeout', 'onabort', 'onprogress', 'onloadstart', 'onreadystatechange'];
    var cleaned = false, cleanTimer = null;
    function clean() {
      if (cleaned) return;
      cleaned = true;
      if (cleanTimer) { try { clearTimeout(cleanTimer); } catch (e) {} cleanTimer = null; }
      names.forEach(function (n) { try { delete window[id + '_' + n]; } catch (e) {} });
    }
    var req = {
      id: id,
      url: String(details.url),
      method: (details.method || 'GET').toUpperCase(),
      headers: details.headers || {},
      data: null,
      timeout: details.timeout || 15000,
      responseType: details.responseType || 'text',
      userAgent: navigator.userAgent
    };
    var d = details.data;
    if (typeof FormData !== 'undefined' && d instanceof FormData) d = new URLSearchParams(d).toString();
    else if (typeof URLSearchParams !== 'undefined' && d instanceof URLSearchParams) d = d.toString();
    else if (Array.isArray(d)) d = d.join(',');
    else if (d !== undefined && d !== null && typeof d === 'object') d = stringify(d);
    req.data = (d === undefined || d === null) ? null : String(d);

    names.forEach(function (n) {
      var fn = details[n];
      if (typeof fn !== 'function') return;
      var key = id + '_' + n;
      window[key] = function (r) {
        try { if (r) r.context = details.context; fn(r); } catch (e) { console.error(e); }
        finally {
          if (n !== 'onloadstart' && n !== 'onreadystatechange' && n !== 'onprogress') clean();
        }
      };
      req[n] = key;
    });
    callHost('xmlhttpRequest', req);
    return {
      abort: function () {
        if (typeof details.onabort !== 'function') clean();
        else {
          names.forEach(function (n) {
            if (n !== 'onabort') { try { delete window[id + '_' + n]; } catch (e) {} }
          });
          if (!cleaned && !cleanTimer) cleanTimer = setTimeout(clean, 1500);
        }
        callHost('abortRequest', { id: id });
      }
    };
  }
  xhr.UNSENT = 0; xhr.OPENED = 1; xhr.HEADERS_RECEIVED = 2; xhr.LOADING = 3; xhr.DONE = 4;

  function dispatchHttp(name, obj, last) {
    try {
      if (obj && obj.responseType) {
        var type = obj.responseType;
        if (type === 'json') { try { obj.response = parse(obj.responseText); } catch (e) { obj.response = null; } }
        else if (type === 'document') {
          try { obj.response = new DOMParser().parseFromString(obj.responseText, 'text/html'); } catch (e) {}
        } else if (type === 'blob' || type === 'arraybuffer' || type === 'stream') {
          if (obj.responseDataUrl) {
            var parts = obj.responseDataUrl.split(',');
            var m = String(parts[0]).match(/data:([^;]+)/);
            var mime = m ? m[1] : 'application/octet-stream';
            var decoded = atob(parts[1] || '');
            var bytes = new Uint8Array(decoded.length);
            for (var i = 0; i < decoded.length; i++) bytes[i] = decoded.charCodeAt(i);
            if (type === 'blob') obj.response = new Blob([bytes], { type: mime });
            else if (type === 'stream') obj.response = new ReadableStream({ start: function (c) { c.enqueue(bytes); c.close(); } });
            else obj.response = bytes.buffer;
            delete obj.responseDataUrl;
          }
        } else obj.response = obj.responseText;
      }
      var fn = window[name];
      if (typeof fn === 'function') {
        if (last) delete window[name];
        fn(obj);
      }
    } catch (e) { console.error('[ZWUserscriptHttpCallback]', e); }
  }
  try {
    defProp(window, '__zw_dispatch_http_cb', { value: dispatchHttp, writable: false, configurable: false, enumerable: false });
  } catch (e) {
    try { window.__zw_dispatch_http_cb = dispatchHttp; } catch (e2) {}
  }

  // ---------- grant 过滤 ----------
  function normGrant(g) {
    var s = String(g || '').trim().toLowerCase();
    return s.indexOf('gm.') === 0 ? ('gm_' + s.substring(3)) : s;
  }
  var grantSet = {};
  var hasExplicit = Array.isArray(GRANTS) && GRANTS.length > 0;
  if (hasExplicit) GRANTS.forEach(function (g) { grantSet[normGrant(g)] = true; });
  function granted() {
    if (!hasExplicit) return true;
    for (var i = 0; i < arguments.length; i++) {
      var w = normGrant(arguments[i]);
      if (w !== 'none' && grantSet[w]) return true;
    }
    return false;
  }
  function promisify(f) {
    return function () {
      var a = arguments;
      return new Promise(function (res) { res(f.apply(null, a)); });
    };
  }

  // ---------- 挂到 window ----------
  window.GM_info = INFO;
  if (granted('GM_setValue', 'GM_setValues')) window.GM_setValue = setValue;
  if (granted('GM_getValue', 'GM_getValues')) window.GM_getValue = getValue;
  if (granted('GM_deleteValue', 'GM_deleteValues')) window.GM_deleteValue = deleteValue;
  if (granted('GM_listValues')) window.GM_listValues = listValues;
  if (granted('GM_setValues')) window.GM_setValues = setValues;
  if (granted('GM_getValues')) window.GM_getValues = getValues;
  if (granted('GM_deleteValues')) window.GM_deleteValues = deleteValues;
  if (granted('GM_addValueChangeListener')) window.GM_addValueChangeListener = addValueChangeListener;
  if (granted('GM_removeValueChangeListener')) window.GM_removeValueChangeListener = removeValueChangeListener;
  if (granted('GM_addStyle')) window.GM_addStyle = addStyle;
  if (granted('GM_addElement')) window.GM_addElement = addElement;
  if (granted('GM_setClipboard')) window.GM_setClipboard = setClipboard;
  if (granted('GM_log')) window.GM_log = log;
  if (granted('GM_notification')) window.GM_notification = notification;
  if (granted('GM_openInTab')) window.GM_openInTab = openInTab;
  if (granted('GM_download')) window.GM_download = download;
  if (granted('GM_getResourceText')) window.GM_getResourceText = getResourceText;
  if (granted('GM_getResourceURL')) window.GM_getResourceURL = getResourceURL;
  if (granted('GM_registerMenuCommand')) window.GM_registerMenuCommand = registerMenuCommand;
  if (granted('GM_unregisterMenuCommand')) window.GM_unregisterMenuCommand = unregisterMenuCommand;
  if (granted('GM_xmlhttpRequest')) window.GM_xmlhttpRequest = xhr;
  if (granted('unsafeWindow')) window.unsafeWindow = window;

  var GM = { info: INFO };
  if (granted('GM_setValue', 'GM_setValues')) GM.setValue = promisify(setValue);
  if (granted('GM_getValue', 'GM_getValues')) GM.getValue = promisify(getValue);
  if (granted('GM_deleteValue', 'GM_deleteValues')) GM.deleteValue = promisify(deleteValue);
  if (granted('GM_listValues')) GM.listValues = promisify(listValues);
  if (granted('GM_setValues')) GM.setValues = promisify(setValues);
  if (granted('GM_getValues')) GM.getValues = promisify(getValues);
  if (granted('GM_deleteValues')) GM.deleteValues = promisify(deleteValues);
  if (granted('GM_addValueChangeListener')) GM.addValueChangeListener = promisify(addValueChangeListener);
  if (granted('GM_removeValueChangeListener')) GM.removeValueChangeListener = promisify(removeValueChangeListener);
  if (granted('GM_addStyle')) GM.addStyle = promisify(addStyle);
  if (granted('GM_addElement')) GM.addElement = promisify(addElement);
  if (granted('GM_setClipboard')) GM.setClipboard = promisify(setClipboard);
  if (granted('GM_notification')) GM.notification = promisify(notification);
  if (granted('GM_openInTab')) GM.openInTab = promisify(openInTab);
  if (granted('GM_download')) GM.download = promisify(download);
  if (granted('GM_getResourceText')) GM.getResourceText = promisify(getResourceText);
  if (granted('GM_getResourceURL')) {
    GM.getResourceUrl = promisify(getResourceURL);
    GM.getResourceURL = promisify(getResourceURL);
  }
  if (granted('GM_registerMenuCommand')) GM.registerMenuCommand = promisify(registerMenuCommand);
  if (granted('GM_unregisterMenuCommand')) GM.unregisterMenuCommand = promisify(unregisterMenuCommand);
  if (granted('GM_xmlhttpRequest')) {
    GM.xmlHttpRequest = function (d) {
      var h;
      var p = new Promise(function (resolve, reject) {
        var c = Object.assign({}, d);
        c.onload = function (r) { resolve(r); if (d.onload) d.onload(r); };
        c.onerror = function (e) { reject(e); if (d.onerror) d.onerror(e); };
        c.ontimeout = function (e) { reject(e); if (d.ontimeout) d.ontimeout(e); };
        c.onabort = function (e) { reject(e); if (d.onabort) d.onabort(e); };
        h = xhr(c);
      });
      p.abort = function () { if (h) h.abort(); };
      return p;
    };
  }
  window.GM = GM;

  // ---------- 脚本正文由宿主拼接在下方 ----------
})();