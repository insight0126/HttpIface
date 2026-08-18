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
| `src/App.vue` | 三栏壳：TopBar + NavRail + ListPanel + RequestPanel |
| `src/api.js` | 后端 API 封装 |
| `src/components/NavRail.vue` | 最左 Collections / Environments / History / Flows |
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
- 调用后端一律走 `/api/**`，不要写死跨域端口（开发依赖 Vite proxy）。
- MVP 布局：最左 NavRail、中间集合/历史列表、右侧请求多标签 + 请求与响应（见 `doc/页面设计.md`）。
- 不要使用 `window.prompt` / `confirm` / `alert`；交互用页面内表单或确认条。
- 不要引入用户未要求的 UI 框架；后续如需组件库再确认。
- **Node ≥ 18**（Vite 6 要求）。若 `npm -v` 对应 Node 10，请把 Node 18/22 放在 PATH 前面后再 `npm install` / `npm run dev`。

### Testing Requirements

- MVP 前以手工验证为主：`npm run dev` + 后端启动后点健康检查。

### Common Patterns

- `npm run dev` 开发；`npm run build` 产出 `dist/`（后续可拷贝进 Spring 静态资源）。

## Dependencies

### Internal

- 后端 `HealthController` 等 `/api` 接口。

### External

- Vue 3、Vite、`@vitejs/plugin-vue`

<!-- MANUAL: -->
