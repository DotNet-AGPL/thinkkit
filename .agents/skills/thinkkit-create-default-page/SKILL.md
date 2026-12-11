---
name: thinkkit-create-default-page
description: Use when user asks to create an admin page, or says "创建管理页", "新建管理页"（面向 java-service/ Spring Boot 后端 + vue-app/ 前端）.
---

# 快速创建默认管理页（Java / java-service + vue-app 版）

> 本 skill 为 **java-service/（Spring Boot 3 + Java 21 + MyBatis-Plus）** 后端 + **vue-app/（Vue 3 + Element Plus）** 前端生成管理页完整代码。
> 与 .NET 版（thinkkit-create-default-page-net，面向 dotnet-service + vue-app）**前端同构**，差异仅在后端语言与目录。

## 输入

- 实体模型设计.md（必填）

用户提供：
- md文档完整路径，如：`./docs/entity-model/客户管理/客户.md`
- 实体名称（必填），如"客户信息"
- 表名前缀（可选，默认 `biz_`；系统/个人域分别用 `sys_` / `personal_`）
- 所属模块（必填，若 md 文档中缺失则需用户提供）

---

## 流程

```
读取md文档 → 解析实体定义 → 校验字段 → 生成 SQL 脚本 → 生成后端代码 → 生成前端代码 → 注册路由 → 校验完整性
```

> ⚠️ **主键约定**：本项目所有实体以 `code` 为业务标识；详情/更新/删除均按 `code`（路由 `code/{code}`）。

---

## 文件位置

### 后端（`java-service/`）

| 类型 | 路径 |
|------|------|
| **SQL 建表脚本** ⭐ | `java-service/sql/V{version}__create_{module}_tables.sql`（手工执行；`db/init.sql` 仅系统表 + 种子） |
| Domain 实体 | `com.thinkkit.sysModule.{module}.domain.{EntityName}` |
| Domain 仓储接口 | `com.thinkkit.sysModule.{module}.domain.{EntityName}Repository`（+ `{PageName}Query` 查询条件） |
| Domain 领域服务 | `com.thinkkit.sysModule.{module}.domain.{DomainName}DomainService`（仅纯逻辑，无 Mapper） |
| 仓储实现（Mapper） | `com.thinkkit.sysModule.{module}.infrastructure.mapper.{EntityName}Mapper` |
| 仓储实现（Impl） | `com.thinkkit.sysModule.{module}.infrastructure.persistence.{EntityName}RepositoryImpl` |
| DTO ⭐ | `com.thinkkit.sysModule.{module}.dto.{PageName}DTO`（一个大 Dto，内嵌 `SaveDTO` / `ImportResultDTO` / `ImportErrorDTO` / 子实体 DTO） |
| VO ⭐ | `com.thinkkit.sysModule.{module}.vo.{PageName}VO`（一个大 VO，内嵌 `PageVO` / `DetailVO` / 各 `*OptionVO` / 子实体 VO） |
| 应用服务 | `com.thinkkit.sysModule.{module}.application.{EntityName}AppService`（编排 + 事务 + DTO/VO 映射） |
| Controller ⭐ | `com.thinkkit.sysModule.{module}.controller.{PageName}Controller`（按页面命名，路由 `{aggregate}/{page}`） |

### 前端（`vue-app/`）

| 类型 | 路径 |
|------|------|
| 前端页面 | `vue-app/src/views/{module}/{PageName}.vue` |
| 前端 API | `vue-app/src/api/{module}/{pageName}.ts` |
| 前端类型 | `vue-app/src/types/{module}/{pageName}.ts` |
| 前端路由 | `vue-app/src/router/modules/{module}.ts`（注册到 `vue-app/src/router/index.ts`） |

---

## 分层约定（DDD-lite，强制）

`java-service/` 新模块按**聚合分包**，依赖方向单向，不允许反向引用：

```
controller → application → domain ← infrastructure
                  ↑            ↑
                dto/vo      common(Paged/BaseEntity)
```

| 层 | 位置 | 允许 | 禁止 |
|---|---|---|---|
| domain | `sysModule/{module}/domain` | 实体、内嵌枚举、仓储接口、查询条件 record、领域服务；`common.page.Paged` | MyBatis-Plus `Page`/`Wrapper`、Spring 注解、Mapper |
| application | `sysModule/{module}/application` | 编排仓储、事务、DTO/VO 映射、参数校验 | Mapper、Wrapper、SQL、其他 AppService |
| infrastructure | `sysModule/{module}/infrastructure` | Mapper（`@Mapper`，包名以 `.mapper` 结尾）、RepositoryImpl、`Scd2Template` | DTO/VO 业务编排 |
| controller | `sysModule/{module}/controller` | `Result<T>` 包装、参数绑定、鉴权 | 直接调用 Repository/Mapper |

补充规则：

