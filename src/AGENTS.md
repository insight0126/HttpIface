<!-- Parent: ../AGENTS.md -->
<!-- Generated: 2026-08-18 | Updated: 2026-08-18 -->

# src

## Purpose

Spring Boot 后端源码与测试。包根：`com.http.iface`。

## Key Files

（本目录无直接源文件）

## Subdirectories

| Directory | Purpose |
|-----------|---------|
| `main/java/com/http/iface/config/` | 日志热加载等运行配置 |
| `main/java/com/http/iface/security/` | Spring Security、会话、登录配置 |
| `main/java/com/http/iface/user/` | 用户表、引导管理员、账号业务 |
| `main/java/com/http/iface/domain/` | 请求/响应等领域模型 |
| `main/java/com/http/iface/http/` | `HttpClientService` + Apache 实现 |
| `main/java/com/http/iface/storage/` | JPA 实体与仓库 |
| `main/java/com/http/iface/importexport/` | Postman / IDEA .http 导入导出 |
| `main/java/com/http/iface/service/` | 集合、发送、历史业务 |
| `main/java/com/http/iface/web/` | REST 控制器与 DTO |
| `main/java/com/http/iface/util/` | QueryUrlSync、JsonFormatter |
| `main/resources/` | `application.properties`（H2、端口） |
| `test/java/com/http/iface/` | 单元/冒烟测试 |

## For AI Agents

### Working In This Directory

- 新业务按包分层：`domain` / `http` / `storage` / `web` 等，勿堆在启动类。
- HTTP 发送走 `HttpClient` 抽象，默认实现用 Apache HttpClient 5。
- 实体与仓库用 Spring Data JPA + H2。
- 不要恢复 `com.http.tegerface` 包名。

### Testing Requirements

- 测试放在 `src/test/java`，与主代码包名对齐。
- 纯领域逻辑用普通单元测试，避免全部 `@SpringBootTest`。

### Common Patterns

- API 路径以 `/api` 开头；除白名单外需登录（`http-iface.auth.enabled`）。
- 密码只存 BCrypt；勿在日志/响应中回写明文或哈希。
- 启动类只负责启动。

## Dependencies

### Internal

- 根目录 `AGENTS.md`、`doc/`（尤其 `doc/登录设计.md`）。

### External

- Spring Web、Spring Security、Spring Data JPA、H2、HttpClient 5、JUnit 5。

<!-- MANUAL: -->
