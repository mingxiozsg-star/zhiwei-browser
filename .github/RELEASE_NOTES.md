本版把知微浏览器从「能上网」推到「能装扩展」：用户脚本、插件、MCP 三套扩展能力一起上线。
This release turns Zhiwei Browser from a browser into an extensible one: userscripts, plugins and MCP land together.

## 用户脚本 · Userscripts

- 兼容 Tampermonkey 的 `.user.js`：`==UserScript==` 元数据、`@match` / `@include` / `@exclude`、`@run-at` 三档时机、`@require` 依赖、`@resource` 资源
- Tampermonkey-compatible `.user.js`: `==UserScript==` metadata, `@match` / `@include` / `@exclude`, all three `@run-at` timings, `@require` dependencies and `@resource` assets
- GM API 齐备：存储（单条 / 批量 / 变更监听）、样式与元素、剪贴板、通知、打开标签、下载、资源读取、菜单命令、`GM_xmlhttpRequest`（含进度与 abort），同步版与 `GM.*` Promise 版都有
- Full GM API: storage (single / batch / change listeners), style and elements, clipboard, notifications, open-in-tab, download, resource reading, menu commands, `GM_xmlhttpRequest` with progress and abort — both the classic sync and `GM.*` promise forms
- 装脚本两条路：设置页从文件导入，或直接点网页里的 `*.user.js` 链接；同名同命名空间视为升级，GM 存储不动
- Two ways to install: import a file in Settings, or tap a `*.user.js` link on the web; same name + namespace counts as an upgrade and keeps the GM storage
- 脚本注册的菜单命令会出现在浏览器菜单的「扩展命令」区，点一下直接执行
- Menu commands registered by scripts show up under "Extension commands" in the browser menu and run on tap

## 插件系统 · Plugins

- 带 `manifest.json` 的目录包，可声明匹配站点、权限与设置项，运行在独立的 `window.__zw_plugin` API 上
- A directory bundle with `manifest.json` declaring match patterns, permissions and settings, running against a dedicated `window.__zw_plugin` API
- 设置项支持 Boolean / Int / String 三类，插件里用 `zw.setting(key, default)` 读取
- Settings support Boolean / Int / String, read inside plugins with `zw.setting(key, default)`
- 内置阅读插件：自动抽取正文并重新排版，可调正文宽度与字号；退出时按原样式还原，不留痕迹
- Built-in reader plugin: extracts the article body and reformats it with adjustable width and font size; leaving it restores the original styles cleanly

## MCP 客户端 · MCP client

- 以 MCP 客户端身份连接外部 Streamable HTTP 服务端，`initialize` / `tools/list` / `tools/call` 全流程打通
- Connects to external Streamable HTTP servers as an MCP client, with `initialize` / `tools/list` / `tools/call` working end to end
- 支持自定义请求头、`Mcp-Session-Id` 与 SSE 响应，测试连接按钮可当场验证
- Supports custom headers, `Mcp-Session-Id` and SSE responses, with a test-connection button for instant verification
- 服务端工具会被转成 AI 可调用的函数，AI 面板里直接说需求即可
- Server tools become AI-callable functions, so you can just describe what you need in the AI panel

## 其他 · Other

- 三个总开关：用户脚本、插件、AI 调用 MCP 工具各自独立可控
- Three master switches: userscripts, plugins and AI access to MCP tools are each independently controllable
- 设置页新增「扩展」分组，用户脚本 / 插件 / MCP 三个管理页面
- A new "Extensions" group in Settings with three management pages
- 安装包约 1.6 MB，覆盖安装不丢数据
- About 1.6 MB, installs over the old version without losing data