- 实体放 `domain`，允许保留 `@TableName/@TableField` 作为过渡（MyBatis-Plus 注解暂不下沉）
- 仓储接口只返回领域对象与 `Paged<T>`，**不出现** `Page`/`Wrapper`；查询条件用 `{PageName}Query` record
- 更新一律走 `Repository.update(old, next)`（改 `old.copy()` 副本，内部 `Scd2Template` 关旧开新），**禁止 `updateById`**
- 一个聚合一个仓储；关联表（`sys_role_menu`、`sys_user_department`）不单独建聚合
- 领域服务只放纯逻辑（授权闭包、树构建、主部门判定），不注入 Mapper
- 参考实现：
  - `sysModule/sysNotice`：domain / application / infrastructure 完整 CRUD 样例
  - `sysModule/sysAi`：非 CRUD 样例（SSE 流式、通道池、手工权限校验 `AiPermissionGuard`）

---

## 实体类型 → 前端组件 映射表

| 实体类型 | 前端组件 | 说明 |
|----------|----------|------|
| 文本 | el-input | 文本输入 |
| 长文本 | el-input (textarea) | 多行文本 |
| 整数 | el-input-number | 数字输入 |
| 小数 | el-input-number | 数字输入 |
| 布尔 | el-switch | 开关 |
| 日期 | el-date-picker | 日期选择（仅日期，对应 DATE 类型） |
| 日期时间 | el-date-picker | 日期时间选择（对应 TEXT 时间串） |
| 下拉 | el-select | 下拉单选 |
| 图片 | ImageUpload | 单图/多图上传组件 |
| 附件 | GeneralFileUpload | 文件上传组件（存控件 JSON，支持单/多文件） |

---

## MD文档解析规则

### 文档格式

本项目的实体模型文档由 `thinkkit-entity-model-design` 生成，格式如下：

```markdown
# {模块中文名} 实体模型设计

## 业务实体

### {实体中文名称}

**实体名：{EntityName}**

**表名：{prefix}_{table_name}**（prefix 默认 `biz_`）

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|--------|----------|----------|----------|------------|------------|
| 字段1 | 文本 | | field1 | VARCHAR(128) | |
| 关联字段 | 文本 | 关联部门的编码 | dept_code | VARCHAR(64) | 关联部门，索引 |
```

> 若文档缺失 `**实体名**`，则由实体中文名/CamelCase 推导；`{模块}` 由用户提供。

### 字段解析

| 解析项 | 来源 | 用途 |
|--------|------|------|
| 实体中文名 | `###` 标题 | 生成中文名称、菜单标题 |
| 实体名（PascalCase） | **实体名**行 | 类名、目录名 |
| 所属模块 | 用户提供（`{module}`） | 决定代码目录/包名 |
| 表名 | **表名**行 | 生成表名 |
| 字段中文名 | 第一列 | 生成字段注释、表单标签 |
| 实体类型 | 第二列 | 映射前端组件（使用内置映射表） |
| 表字段名 | 第四列 | Entity 属性名（驼峰转换） |
| 表字段备注 | 第六列 | 解析关联：含"关联"关键字 |

### 关联关系识别

- 备注列包含"关联"关键字
- 格式：`关联{实体}.{字段}`（如：关联部门的名称字段）
- 生成逻辑：
  - 字段名：取实体名 + Code（如 deptCode）
  - 显示字段名：取实体名 + 字段名（如 deptName）
  - 搜索条件：生成对应下拉选项
  - 表格列：显示关联实体字段
  - 表单：生成下拉选择器
- **接口聚合原则**：关联下拉由**本页 Controller** 提供专用端点，应用服务注入关联**聚合仓储**（禁止注入其他 AppService、禁止前端跨模块 import API）

### 子实体识别与解析

当 MD 文档中存在"子实体"章节时，解析规则如下。**支持多个子实体章节**：

```markdown
### 子实体：客户联系人

**表名：biz_customer_contact**
**关联关系**：客户 (一) ←→ 客户联系人 (多)

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|--------|----------|----------|----------|------------|------------|
| 客户编码 | 文本 | 关联客户 | customer_code | TEXT | 必填，索引 |
| 联系人姓名 | 文本 | | contact_name | TEXT | 必填 |
```

**解析规则**：

| 解析项 | 来源 | 用途 |
|--------|------|------|
| 子实体章节 | 遍历所有以"### 子实体："开头的章节 | 识别为子实体（支持多个） |
| 子表名 | **表名**：行 | 生成子表表名 |
| 外键字段 | 字段名形如 `{parent}_code` / `{ref_entity}_code`（文本/编码类型） | 作为外键关联主表 `code`（**禁止 `{parent}_id` 数字关联**） |
| 索引 | 外键字段自动标记为索引 | 生成数据库索引 |

**多子实体数据结构**（一大 Dto + 内嵌子实体 Dto）：

```typescript
// 大 DTO - 内嵌子实体 DTO（保留 DTO 后缀；TS 用 interface + namespace 合并）
export interface CustomerManageDTO {}
export namespace CustomerManageDTO {
  export interface SaveDTO {
    code?: string
    name?: string
    customerContacts?: ContactDTO[]  // 客户联系人
    customerTags?: TagDTO[]          // 客户标签
  }
  export interface ContactDTO { /* 子实体字段 */ }
  export interface TagDTO { /* 子实体字段 */ }
}
```

**子实体处理策略**：

