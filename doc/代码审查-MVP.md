# 代码审查报告（MVP）

| 项 | 内容 |
|----|------|
| 日期 | 2026-08-18 |
| 范围 | 后端 `src/main` + 前端 `frontend/src` + 测试 |
| 结论 | **REQUEST CHANGES → 已按 HIGH/MEDIUM 修复；`mvn clean test` 通过** |

---

## 总览

| 严重级别 | 发现 | 处理 |
|----------|------|------|
| CRITICAL | 0 | — |
| HIGH | 5 | 已修 |
| MEDIUM | 6 | 已修 |
| LOW | 若干 | 记录，阶段 2 再优化 |

---

## HIGH（已修复）

1. **开放监听面过大**  
   - 问题：默认 `0.0.0.0` 时，本机工具会变成可被局域网调用的开放 HTTP 代理。  
   - 修复：`server.address=127.0.0.1`。

2. **大响应体内存风险**  
   - 问题：先整包读入再截断，超大响应可 OOM。  
   - 修复：流式读取，上限 20MB，超出标记 `truncated`。

3. **form-data 文件无上限**  
   - 问题：Base64 文件可撑爆堆。  
   - 修复：后端 10MB 限制；前端上传前校验。

4. **发送占用数据库事务**  
   - 问题：`send` 原 `@Transactional` 包住外网 HTTP，长事务占连接。  
   - 修复：HTTP 在事务外执行；历史写入走短事务的 Repository 调用。

5. **HttpClient 未关闭**  
   - 修复：`@PreDestroy shutdown()`；单测 `tearDown` 同步关闭。

---

## MEDIUM（已修复）

1. **历史丢失 Query 表**：发送时不再清空 query 再入库，保留原始请求模型。  
2. **历史写入污染实时响应**：`capHistoryResponse` 改为先 `copyResponse` 再截断。  
3. **历史存超大 body / 文件 Base64**：历史 body 上限 20 万字符；入库前剥离 `fileBase64`。  
4. **H2 `AUTO_SERVER=TRUE`**：已去掉，降低额外 TCP 暴露面。  
5. **仅允许 http/https**：拒绝 `file://` 等协议（已加单测）。  
6. **API/前端容错**：`sync-query` 类型校验；集合创建空 body；前端加载/删除/历史增加 try/catch；删除当前集合时重置编辑区。

---

## LOW（未改，可后续）

- `App.vue` 体量偏大，可拆组件。  
- Header 自动补全、深色主题等未做（非 MVP）。  
- HTTPS 证书校验专项单测未补。  
- Vue 界面手工验收（A-M-07）仍待做。

---

## 回归

```text
mvn clean test   # JDK 21，全部通过（含 MvpApiTest 11 + rejectsNonHttpScheme）
```

---

## 建议

当前可作为阶段 1 代码质量基线。进入阶段 2 前优先补：界面手工验收、HTTPS 用例、敏感字段加密方案（待确认事项 Q10）。
