<!-- Parent: ../AGENTS.md -->
<!-- Generated: 2026-08-18 | Updated: 2026-08-18 -->

# doc

## Purpose

产品与工程文档。实现功能前以本目录为准；代码与文档冲突时先更新文档或在进度里记录决策。

## Key Files

| File | Description |
|------|-------------|
| `需求分析.md` | 功能/非功能需求、范围、数据模型 |
| `开发计划与进度.md` | 阶段计划、任务清单、实施进度记录 |
| `验收标准.md` | 可勾选的验收项 |
| `测试用例-MVP.md` | MVP 后端自动化用例与执行结果 |
| `代码审查-MVP.md` | MVP 代码审查与修复记录 |
| `页面设计.md` | 三栏 UI 设计（对齐用户截图） |
| `待确认事项.md` | 阻塞或影响设计的待补充信息 |

## Subdirectories

无（前端文档见 `../frontend/AGENTS.md`）。

## For AI Agents

### Working In This Directory

- 改需求时同步改 `需求分析.md` 的修订记录，并评估是否影响进度与验收。
- 每完成一个开发任务：更新 `开发计划与进度.md` 状态 + 追加一条进度记录（日期、做了什么、下一步）。
- 用户补充需求后：能拍板的写入需求分析；仍不确定的留在待确认事项并调整优先级。
- 不要把实现细节（类名清单、临时调试笔记）写进需求分析。

### Testing Requirements

- 文档本身不跑测试。验收项必须可验证，避免空泛描述。

### Common Patterns

- 状态用：未开始 / 进行中 / 已完成 / 阻塞。
- 优先级用：P0 / P1 / P2。

## Dependencies

### Internal

- 根目录 `AGENTS.md` 中的开发约束。

### External

- 无。

<!-- MANUAL: -->