| 策略项 | 选择 | 说明 |
|--------|------|------|
| 删除策略 | 级联软删除 | 删除主表时，所有子表同步软删除（deleted=true） |
| 操作方式 | 内联编辑 | 在主表编辑弹窗的表单下方 Tab 中直接编辑子表 |
| 独立管理 | 否 | 不生成子表独立管理菜单，仅在主表弹窗底部 Tab 中管理 |
| 外键约束 | 不生成 | 建表SQL不生成 FOREIGN KEY 约束 |
| UNIQUE KEY | 不生成 | 建表SQL不生成 UNIQUE KEY 约束 |
| DTO/VO组织 | 内嵌类 ⭐ | 每页一个大 VO + 一个大 Dto；子实体/下拉/导入结果等作为内嵌类（保留 `VO`/`DTO` 后缀） |

**子实体数据保存规则**（统一处理；主表按 `code` 定位，禁止用数字 id）：

| 场景 | 条件 | 处理动作 |
|------|------|----------|
| 新增主表 | 请求 `code` 为空 | 生成 code → INSERT 主表 → 循环处理每个子表列表 |
| 更新主表 | 请求 `code` 存在 | 按 `code` 取当前版本 → `old.copy()` → 改副本 → `scd2.update(old, next)` → 循环处理子表 |
| 新增子表记录 | 子表记录 `code` 为空 | 生成 code → INSERT（关联列写主表 code） |
| 更新子表记录 | 子表记录 `code` 存在 | 按 `code` 关旧开新 |
| 删除子表记录 | 数据库有但前端无 | 软删除（deleted=true） |

---

## 设计规范

生成的管理页面采用企业级设计标准，确保专业、稳重、简洁的视觉风格。

### 1. 色彩方案

> **禁止使用 hex 字面量**（生成后必须通过 `npm run lint:colors`）。颜色一律使用令牌：
> - 品牌主色 `var(--el-color-primary)`；品牌渐变 `var(--app-brand-gradient)` / `var(--app-brand-gradient-hover)`
> - 中性/语义：`var(--el-text-color-*)`、`var(--el-border-color-*)`、`var(--el-fill-color-*)`、`var(--el-color-success|warning|danger)`
> - 自定义/特殊色：`var(--app-*)`（定义在 `vue-app/src/styles/tokens.scss`，单一来源）

| 类型 | 取值 | 用途 |
|------|--------|------|
| 主色调 | `var(--el-color-primary)` | 主要操作按钮 |
| 主色调悬停 | `var(--el-color-primary-light-3)` | 按钮悬停状态 |
| 背景 | 页面 `var(--app-bg-main)` / 表头 `var(--el-fill-color-light)` | 页面、表格表头 |
| 文字 | `var(--el-text-color-primary)` / `var(--el-text-color-regular)` | 主标题、表格内容 |
| 边框 | `var(--el-border-color*)` | 卡片、表格边框 |
| 成功/警告/危险 | `var(--el-color-success/warning/danger)` | 状态标签 |

### 2. 布局结构

```
搜索卡片区 (Flex 左右布局)
├── 左侧：搜索表单 + 搜索/重置按钮 (flex: 1)
└── 右侧：工具栏按钮 (新增/导出/导入)
内容区 (表格)
```

- **根容器固定 `class="list-page"`，`padding: 0`**；搜索卡与表格卡**视觉合并为一张卡**（相邻边框重叠、圆角归零）。
- 搜索卡内边距 `16px 20px`、表格卡内边距 `0`、分页 `16px 20px`、卡片间无外部间距 —— **全部由全局 `vue-app/src/styles/list-page.scss` 提供**。
- 内容安全区由布局 `DashboardLayout.vue` 的 `.page-container` 统一提供（`padding: clamp(12px, 1.5vw, 24px)`），**页面不再自带 padding**。
- 窗口变小时自动调整（Flexbox `flex-wrap`）。

### 3. 组件规范

#### 对话框

```vue
<el-dialog
  width="70%"
  destroy-on-close
  :close-on-click-modal="false"
  center
  align-center
>
  <div class="dialog-scroll-outer">
    <div class="dialog-scroll-inner">
      <!-- 表单内容 -->
    </div>
  </div>
</el-dialog>
```

**弹窗规范**：
- 宽度：70%
- 高度：max-height: 70vh
- 内容区域：双层容器方案（dialog-scroll-outer + dialog-scroll-inner），支持滚动且无水平滚动条
- 居中：`center` + `align-center` 实现水平和垂直居中

📄 详细样式见：[templates/dialog-style.md](templates/dialog-style.md)

#### 表单布局

表单采用两列布局（el-row + el-col）：
- 普通字段：`<el-col :span="12">`（两列并排）
- 长文本字段：`<el-col :span="24">`（占满一行）
- **严格禁止**：使用 `:span="8"` 或其他值创建三列/多列布局

📄 详细规范见：[templates/form-layout.md](templates/form-layout.md)

### 4. 按钮样式

| 属性 | 值 |
|------|-----|
| 高度 | 36px |
| 圆角 | 6px |
| 过渡 | 0.2s ease |
| 悬停 | 上移1px + 颜色变化 |
| 颜色 | `var(--el-color-primary)` / 悬停 `var(--el-color-primary-light-3)` |

### 5. 卡片样式

列表页卡片由 `el-card`（`shadow="never"`）承担，类名固定为 `search-card` / `table-card`；卡片合并、内边距、圆角与分页对齐均由全局 `vue-app/src/styles/list-page.scss` 统一控制，**页面 scoped 内不得重复声明**。

