<!-- Generated: 2026-08-18 | Updated: 2026-08-18 -->

# post-man（产品名：HttpIface）

## Purpose

基于 Java 的轻量级 HTTP/HTTPS 接口测试工具（产品名 **HttpIface**）。架构为 **Spring Boot + Vue**：后端 REST API，前端浏览器 UI。核心能力对齐 Postman：请求构建与发送、集合管理、环境变量、表单断言、批量运行、报告、Collection 导入导出。

## Key Files

| File | Description |
|------|-------------|
| `README.md` | 使用说明与快速开始 |
| `pom.xml` | Maven，Java 21，Spring Boot 4.1.0；Web / Security / JPA / H2 / HttpClient 5 |
| `src/main/java/com/http/iface/HttpIfaceApplication.java` | Spring Boot 启动类 |
| `src/main/resources/application.properties` | 应用名、端口、H2 文件库路径 |
| `frontend/` | Vue 3 + Vite 前端 |
| `assembly/` | Linux `tar.gz` 发行包（bin/conf/data/jar/logs） |
| `doc/需求分析.md` | 功能/非功能需求 |
| `doc/开发计划与进度.md` | 分阶段计划 + 实施进度 |
| `doc/验收标准.md` | 验收清单 |
| `doc/页面设计.md` | 三栏 UI 设计（对齐用户截图） |
| `doc/登录设计.md` | 服务端登录与访问控制设计 |
| `doc/待确认事项.md` | 待补充需求（含已确认记录） |

## Subdirectories

| Directory | Purpose |
|-----------|---------|
| `doc/` | 产品与工程文档（见 `doc/AGENTS.md`） |
| `src/` | 后端源码与测试（见 `src/AGENTS.md`） |
| `frontend/` | Vue 前端（见 `frontend/AGENTS.md`） |
| `assembly/` | Linux 发行包（见 `assembly/AGENTS.md`） |

## For AI Agents

### Working In This Directory

1. **先读文档再改代码**：`doc/需求分析.md`、`doc/开发计划与进度.md`、`doc/待确认事项.md`。
2. **架构已锁定**：Spring Boot + Vue；不要再引入 JavaFX，不要改成纯桌面端。
3. **进度必须落盘**：完成任务后更新 `doc/开发计划与进度.md`。
4. **最小改动**：不要顺手重构、不要添加用户未要求的依赖或 Markdown。
5. **包名** 固定为 `com.http.iface`（原 `tegerface` 已废弃）。
6. **Postman 兼容**：导入/导出以 Collection v2.1 为目标；**环境 JSON 导入、Cookie Jar 当前不做**。
7. **安全默认值**：SSL 证书校验默认开启；敏感字段存储需加密方案（未确认前不要明文落盘 Token/密码）。
8. **变量解析**：`{{name}}` 优先级为 局部 > 环境 > 集合 > 全局；必须有最大解析深度。
9. **断言**：阶段 2 仅表单断言，不上脚本引擎。
10. **HTTP 客户端**：Apache HttpClient 5，经接口抽象。
11. **存储**：H2 文件库，默认 `~/.http-iface/data`。
12. **JDK**：本仓库固定使用 `JAVA_HOME=D:\tool\jdk-21.0.3`（见 `Agent.md` 与 `.vscode/settings.json`，仅工作区生效）。

### Testing Requirements

- 核心逻辑（HTTP 发送、变量解析、断言、导入导出）必须有 JUnit 5 单测。
- 基线：`mvn test` 通过上下文冒烟测试。
- 前端：`frontend` 下用 Vite；关键交互后续补测，MVP 前以手工验证为主。

### Common Patterns

- 领域模型与 HTTP 客户端分离；HTTP 客户端通过接口抽象。
- 业务数据落 H2；批量运行异步，禁止阻塞请求线程。
- REST API 前缀建议 `/api/**`；开发期 Vite 代理到 `8080`。

## Dependencies

### Internal

- 文档为产品真相来源；业务模块尚未按 `itt-*` 拆分。

### External

- Java 21、Spring Boot 4.1.0（web、data-jpa、security）
- H2、Apache HttpClient 5、JUnit 5
- Vue 3 + Vite（`frontend/`）

计划中但未引入：Jayway JsonPath、Groovy 等。引入前对照阶段计划并更新本文件与 `pom.xml`。

<!-- MANUAL: -->
- artifactId 暂为 `post-man`，与仓库目录一致；对外产品名为 HttpIface。
