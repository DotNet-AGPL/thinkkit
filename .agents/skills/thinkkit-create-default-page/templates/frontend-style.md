# 前端 Vue 组件样式模板

> 包含页面 scoped 样式定义及 Flexbox 自适应布局。
>
> **⚠️ 重要**：此文件格式已固定，生成时必须完整复制，严格禁止压缩为单行格式。

---

## 全局依赖（重要）⭐

列表页的**卡片合并、内边距、分页对齐、内容安全区**已由全局统一提供，**页面 scoped 内禁止重复声明**：

| 全局来源 | 提供内容 |
|---------|---------|
| `vue-app/src/styles/list-page.scss` | `.list-page` 根容器、`search-card`/`table-card` 合并与内边距、`.pagination-wrapper` 对齐 |
| 布局 `DashboardLayout.vue` 的 `.page-container` | 内容安全区 `padding: clamp(12px, 1.5vw, 24px)` |

> 因此：**根容器固定 `class="list-page"`**，其 `padding` 必须为 `0`（不要再写 `padding: 24px`）。

---

## Style 部分代码（仅 Scoped 样式，无需全局样式块）

```vue
<style lang="scss" scoped>
// 说明：卡片合并 / 间距 / 内边距 / 分页对齐 / 安全区 均由全局提供
// （vue-app/src/styles/list-page.scss + 布局 .page-container），此处不得重复声明。

// 搜索表单样式
.search-form {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;

  .search-left {
    display: flex;
    align-items: flex-start;
    gap: 16px;
    flex: 1;
    flex-wrap: wrap;
  }

  .search-form-items {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
  }

  .search-item {
    display: flex;
    align-items: center;
    gap: 8px;

    label {
      flex-shrink: 0;
      font-size: 14px;
      color: var(--el-text-color-regular);
      white-space: nowrap;
    }

    .el-input,
    .el-select {
      width: 180px;
    }
  }

  .search-form-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }
}

// 工具栏样式（位于搜索卡内右侧，不单独成卡）
.toolbar {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

// 双层滚动容器：外层裁剪溢出，内层滚动条通过负 margin 推到裁剪区外
.dialog-scroll-outer {
  max-height: 70vh;
  overflow: hidden;
}

.dialog-scroll-inner {
  max-height: 70vh;
  overflow-y: auto;
  margin-right: -17px;
  padding-right: 17px;
}

// 子实体表格工具栏
.sub-table-toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}
</style>
```

---

## 关键要点

| 要点 | 说明 |
|------|------|
| 格式保持 | **严格禁止压缩 Sass 样式代码**，必须保持多行格式 |
| 根容器 | 固定 `class="list-page"`，`padding: 0`（安全区由布局提供） |
| 卡片 | `search-card` + `table-card`，合并/内边距由全局 `list-page.scss` 控制，scoped 不重复 |
| 工具栏 | `.toolbar` 位于搜索卡内右侧，**禁止**加 `margin-bottom`（避免虚高） |
| 弹窗滚动 | 双层容器方案（dialog-scroll-outer + dialog-scroll-inner） |
| 自适应布局 | 依赖 Flexbox `flex-wrap` 实现，不使用 @media 断点（移动端特例除外） |

---

## 使用方式

在生成前端组件时：
1. **完整读取** `templates/frontend-style.md`
2. **保持格式**：不得修改换行、缩进、括号嵌套结构
3. **粘贴到 Vue 组件末尾**：作为一个 `<style lang="scss" scoped>` 部分
4. **不得**再加入 `.crud-container` / `.search-card` / `.table-card` / `.pagination-wrapper` 的间距声明（已全局化）

---

## 格式验证

### ✅ 正确格式示例

```scss
.search-form {
  display: flex;
  align-items: flex-start;

  .search-left {
    display: flex;
  }
}
```

### ❌ 错误格式示例（会导致编译失败）

```scss
.search-form { display: flex; align-items: flex-start; .search-left { display: flex; } }
```

**编译错误信息**：
```
[sass] expected "}".
```

---

## 注意事项

1. **不要删除换行符**：每个选择器和规则必须保持独立行
2. **不要合并嵌套选择器**：嵌套层级必须清晰分隔
3. **保持 Flexbox 自适应**：依赖 `flex-wrap` 进行布局调整
4. **弹窗样式**：双层容器方案已内置，无需额外全局样式
5. **禁止重复声明全局间距**：`list-page` 已提供卡片合并与内边距

---

## 为什么需要独立文件？

**原因分析**：

| 问题 | 独立文件解决方案 |
|------|------------------|
| AI 压缩样式 | 文件格式已固定，AI 无法修改 |
| Token 限制 | AI 必须完整读取，无法删除 |
| 生成错误 | 可以对比模板验证格式 |
| 多次迭代 | 每次生成都从模板读取，不会累积错误 |
| 全局规范漂移 | 明确指向全局 `list-page.scss`，避免各页各写一套间距 |