### 6. 表格样式

```scss
.xxx-table {
  :deep(.el-table__header th) {
    background: var(--el-fill-color-light);
    color: var(--el-text-color-regular);
    font-weight: 600;
    font-size: 13px;
  }

  :deep(.el-table__body tr:hover > td) {
    background: var(--app-bg-soft);
  }
}
```

### 7. 排版规范

| 元素 | 字号 | 字重 |
|------|------|------|
| 主标题 | 22px | 600 |
| 副标题/描述 | 14px | - |
| 表格表头 | 13px | 600 |
| 表格内容 | 14px | - |

### 8. 响应式（PC 优先 + 移动端特例）

以 **PC 端为设计基准**，Flexbox 自适应为主；移动端按需补充，不做全站响应式框架。

- 主布局：依赖 CSS Flexbox 的 `flex-wrap` 自然布局，禁止三列及以上栅格。
- **允许** `@media screen and (max-width: 768px)` 做移动端特例（搜索项整行、隐藏 PC 表格卡、显示卡片列表、底部留白等）。
- **允许** 使用 `isMobile`（来自 `composables/useResponsive.ts`）做**结构性切换**（如 `v-if="!isMobile"` 隐藏 PC 表格卡），但不要引入重型响应式库。
- 移动端样式放在 scoped 的 `@media` 内，保留在页面内，不新增全局样式块。

### 9. 交互体验

- 保留必要的微交互（0.2s过渡）
- 避免花哨的动画效果
- 对话框禁止点击遮罩关闭
- 删除操作使用确认对话框
- 双击表格行打开只读详情（复用同一弹窗，只读态不可编辑、不可提交）
- 操作成功/失败有明确提示

---

## 步骤

### 0. 模板文件完整性检查（强制）⭐

**必须读取 `templates/` 目录下的所有模板文件，禁止跳过任何文件**：

| 模板文件 | 必读性 | 用途 |
|---------|--------|------|
| `templates/database.md` | **强制** ⭐ | SQL 建表脚本模板 |
| `templates/backend.md` | **强制** | 后端代码生成模板（Domain/Repository/AppService/Controller/DTO/VO） |
| `templates/frontend-component.md` | **强制** | Vue组件模板 |
| `templates/frontend-style.md` | **强制** ⭐ | 样式模板（必须保持多行格式） |
| `templates/frontend-type.md` | **强制** | TypeScript类型定义 |
| `templates/frontend-api.md` | **强制** | API封装模板 |
| `templates/frontend-extra.md` | **强制** | 路由注册 |
| `templates/dialog-style.md` | 强制 | 弹窗样式规范 |
| `templates/form-layout.md` | 强制 | 表单两列布局规范 |
| `rules/code-rules.md` | **强制** | Java 编码规范 |

> ⚠️ **遗漏模板文件会导致生成不完整**（如遗漏 database.md 导致缺少 SQL 脚本）

### 1. 读取并解析MD文档

- 读取用户指定的 md 文档路径
- 解析实体名称对应的表格定义
- 提取所属模块、表名、字段列表

### 2. 前置检查

#### 2.1 文件存在性检测（批量检查）

| 文件类型 | 路径 | 不存在时 | 优先级 |
|---------|------|----------|--------|
| **SQL 脚本** ⭐ | `java-service/sql/V{version}__create_{module}_tables.sql`（新建业务模块），`db/init.sql` 仅系统表/种子 | **生成 V\* 脚本，版本递增** | **最高** |
| Domain 实体/仓储/应用服务 | `com.thinkkit.sysModule.{module}.*` | 创建 | 高 |
| Controller | `com.thinkkit.sysModule.{module}.controller.{PageName}Controller` | 创建 | 高 |
| 前端 API | `vue-app/src/api/{module}/{pageName}.ts` | 新建 | 高 |
| 前端类型 | `vue-app/src/types/{module}/{pageName}.ts` | 新建 | 高 |
| 前端页面 | `vue-app/src/views/{module}/{PageName}.vue` | 新建 | 高 |

**SQL 脚本检测** ⭐：
- 新业务模块统一生成 `java-service/sql/V{version}__create_{module}_tables.sql`，**不再追加到 `db/init.sql`**
- `db/init.sql` 冻结为系统表 + 种子基线（启动时仍自动执行），不承载新业务模块表
- 版本号：`java-service/sql/` 下现有 `V*` 最大值 +1（目录为空从 `V1` 开始；目录不存在则创建）
- 脚本随代码提交，生成后必须**手工执行**（本地库不执行则页面访问报表不存在）

#### 2.2 关联实体校验（按需检查）

- 仅当 MD 文档中存在关联字段时才执行
- 检查被关联的实体是否已存在：
  - 后端：检查 `com.thinkkit.sysModule.{关联模块}.domain.{关联实体名}` 是否存在
  - 前端：检查 `vue-app/src/api/{关联模块}/{关联实体名}.ts` 是否存在
- 若关联实体不存在：阻止创建，提示用户"请先创建关联实体 {关联实体名}"

#### 2.3 重复创建检测（可选，仅用户要求时执行）

