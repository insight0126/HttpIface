# Agent 指引

本仓库的 Agent 工作说明以根目录 [`AGENTS.md`](./AGENTS.md) 为准。

分层文档：

- [`src/AGENTS.md`](./src/AGENTS.md) — 后端源码约定
- [`frontend/AGENTS.md`](./frontend/AGENTS.md) — Vue 前端约定
- [`doc/AGENTS.md`](./doc/AGENTS.md) — 文档维护约定

产品名：**HttpIface**；包名：`com.http.iface`。

## 本仓库开发环境（仅对本项目生效）

| 项 | 值 |
|----|-----|
| `JAVA_HOME` | `D:\tool\jdk-21.0.3` |
| Java | 21（与 `pom.xml` 的 `java.version` 一致） |
| Node | ≥ 18（当前建议 22） |

**如何只影响本仓库、不影响其他项目：**

- 已写入 [`.vscode/settings.json`](./.vscode/settings.json)：
  - `terminal.integrated.env.windows`：在本仓库打开的集成终端中注入 `JAVA_HOME`
  - `java.jdt.ls.java.home` / `java.configuration.runtimes`：仅本工作区的 Java 语言服务使用 JDK 21
  - `maven.terminal.customEnv`：本仓库 Maven 终端使用同一 `JAVA_HOME`
- **不会**修改系统全局环境变量，也不会改其他仓库的配置。
- 在系统终端（非 Cursor 本仓库窗口）跑构建时，仍需自行设置，例如：

```powershell
$env:JAVA_HOME='D:\tool\jdk-21.0.3'
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
mvn test
```

重新打开本仓库的终端后，`java -version` 应显示 21.0.3。
