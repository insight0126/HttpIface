# HttpIface

轻量级 HTTP/HTTPS 接口测试工具（类 Postman），基于 **Spring Boot + Vue 3**。

当前版本完成 **阶段 1 MVP**：在浏览器中构建请求、发送、查看响应，管理集合与历史记录。

---

## 功能概览

| 能力 | 说明 |
|------|------|
| 发送请求 | GET / POST / PUT / DELETE / PATCH / HEAD / OPTIONS |
| Headers / Params | 表格编辑，可启用/禁用；Params 与 URL 双向同步 |
| Body | none、raw（JSON/Text 等）、x-www-form-urlencoded、form-data（含文件，≤10MB） |
| 响应 | 状态码、耗时、大小、响应头、JSON 美化、原始文本 |
| 集合 | 创建/删除集合，保存/打开/更新请求 |
| 历史 | 自动记录最近 100 条，可恢复、可清空 |
| 存储 | 本地 H2 文件库（`~/.http-iface/data`） |

**暂未包含（后续阶段）**：环境变量 `{{var}}`、表单断言、批量运行、Postman Collection 导入导出、Cookie Jar、OAuth 等。

---

## 环境要求

| 组件 | 版本 |
|------|------|
| JDK | **21** |
| Maven | 3.9+（或使用仓库自带 `mvnw`） |
| Node.js | **≥ 18**（建议 22） |
| 浏览器 | Chrome / Edge / Firefox |

本仓库在 Cursor/VS Code 下已通过 `.vscode/settings.json` 为本项目注入 `JAVA_HOME`（仅工作区生效）。若在系统终端运行，请自行设置 JDK 21，例如：

```powershell
$env:JAVA_HOME='D:\tool\jdk-21.0.3'
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
java -version
```

---

## 快速开始

需要 **两个终端**：一个跑后端，一个跑前端。

### 1. 启动后端（端口 8080，仅本机）

在项目根目录：

```powershell
# 确认 Java 21
java -version

mvn spring-boot:run
```

看到 Spring Boot 启动完成即表示后端就绪。

健康检查：

```text
http://127.0.0.1:8080/api/health
```

应返回类似：`{"status":"UP","product":"HttpIface"}`。

### 2. 启动前端（开发服务器，端口 5173）

```powershell
cd frontend
npm install
npm run dev
```

浏览器打开 Vite 地址后，界面为三栏：

1. **最左**：Collections / History 等导航（Environments、Flows 为占位）。
2. **中间**：集合列表（`+` 新建集合，展开查看请求）或历史。
3. **右侧**：请求编辑 + Send + Response。

### 3. 发第一条请求

1. 打开页面后，左侧可 **新建集合**。
2. 顶部填写方法与 URL（默认示例：`https://httpbin.org/get`）。
3. 在 Params / Headers / Body 标签中按需编辑。
4. 点击 **发送**，下方查看状态码、耗时、响应体。
5. 需要长期保存时，先选中集合，再点 **保存**。

左侧「历史」可恢复最近发送过的请求。

---

## 界面说明

```
+------------------------------------------------------------------+
| HttpIface | New | 消息提示                                        |
+------+------------------+----------------------------------------+
| Nav  | Collections      | [GET A] [POST B] [+]                   |
| Rail | 搜索 / +         | Untitled Request              [Save]   |
| Coll | 集合树           | [GET ▼] [ URL .............. ] [Send]  |
| Env* |  └ 请求项        | Params | Headers | Body | Auth* | ...  |
| Hist |                  |========================================|
| Flow*|                  | Response：状态 / 耗时 / 大小 + Body     |
+------+------------------+----------------------------------------+
* = 占位
```

| 操作 | 说明 |
|------|------|
| New / 右侧 + | 新增空白请求标签（不覆盖已打开的请求） |
| 请求标签 | 右侧上方切换；× 关闭；未保存显示橙点 |
| Save | 保存到当前选中的集合（需先建/选中集合） |
| Send | 经后端发出真实 HTTP 请求，并写入历史 |
| 删除集合 / 请求 | 中间列表行内「删」，内联确认（不用系统弹窗） |
| History | 左轨切换后中间显示历史，点击可在右侧打开标签 |

---

## 数据存放位置

| 内容 | 路径 |
|------|------|
| H2 数据库 | Windows：`%USERPROFILE%\.http-iface\data\` |
| 历史条数上限 | 默认 100（`application.properties` 中 `http-iface.history-limit`） |

后端默认 **只监听本机**（`server.address=127.0.0.1`），避免被当成开放代理。若需局域网访问，需自行修改配置并评估安全风险。

---

## 常用 API（后端）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/health` | 健康检查 |
| POST | `/api/http/send` | 发送请求（`?saveHistory=true/false`） |
| GET/POST/PUT/DELETE | `/api/collections...` | 集合与请求 CRUD |
| GET/DELETE | `/api/history` | 历史列表 / 清空 |
| GET | `/api/history/{id}` | 历史详情（可恢复） |

请求体示例（发送）：

```json
{
  "name": "demo",
  "method": "GET",
  "url": "https://httpbin.org/get",
  "headers": [{"key": "Accept", "value": "application/json", "enabled": true, "type": "text"}],
  "query": [],
  "body": {
    "type": "NONE",
    "raw": "",
    "rawLanguage": "json",
    "urlencoded": [],
    "formData": []
  }
}
```

---

## 运行测试

```powershell
mvn test
```

自动化用例说明见 [`doc/测试用例-MVP.md`](doc/测试用例-MVP.md)。

---

## 项目结构

```text
post-man/
├── src/main/java/com/http/iface/   # Spring Boot 后端
├── src/test/java/                  # JUnit 测试
├── frontend/                       # Vue 3 + Vite 前端
├── doc/                            # 需求、计划、验收、测试用例
├── Agent.md / AGENTS.md            # 给 AI / 开发者的约定
└── pom.xml
```

更多产品说明：

- [`doc/需求分析.md`](doc/需求分析.md)
- [`doc/开发计划与进度.md`](doc/开发计划与进度.md)
- [`doc/待确认事项.md`](doc/待确认事项.md)

---

## 常见问题

**后端启动失败：Java 版本不对**  
确认 `java -version` 为 21。本仓库 Cursor 终端会注入 `JAVA_HOME`，系统终端需手动设置。

**前端提示无法连接后端**  
先确认 `mvn spring-boot:run` 已成功，再访问 `http://127.0.0.1:8080/api/health`。

**后端报 Unable to determine Dialect / entityManagerFactory 失败**  
常见原因是 H2 文件库已被另一个进程占用（例如 IDE 里已启动了一份后端，又跑了 `mvn spring-boot:run`）。先停掉多余的 Java 进程再启动。配置里已指定 H2 方言，若仍失败请看日志里是否有文件锁或路径权限错误。

**`npm run dev` 报 Node 版本过低**  
需要 Node ≥ 18，执行 `node -v` 检查。

**请求失败 / 仅支持 http(s)**  
工具只允许 `http://` 与 `https://`；`file://` 等协议会被拒绝。

**文件上传失败**  
form-data 单个文件不超过 10MB。

**新建集合没反应？**  
部分内嵌浏览器会拦截 `window.prompt`。当前版本已改为页面内输入框：点「+ 新建集合」→ 填写名称 →「确定」。若前端已在跑，保存代码后刷新页面即可。

---

## 许可证与命名

- 产品名：**HttpIface**（仓库目录仍为 `post-man`，Maven `artifactId` 暂为 `post-man`）。
- 与 Postman 商标无关；导入/导出官方 Collection 为后续阶段目标。