- 检查目标实体是否已存在（Domain 实体/Repository/RepositoryImpl/AppService/Controller）
- 若已存在：
  - 字段完全一致：提示"无需更新"
  - 字段有差异：询问用户是否增量更新（默认取消）

### 3. SQL 建表脚本生成 ⭐

> **强制要求**：所有实体创建必须生成 `V*` 建表脚本并**手工执行**，不可跳过，也不得再追加到 `db/init.sql`。

1. **读取模板**：完整读取 `templates/database.md` 模板文件 ⭐
2. **确定版本号**：`java-service/sql/` 不存在则创建；取现有 `V*` 最大值 +1，空目录从 `V1` 开始
3. **生成脚本**：`java-service/sql/V{version}__create_{module}_tables.sql`（SQLite 方言）
   - 主表 + 所有子表 `CREATE TABLE IF NOT EXISTS` + 索引（幂等）
   - 表名、列名、类型必须与 Entity `@TableField` 严格一致
   - 包含完整字段定义、索引、行内 `--` 注释
4. **提示用户手工执行（不自动运行）**：

   ```powershell
   # Java 本地库：java-service/data/thinkkit.db
   db-sqlite.exe query java-service/data/thinkkit.db -f java-service/sql/V{version}__create_{module}_tables.sql
   # 或
   sqlite3 java-service/data/thinkkit.db ".read java-service/sql/V{version}__create_{module}_tables.sql"
   ```
5. **执行后校验**：`SELECT name FROM sqlite_master WHERE type='table' AND name='{table_name}';`

### 4. 后端代码生成

> **性能优化**：后端各层、SQL 脚本和前端代码生成可并行执行，无依赖关系。

#### 4.1 生成顺序

1. **Domain 实体**：读取 `templates/backend.md` §1 → `domain/{EntityName}.java`（+ 子实体）
2. **Domain 仓储 + Infrastructure 实现**：读取 §2 → `domain/{EntityName}Repository.java` + `infrastructure/mapper/{EntityName}Mapper.java` + `infrastructure/persistence/{EntityName}RepositoryImpl.java`
3. **DTO/VO**：读取 §3 → `{PageName}DTO.java` + `{PageName}VO.java`（一大 Vo + 一大 Dto）
4. **应用服务**：读取 §4 → `application/{EntityName}AppService.java`
5. **Controller**：读取 §5 → `{PageName}Controller.java`（按页面，路由 `{aggregate}/{page}`）

#### 4.2 代码规范

- Entity 继承 `BaseEntity`，枚举定义为内嵌枚举并实现 `IEnum<String>` + `@JsonValue`
- 每页一个大 `{PageName}VO` + 一个大 `{PageName}DTO`；所有出参内嵌大 VO、入参内嵌大 DTO（保留 `VO`/`DTO` 后缀）
- 业务标识 `code`：路由 `code/{code}`（详情/更新/删除）；分页返回 `Result<Page<{PageName}VO.PageVO>>`
- 应用服务直接实现类（`@Service @RequiredArgsConstructor`），**只注入 Domain 仓储**（禁止注入 Mapper、禁止注入其他 AppService）
- 所有 Entity/DTO/VO 添加 `@Accessors(chain = true)`；Entity 另加 `@EqualsAndHashCode(callSuper = true)`
- 关联下拉由本页 Controller 提供、应用服务注入关联聚合的 Repository（接口聚合原则）
- 全部字段/类添加中文 Javadoc 注释
- 编码风格严格按照 `rules/code-rules.md` 执行

### 5. 前端代码生成

> **性能优化**：前端代码生成与后端并行执行。

根据设计规范生成前端代码确保页面遵循企业级设计标准。

#### 5.1 模板文件

| 模板文件 | 描述 |
|---------|------|
| `templates/frontend-type.md` | TypeScript 类型定义 |
| `templates/frontend-api.md` | API 封装 |
| `templates/frontend-component.md` | Vue 组件（核心，不含样式） |
| `templates/frontend-style.md` | **Vue 组件样式模板（Sass 样式，必须保持多行格式）** ⭐ |
| `templates/frontend-extra.md` | 路由注册 |
| `templates/dialog-style.md` | 弹窗样式规范 |
| `templates/form-layout.md` | 表单两列布局规范 |

> ⚠️ **重要**：模板是代码生成的唯一来源。生成时必须严格遵循模板内容，**不得参考项目中的现有页面实现**。
>
> ⚠️ **样式模板特别说明**：`frontend-style.md` 包含完整的 Sass 样式代码，格式已固定。生成时必须完整读取并粘贴，**严格禁止压缩为单行格式**（会导致编译错误）。

#### 5.2 生成要求

