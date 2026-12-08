---
description: 执行多步骤计划时自动使用子代理并行处理
alwaysApply: true
---

# 子代理执行规则

## 触发条件

当用户要求执行包含多个步骤的执行计划（MD 文档）时，应自动使用 subagent-driven-development 技能。

## 执行方式

1. 首先加载 subagent-driven-development 技能：`@skill: subagent-driven-development`
2. 按照技能文档的流程执行计划
3. 每个任务使用新的子代理（implementer）
4. 任务完成后进行规范审查（spec-reviewer）和代码质量审查（code-quality-reviewer）

## 执行流程

```
1. 阅读计划文件，提取所有任务的完整文本和上下文
2. 使用 TodoWrite 创建任务列表
3. 按顺序执行每个任务：
   a. 调度实施者子代理（包含完整任务文本 + 上下文）
   b. 实施者有问题时回答问题
   c. 调度规范审查者子代理
   d. 审查通过后调度代码质量审查者子代理
   e. 标记任务完成
4. 所有任务后调度最终代码审查者
```

## 不要

- 不要逐个步骤手动执行
- 不要跳过子代理审查流程
- 不要询问用户是否使用子代理（除非计划中有依赖关系需要确认）
- 不要在规范合规性审查通过之前开始代码质量审查

## 自动触发关键词

以下情况应自动应用此规则：
- 执行计划/plan
- 执行 MD/md 文档
- 多步骤任务
- 实施计划/implementation plan
