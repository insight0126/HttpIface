<!-- Parent: ../AGENTS.md -->
<!-- Generated: 2026-08-18 | Updated: 2026-08-18 -->

# assembly

## Purpose

Linux 发行包（`tar.gz`）描述与随包文件：`bin` / `conf` / `data` / `jar` / `logs`。

## Key Files

| File | Description |
|------|-------------|
| `package.xml` | maven-assembly-plugin 描述 |
| `bin/http-iface.sh` | start/stop/restart/status |
| `bin/start.sh` / `bin/stop.sh` | 启停快捷脚本 |
| `conf/application.properties` | 运行时覆盖配置 |
| `conf/logback.xml` | 日志级别、滚动与输出文件（热加载，无需重启） |
| `conf/http-iface-env.sh` | JVM 参数 |

## For AI Agents

- 打包命令：`mvn -DskipTests package`，产物在 `target/http-iface-<version>.tar.gz`。
- `mvn package` 会把 Vue `frontend/dist` 打进 Spring Boot JAR 的 `static/`。
- 不要把 `data/`、`logs/` 里的运行时文件提交进 Git。