| 元素 | 要求 |
|------|------|
| 页面容器 | 根容器固定 `class="list-page"`，不加 padding（安全区由布局提供） |
| 页面标题 | 22px 主标题 + 14px 描述 |
| 工具栏 | 搜索卡内右侧按钮组（`.toolbar`），不单独成卡、不加下边距 |
| 表格 | 白色卡片 + 边框 + 浅灰表头 + 斑马纹 |
| 按钮 | 主色 `var(--el-color-primary)`，悬停 `var(--el-color-primary-light-3)` |
| 对话框 | `width="70%"` + 双层滚动容器（dialog-scroll-outer / dialog-scroll-inner） |
| 表单布局 | 两列布局（el-row + el-col），支持 Flexbox 自适应 |
| 分页 | 始终右侧固定（`justify-content: flex-end`） |
| 响应式 | PC 优先 + Flexbox 自适应（`flex-wrap`）；移动端用 `@media`/`isMobile` 特例 |
| 图片字段 | 使用 ImageUpload 组件 |
| 附件字段 | 使用 GeneralFileUpload 组件 |
| 导入导出 | 根据 MD 文档字段列表，动态生成导出字段映射和导入校验逻辑 |
| 导出映射 | `excelData` 和 `headers` 的 key 使用中文标签，值为 `row.字段名` |
| 导入校验 | 必填字段添加 `if (!row['中文标签'])` 校验，非必填字段用条件赋值 |
| 列宽设置 | 文本20、编码15、数字10、状态10、日期15、长文本30 |
| 删除权限 🔒 | 列表行删除按钮必须带 `v-auth="'{aggregate}:{page}:delete'"`，后端 DELETE 端点校验同一权限码 |
| 双击查看 👁 | 表格 `@row-dblclick` 打开只读弹窗；主表单 `:disabled`，子表控件逐个 `:disabled` 并隐藏新增/删除，底部仅「关闭」 |

### 6. 路由注册（嵌套结构）⭐

遵循项目规范，统一使用嵌套路由结构（父路由 + children）：

1. 父路由：模块根路径（如 `customer`）
2. redirect：自动跳转第一个子页面
3. children：子页面数组，支持扩展
4. 注册：在 `vue-app/src/router/index.ts` 导入并合并到 dashboard children

详见 `templates/frontend-extra.md` 的路由模板和扩展示例

### 7. 生成校验（完整性检查）⭐

必须检查以下关键项，确保生成完整：

| 检查项 | 检查内容 | 缺失时的处理 | 优先级 |
|--------|----------|--------------|--------|
| **SQL 脚本** ⭐ | `java-service/sql/V*__create_{module}_tables.sql` 是否存在，且已提示手工执行 | 提示缺少 SQL 脚本，必须生成并给出执行命令 | **最高** |
| 路由注册 | `vue-app/src/router/index.ts` 是否导入 `{module}Routes` | 自动追加 | 高 |
| **样式代码存在** ⭐ | `<style lang="scss" scoped>` 是否存在且包含多行内容 | 提示用户重新生成 | 高 |
| **样式格式正确** ⭐ | 样式是否为多行格式（非压缩单行） | 提示用户重新生成 | 高 |
| **列表页规范** ⭐ | 根容器为 `class="list-page"`，scoped 未重复声明卡片间距、未写死品牌色 | 改为 `list-page` 并删除重复声明 | 高 |
| **删除权限** 🔒 | 列表删除按钮含 `v-auth="'{aggregate}:{page}:delete'"`，且后端 DELETE 用同一权限码 | 补 `v-auth` / 对齐权限码，裸删除直接判不合格 | 高 |
| **只读查看** 👁 | 表格含 `@row-dblclick`；只读态无「确定」、子表无新增/删除、主表单与子表控件禁用；选择列/操作列双击不触发 | 按模板补齐只读模式 | 中 |
| **颜色令牌** ⭐ | 生成页不得含**任何 hex**（`npm run lint:colors` 必须 0 命中），一律用 `var(--el-*)` / `var(--app-*)` | 改为令牌后重新生成 | 高 |
| **VO/DTO 内嵌** ⭐ | 每页一个大 `{PageName}VO` / 一个大 `{PageName}DTO`；详情/更新/删除按 `code/{code}` | 按模板重构 | 高 |

> 🔒 删除权限靠菜单授权：生成后需在菜单管理为该页面新增 BUTTON 权限（权限标识 = `{aggregate}:{page}:delete`）并授予角色；未授权的非管理员看不到删除按钮，直接调接口返回 403（超级管理员不受影响）。

---

## 约束

0. **强制生成 SQL 脚本** ⭐：所有实体创建必须生成 `java-service/sql/V{version}__create_{module}_tables.sql`（SQLite 方言、幂等），**手工执行**；禁止再向 `db/init.sql` 追加业务表 DDL。`init.sql` 只保留系统表 + 种子。

1. **强制读取所有模板** ⭐：必须读取 `templates/` 目录下的所有模板文件（包括 `database.md`、`backend.md`），禁止跳过。遗漏模板文件会导致生成不完整。

2. **严格使用模板**：必须严格按照 `templates/` 目录中的模板生成代码。模板是唯一参考标准，**禁止参考项目内已有页面**（`vue-app/src/views/` 目录下的任何文件）。

### 后端代码生成规则（Java）

