# MVP 自动化测试用例（后端 API）

| 项 | 内容 |
|----|------|
| 日期 | 2026-08-18 |
| 执行方式 | `mvn test`（JDK 21） |
| 主类 | `com.http.iface.web.MvpApiTest` |
| 辅助 | `LocalEchoServer`（本机 echo，不依赖公网） |
| 最近结果 | **全部通过** |

---

## 用例清单

| 用例 ID | 标题 | 覆盖验收 | 断言要点 |
|---------|------|----------|----------|
| TC-API-01 | 健康检查 | 启动/连通 | `/api/health` → UP / HttpIface |
| TC-API-02 | GET + Query + Header | A-M-02/03/04 | 200、耗时、大小、响应头、JSON 美化、query 到达对端 |
| TC-API-03 | POST raw JSON | A-M-02/03 | Body 到达 echo |
| TC-API-04 | PUT / DELETE | A-M-02 | 方法正确 |
| TC-API-05 | urlencoded + form-data(file) | A-M-03 | 表单与文件内容到达对端 |
| TC-API-06 | 连接失败 | 补充约定 | `statusCode=0` 且 `errorMessage` 非空，HTTP 200（业务错误不抛 500） |
| TC-API-07 | 集合 CRUD | A-M-01/05 | 创建集合→保存→读取→更新→删除 |
| TC-API-08 | 100 请求持久化 | A-M-05 | 同一集合下列表数量 = 100 |
| TC-API-09 | 历史生命周期 | A-M-06 | 发送写入→详情恢复→清空 |
| TC-API-10 | Query↔URL 同步 | A-M-03 | url-to-table / table-to-url |
| TC-API-11 | 耗时合理性 | 耗时约定 | 延迟约 50ms 的接口，`elapsedMs` ∈ [40, 5000] |

## 既有单测（一并纳入回归）

| 类 | 覆盖 |
|----|------|
| `QueryUrlSyncTest` | URL/Query 解析与回写 |
| `JsonFormatterTest` | JSON 美化 / 非 JSON 原样 |
| `ApacheHttpClientServiceTest` | 客户端 GET/POST |
| `CollectionServiceTest` | 集合服务层保存读取 |
| `ApplicationTests` | 上下文冒烟 |

## 未用自动化覆盖（需手工 / 后续）

| 验收 ID | 原因 |
|---------|------|
| A-M-07 | Vue 界面闭环，本次范围为后端 API |
| A-M-09 | 启动时间需冷启动计时，未纳入本次 |
| A-M-10 HTTPS | 默认校验证书逻辑存在；未接真实 HTTPS 证书用例（可后续补） |

## 执行命令

```powershell
$env:JAVA_HOME='D:\tool\jdk-21.0.3'
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
mvn test
# 仅 API 套件：
mvn test -Dtest=MvpApiTest
```

## 回归中发现并已修复

发送前若把 Query 合并进 URL 且清空 query 列表，客户端再次 `applyQueryToUrl` 会把 URL 上的 query **剥掉**。已改为：仅当存在启用中的 query 行时才回写 URL。
