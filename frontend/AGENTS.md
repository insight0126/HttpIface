<!-- Parent: ../AGENTS.md -->
<!-- Generated: 2026-08-18 | Updated: 2026-08-18 -->

# frontend

## Purpose

HttpIface 的 Vue 3 前端（Vite）。开发时通过 Vite 代理访问后端 `/api`。

## Key Files

| File | Description |
|------|-------------|
| `package.json` | 依赖与脚本 |
| `vite.config.js` | 开发端口 5173，代理 `/api` → `8080` |
| `index.html` | 入口 HTML |
| `src/main.js` | Vue 挂载 |
| `src/App.vue` | 根：登录门禁 + 三栏壳 |
| `src/api.js` | 后端 API（`credentials: 'include'`） |
| `src/views/LoginView.vue` | 登录页 |
| `src/views/ChangePasswordBar.vue` | 强制/主动改密 |
| `src/views/UserAdmin.vue` | ADMIN 用户管理 |
| `src/components/NavRail.vue` | 最左导航（含 ADMIN Users） |
| `src/components/CollectionList.vue` | 中间集合树 |
| `src/components/HistoryList.vue` | 中间历史列表 |
| `src/components/RequestWorkspace.vue` | 右侧请求与响应 |
| `src/components/RequestTabs.vue` | 右侧请求多标签 |
| `src/components/PlaceholderPanel.vue` | 占位模块 |
| `src/components/KeyValueEditor.vue` | Header/Query/Form 表格 |

## Subdirectories

| Directory | Purpose |
|-----------|---------|
| `src/` | 组件与页面（后续按 feature 拆分） |

## For AI Agents

### Working In This Directory

- 使用 Vue 3 Composition API + `<script setup>`。
- 调用后端一律走 `/api/**`，`fetch` 带 `credentials: 'include'`；不要写死跨域端口（开发依赖 Vite proxy）。
- 未登录只渲染登录页；401 回到登录；MVP 布局见 `doc/页面设计.md`。
- 不要使用 `window.prompt` / `confirm` / `alert`；交互用页面内表单或确认条。
- 不要引入用户未要求的 UI 框架；后续如需组件库再确认。
- **Node ≥ 18**（Vite 6 要求）。若 `npm -v` 对应 Node 10，请把 Node 18/22 放在 PATH 前面后再 `npm install` / `npm run dev`。

### Testing Requirements

- MVP 前以手工验证为主：`npm run dev` + 后端启动后点健康检查。

### Common Patterns

- `npm run dev` 开发；`mvn package` 会执行 `npm run build` 并把 `dist/` 拷进 JAR 的 `static/`。

## Dependencies

### Internal

- 后端 `HealthController` 等 `/api` 接口。

### External

- Vue 3、Vite、`@vitejs/plugin-vue`

<!-- MANUAL: -->