- ✅ **必须**：实体继承 `BaseEntity`，不重复声明标准字段（id/code/createTime/updateTime/createByCode/updateByCode/remark/deleted/uid/validFrom/validTo）
- ✅ **必须**：枚举定义为实体内嵌枚举，实现 `IEnum<String>` 且 `@JsonValue`；DTO/VO 中枚举用 `String`
- ✅ **必须**：应用服务使用 `@Service @RequiredArgsConstructor`，**只注入 Domain 仓储**（Mapper 只在 RepositoryImpl 内出现）
- ✅ **必须**：写操作 `@Transactional(rollbackFor = Exception.class)`
- ✅ **必须**：业务异常抛 `BusinessException(404/400, "消息")`
- ✅ **必须**：`applyTo` 默认 **null 覆盖**（支持清空字段）；不可改字段 `@Mapping(ignore = true)`；`status`/`sort`/枚举/布尔在 `applyTo` 里判空保持原值（对齐 .NET `if (x.HasValue)`）
- ✅ **必须**（单据实体）：继承 `BillEntity`（**不要**重复声明 `billStatus`；列 `bill_status` + 索引仍要建），状态流转调 `submit/approve/reject/close`，写操作前 `ensureEditable()`；前端用 `BillStatusTag` + `BILL_STATUS_OPTIONS`（见 `docs/单据审批规范.md`）
- ✅ **必须**：表名/列名与 SQL 脚本严格一致
- ✅ **必须**：统一返回 `Result<T>`，分页返回 `Result<Page<{PageName}VO.PageVO>>`
- ✅ **必须** ⭐：**每页一个大 `{PageName}VO` + 一个大 `{PageName}DTO`**；内嵌 `PageVO`/`DetailVO`/`*OptionVO`/`SaveDTO`/`ImportResultDTO`/`ImportErrorDTO`/子实体类型，保留 `VO`/`DTO` 后缀
- ✅ **必须** ⭐：Controller 按页面命名（`{PageName}Controller`），路由 `{aggregate}/{page}`；详情/更新/删除 `code/{code}`
- ✅ **必须**：关联下拉由本页 Controller 提供专用端点，应用服务注入关联聚合的 Repository（接口聚合原则）
- ✅ **必须**：存在子实体时，生成独立子实体处理方法（`save{SubEntities}` / `load{SubEntities}` / `delete{SubEntities}`），禁止内联到 `create`/`update`
- ✅ **必须**：删除主表时级联软删除所有子表
- ✅ **必须** 🔒：DELETE 端点校验 `{aggregate}:{page}:delete`（`requirePermission(user, ...)`，管理员放行），与前端删除按钮使用同一权限码
- ✅ **必须**：所有 Entity/DTO/VO 添加 `@Accessors(chain = true)`（Entity 另加 `@EqualsAndHashCode(callSuper = true)`）
- ✅ **必须**：所有字段/类添加中文 Javadoc 注释
- ❌ **禁止**：应用服务注入 Mapper 或其他 AppService（只能注入本聚合与关联聚合的 Repository）
- ❌ **禁止**：手写 SQL（不使用 `@Select` 原生 SQL；使用 MyBatis-Plus 与 `MPJLambdaWrapper`）
- ❌ **禁止**：参考项目现有页面实现方式，编码风格以 `rules/code-rules.md` 为准

### 前端代码生成规则

- ✅ **必须**：完整读取模板文件，按模板结构生成
- ✅ **必须**：按页面组织前端 `api`/`types`（`{pageName}.ts`），类型与后端大 VO/DTO **对镜**（TS 用 `interface XxxVO {}` + `namespace XxxVO { export interface PageVO ... }` 合并实现内嵌）
- ✅ **必须**：仅替换占位符（`{EntityName}`、`{PageName}`、`{module}`、`{entityName}`、`{pageName}`、`{aggregate}`、`{page}` 等）
- ✅ **必须**：根据 MD 文档字段，按模板格式生成表单项
- ✅ **必须**：导出导入功能使用前端 xlsx 库实现，不依赖后端下载接口
- ✅ **必须**：导入时前端解析 Excel 并校验格式后，调用后端 `batch-create` 接口批量提交
- ✅ **必须**：表单布局严格使用两列（`<el-col :span="12">`）或单列（`<el-col :span="24">`），禁止三列或更多列
- ✅ **必须**：根容器固定 `class="list-page"`；卡片合并/间距/内边距/分页对齐由全局 `vue-app/src/styles/list-page.scss` 提供，scoped 内不得重复声明 ⭐
- ✅ **必须** 🔒：列表行删除按钮带 `v-auth="'{aggregate}:{page}:delete'"`，禁止裸删除；子表弹窗内的本地删行不需要权限标识
- ✅ **必须** 👁：列表行双击打开同一弹窗的只读模式（`dialogMode='view'`）；只读态禁用主表单与子表控件、隐藏子表新增/删除、底部仅「关闭」、`handleSubmit` 首行兜底返回
- ✅ **必须**：完整读取 `templates/frontend-style.md` 样式模板 ⭐
- ✅ **必须**：保留 Sass 样式的所有换行和缩进格式 ⭐
- ✅ **必须**：使用嵌套路由结构（父路由 + children）⭐
- ✅ **必须**：路由文件已存在时追加 children，不存在时创建嵌套结构 ⭐
- ❌ **禁止**：查看、参考或模仿 `vue-app/src/views/` 目录下的任何现有页面
- ❌ **禁止**：修改模板的布局结构、组件嵌套关系、样式类名
- ❌ **禁止**：将同一行多个字段合并为三列或更多列布局
- ❌ **禁止**：添加模板中不存在的功能、组件或样式
- ❌ **禁止**：自行创新或优化模板中的代码实现
- ❌ **禁止**：使用 hex 字面量（必须通过 `npm run lint:colors`） ⭐
- ❌ **禁止**：压缩 Sass 样式代码为单行格式 ⭐（会导致编译错误）
- ❌ **禁止**：删除样式模板中的换行符 ⭐

---

## 占位符说明

| 占位符 | 说明 | 示例 |
|--------|------|------|
| {module} | 模块包名（camelCase，决定后端包/前端目录） | sysNotice |
| {EntityName} | 实体名称（PascalCase，聚合名） | Notice |
| {entityName} | 实体名称（camelCase） | notice |
| {PageName} | 页面名称（PascalCase，大 VO/DTO/Controller 命名） | NoticeManage |
| {pageName} | 页面名称（camelCase，前端 api/types 文件命名） | noticeManage |
| {aggregate} | 聚合路由前缀（kebab-case） | notice |
| {page} | 页面子路由（kebab-case） | manage |
| {path} | API 路由（= `{aggregate}/{page}`） | notice/manage |
| {table_name} | 主表名 | biz_customer |
| {中文名称} | 实体中文名称 | 客户信息 |
| {refEntity} | 关联实体名（camelCase） | department |
| {RefEntity} | 关联实体名（PascalCase） | Department |
| {ref_entity} | 关联字段列名（snake_case） | dept_code |
| {SubEntity} | 子实体名（PascalCase） | CustomerContact |
| {subEntity} | 子实体名（camelCase） | customerContact |
| {subEntities} | 子实体复数（camelCase） | customerContacts |
| {PREFIX} | 编码前缀（实体编码前缀，如 NOTICE） | NOTICE |

> 🔒 删除权限码由占位符拼出：`{aggregate}:{page}:delete`（例：`notice:manage:delete`），前端 `v-auth` 与后端 `requirePermission` 必须完全一致。

---

## 验证方式

- 后端：`java-service/` 下 `mvn -DskipTests compile`（编译通过）
- 前端：`vue-app/` 下 `npm run build`（tsc 类型检查 + Vite 构建）
- 颜色校验：`vue-app/` 下 `npm run lint:colors`（应为 0 命中）
- SQL 基线：生成 `java-service/sql/V*__create_*.sql` 并**手工执行**成功（`sqlite_master` 能查到新表）
- 用最小实体端到端生成并核对全部文件（SQL 脚本、后端各层、前端页面/API/类型/路由）

---

## SCD2 拉链与 code 路由（强制，与 .NET 端对齐）

### 1. 拉链表（版本化）
- `BaseEntity` 已含 `uid` / `validFrom` / `validTo`；新实体**不要**重复声明这三个字段。
- DDL 必带 `uid` / `valid_from` / `valid_to`；**不建 `uid_open` 列**，改用部分唯一索引保证"当前版本唯一"：
  `CREATE UNIQUE INDEX IF NOT EXISTS ux_{table}_uid_open ON {table} (uid) WHERE valid_to IS NULL;`
  再补 `CREATE INDEX IF NOT EXISTS ix_{table}_uid ON {table} (uid);`
- 查询：默认只返回当前版本（`Scd2CurrentVersionInterceptor` 自动追加 `valid_to IS NULL`）；需要历史版本时显式写 `valid_to` 条件。
- 更新：**禁止**直接 `mapper.updateById(patch)`，必须 `scd2.update(patch)`（关旧开新：旧行写 `valid_to`，插入同 `uid` 的新行）。
  - 服务类通过 `@RequiredArgsConstructor` 注入 `private final Scd2Template scd2;`
  - 继承 `MPJBaseServiceImpl` 的服务必须 `@Override updateById` 委托给 `scd2.update(...)`
- 删除：仅 `removeById`（`deleted=true`），**不新增版本行**。
- 枚举字段（`IEnum<String>`）落库为字符串，列类型用 `TEXT`，**不要**用 `TINYINT`。

### 2. code 作为业务主键
- 详情/更新/删除一律按 `code` 定位：`GET/PUT/DELETE /{module}/code/{code}` 或前端约定路径（如 `/user/{code}`、`/role/user/{userCode}/permissions`）。
- 新增接口必须同时提供 `code` 路由；仅内部使用的批量/统计接口可保留 id。
- 列表/详情 VO 必须返回 `code`；涉及用户的 VO 返回 `userCode`（不再返回 `userId`）。
## 待办（未来调整）

- [ ] 将 `java-service/` 现有各模块的 DTO/VO 统一为“**一大 Vo/DTO 内嵌类**”写法（对齐 .NET 版与 `templates/backend.md`）：
  - 合并 `XxxPageVO` / `XxxDetailVO` 等为一个大 `{PageName}VO`（内嵌 `PageVO` / `DetailVO` / 各 `*OptionVO`）
  - 合并 `XxxDTO` 为一个大 `{PageName}DTO`（内嵌 `SaveDTO` / `ImportResultDTO` / `ImportErrorDTO`）
  - 涉及模块：`sysDept`、`sysMenu`、`sysRole`、`sysPost`、`sysUser`、`sysNotice`、`sysBusinessFile`、`sysPersonalFile`、`sysBiReport`、`sysOperation`、`sysPermission`
  - 说明：仅内部类名/组织结构调整，**JSON 接口不变，前端无需改动**；改造后以 `mvn -DskipTests compile` 验证
