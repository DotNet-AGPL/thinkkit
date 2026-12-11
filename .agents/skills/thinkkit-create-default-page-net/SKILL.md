---
name: thinkkit-create-default-page-net
description: Use when user asks to create an admin page, or says "创建管理页", "新建管理页"（面向 dotnet-service/.NET 后端）.
---

# 快速创建默认管理页（.NET / dotnet-service 版）

> 本 skill 为 **dotnet-service（.NET 10 Clean Architecture）** 后端生成管理页完整代码。
> 原 Java 版（thinkkit-create-default-page）仅面向 `java-service/`（Spring Boot + MyBatis-Plus），两者不可混用。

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
读取md文档 → 解析实体定义 → 校验字段 → 生成SQL脚本 → 生成后端代码（含端点注册） → 生成前端代码 → 注册前端路由 → 校验完整性
```

> ⚠️ **主键约定**：本项目所有实体以 `code` 为业务标识；详情/更新/删除均按 `code`（路由 `code/{code}`）。所有端点统一注册在 `ApiEndpoints` 的 `/api` 分组下，页面端点类不得重复添加 `/api` 前缀。

---

## 文件位置

### 后端（本仓库根目录）

| 类型 | 路径 |
|------|------|
| **SQL 建表脚本** ⭐ | `sql/V{version}__create_{module}_tables.sql`（dotnet-service/sql/，手工执行） |
| Domain 实体 | `src/Domain/{Module}/Aggregates/{EntityName}Aggregate/{EntityName}.cs` |
| Domain 仓储接口 | `src/Domain/{Module}/Aggregates/{EntityName}Aggregate/I{EntityName}Repository.cs` |
| Application Service | `src/Application/{Module}/{EntityName}/Services/{EntityName}AppService.cs` |
| Application DTO ⭐ | `src/Application/{Module}/{EntityName}/Dto/{PageName}Dto.cs`（一个大 Dto，内嵌 `SaveDto` / `ImportResultDto` / `ImportErrorDto`） |
| Application VO ⭐ | `src/Application/{Module}/{EntityName}/Vo/{PageName}Vo.cs`（一个大 Vo，内嵌 `PageVo` / `DetailVo` / 各 `*OptionVo`） |
| Data 实体配置 | `src/Infrastructure/Persistence/EntityConfigurations/{Module}/{EntityName}Configuration.cs` |
| Data 仓储实现 | `src/Infrastructure/Persistence/Repositories/{Module}/{EntityName}Repository.cs` |
| WebApi 模块聚合 | `src/Presentation/WebApi/Endpoints/{Module}/{Module}Endpoints.cs` |
| WebApi 页面端点 | `src/Presentation/WebApi/Endpoints/{Module}/{PageName}Endpoints.cs` |
| 权限码常量 🔒 | `src/Shared/Authorization/PermissionCodes.cs`（页面码 `{Module}` 与危险操作 `{PageName}Delete`） |

### 前端（`vue-app`）

| 类型 | 路径 |
|------|------|
| 前端页面 | `vue-app/src/views/{module}/{PageName}.vue` |
| 前端 API | `vue-app/src/api/{module}/{pageName}.ts` |
| 前端类型 | `vue-app/src/types/{module}/{pageName}.ts` |
| 前端路由 | `vue-app/src/router/modules/{module}.ts`（注册到 `vue-app/src/router/index.ts`） |

---

## 实体类型 → 前端组件 映射表

| 实体类型 | 前端组件 | 说明 |
|----------|----------|------|
| 文本 | el-input | 文本输入 |
| 长文本 | el-input (textarea) | 多行文本 |
| 整数 | el-input-number | 数字输入 |
| 小数 | el-input-number | 数字输入 |
| 布尔 | el-switch | 开关 |
| 日期 | el-date-picker | 日期选择（仅日期，对应 DateOnly/DATE 类型） |
| 日期时间 | el-date-picker | 日期时间选择（对应 DateTime/DATETIME 类型） |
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

**表名：{prefix}_{table_name}**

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
| 所属模块 | 用户提供（`{Module}`） | 决定代码目录/命名空间 |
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

### 子实体识别与解析

当 MD 文档中存在"子实体"章节时，解析规则如下。**支持多个子实体章节**：

```markdown
### 子实体：客户联系人

**表名：biz_customer_contact**
**关联关系**：客户 (一) ←→ 客户联系人 (多)

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|--------|----------|----------|----------|------------|------------|
| 客户编码 | 文本 | 关联客户 | customer_code | VARCHAR(50) | 必填，索引 |
| 联系人姓名 | 文本 | | contact_name | VARCHAR(100) | 必填 |
```

**解析规则**：

| 解析项 | 来源 | 用途 |
|--------|------|------|
| 子实体章节 | 遍历所有以"### 子实体："开头的章节 | 识别为子实体（支持多个） |
| 子表名 | **表名**：行 | 生成子表表名 |
| 外键字段 | 字段名形如 `{parent}_code` / `{ref_entity}_code`（文本/编码类型） | 作为外键关联主表 `Code`（**禁止 `{parent}_id` 数字关联**） |
| 索引 | 外键字段自动标记为索引 | 生成数据库索引 |

**多子实体数据结构**（一大 Dto + 内嵌子实体 Dto）：

```typescript
// 大 DTO - 内嵌子实体 DTO 类（保留 Dto 后缀；TS 用 interface + namespace 合并）
export interface CustomerManageDTO {
  // 主表字段（SaveDto 内）
}
export namespace CustomerManageDTO {
  export interface SaveDTO {
    code?: string
    name?: string
    // 子实体列表（每个子实体独立属性）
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
| 删除策略 | 级联软删除 | 删除主表时，所有子表同步软删除（Deleted=true） |
| 操作方式 | 内联编辑 | 在主表编辑弹窗的表单下方 Tab 中直接编辑子表 |
| 独立管理 | 否 | 不生成子表独立管理菜单，仅在主表弹窗底部 Tab 中管理 |
| 外键约束 | 不生成 | SQL 脚本不生成 FOREIGN KEY 约束 |
| UNIQUE KEY | 不生成 | SQL 脚本不生成 UNIQUE KEY 约束 |
| DTO/VO组织 | 内嵌类 ⭐ | 每页一个大 Vo + 一个大 Dto；子实体/下拉/导入结果等作为内嵌类（保留 `Vo`/`Dto` 后缀），主 DTO/VO 通过 `List<SubDto>?` 引用内嵌类 |

**子实体数据保存规则**（统一处理）：

| 场景 | 条件 | 处理动作 |
|------|------|----------|
| 新增主表 | 主表 ID 为空 | INSERT 主表 → 循环处理每个子表列表 |
| 更新主表 | 主表 ID 存在 | UPDATE 主表 → 循环处理每个子表列表 |
| 新增子表记录 | 子表记录 ID 为空 | INSERT |
| 更新子表记录 | 子表记录 ID 存在 | UPDATE |
| 删除子表记录 | 数据库有但前端无 | 软删除（Deleted=true） |

---

## 设计规范

生成的管理页面采用企业级设计标准，确保专业、稳重、简洁的视觉风格。

### 1. 色彩方案

> **禁止使用 hex 字面量**（生成后必须通过 `npm run lint:colors`）。颜色一律使用令牌：
> - 品牌主色 `var(--el-color-primary)`；品牌渐变 `var(--app-brand-gradient)` / `var(--app-brand-gradient-hover)`
> - 中性/语义：`var(--el-text-color-*)`、`var(--el-border-color-*)`、`var(--el-fill-color-*)`、`var(--el-color-success|warning|danger)`
> - 自定义/特殊色：`var(--app-*)`（定义在 `src/styles/tokens.scss`，单一来源）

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
- 搜索卡内边距 `16px 20px`、表格卡内边距 `0`、分页 `16px 20px`、卡片间无外部间距 —— **全部由全局 `src/styles/list-page.scss` 提供**。
- 内容安全区由布局 `.page-container` 统一提供（`padding: clamp(12px, 1.5vw, 24px)`），**页面不再自带 padding**。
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

### 5. 卡片样式

列表页卡片由 `el-card`（`shadow="never"`）承担，类名固定为 `search-card` / `table-card`；卡片合并、内边距、圆角与分页对齐均由全局 `src/styles/list-page.scss` 统一控制，**页面 scoped 内不得重复声明**。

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

### 8. 响应式（PC 优先 + Flexbox 自适应）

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
| `templates/database.md` | **强制** ⭐ | SQL 建表脚本生成模板（方言跟随 Database:Provider） |
| `templates/domain.md` | **强制** | Domain 层模板（实体 + 仓储接口） |
| `templates/application.md` | **强制** | Application 层模板（Service + DTO + VO） |
| `templates/data.md` | **强制** | Data 层模板（EntityConfiguration + Repository） |
| `templates/webapi.md` | **强制** | WebApi 层模板（Minimal API 端点） |
| `templates/frontend-component.md` | **强制** | Vue组件模板 |
| `templates/frontend-style.md` | **强制** ⭐ | 样式模板（必须保持多行格式） |
| `templates/frontend-type.md` | **强制** | TypeScript类型定义 |
| `templates/frontend-api.md` | **强制** | API封装模板 |
| `templates/frontend-extra.md` | **强制** | 路由注册 |
| `rules/code-rules.md` | **强制** | C#/.NET 编码规范 |

> ⚠️ **遗漏模板文件会导致生成不完整**（如遗漏 database.md 导致缺少 SQL 脚本）

### 1. 读取并解析MD文档

- 读取用户指定的 md 文档路径
- 解析实体名称对应的表格定义
- 提取所属模块、表名、字段列表

### 2. 前置检查

#### 2.1 文件存在性检测（批量检查）

| 文件类型 | 路径 | 不存在时 | 优先级 |
|---------|------|----------|--------|
| **SQL 建表脚本** ⭐ | `dotnet-service/sql/V{version}__create_{module}_tables.sql` | 生成（版本递增） | **最高** |
| **EF Core 实体配置** ⭐ | `src/Infrastructure/Persistence/EntityConfigurations/{Module}/{EntityName}Configuration.cs` | 创建 | **最高** |
| Domain 实体 | `src/Domain/{Module}/Aggregates/{EntityName}Aggregate/{EntityName}.cs` | 创建 | 高 |
| Application Service | `src/Application/{Module}/{EntityName}/Services/{EntityName}AppService.cs` | 创建 | 高 |
| WebApi 页面端点 | `src/Presentation/WebApi/Endpoints/{Module}/{PageName}Endpoints.cs` | 创建/追加到模块聚合 | 高 |
| 前端 API | `vue-app/src/api/{module}/{pageName}.ts` | 新建 | 高 |
| 前端类型 | `vue-app/src/types/{module}/{pageName}.ts` | 新建 | 高 |
| 前端页面 | `vue-app/src/views/{module}/{PageName}.vue` | 新建 | 高 |

**建表基线** ⭐：
- **唯一交付基线 = `dotnet-service/sql/V{version}__create_{module}_tables.sql`**，生成后**必须手工执行**
- 目录不存在时创建；版本号取现有 `V*` 最大值 +1，空目录从 `V1` 开始
- `EntityConfiguration` 只负责 EF Core 映射，**不能代替 SQL 脚本**：表名/列名/类型必须与脚本严格一致
- EF Core `EnsureCreated` 仅用于本地空库快速起库，**不作为交付/验收依据**；已有库新增表一律执行 V* 脚本

#### 2.2 关联实体校验（按需检查）

- 仅当 MD 文档中存在关联字段时才执行
- 检查被关联的实体是否已存在：
  - 后端：检查 `src/Domain/{关联模块}/Aggregates/{关联实体}Aggregate/{关联实体}.cs` 是否存在
  - 前端：检查 `vue-app/src/api/{关联模块}/{关联实体}.ts` 是否存在
- 若关联实体不存在：阻止创建，提示用户"请先创建关联实体 {关联实体名}"

#### 2.3 重复创建检测（可选，仅用户要求时执行）

- 检查目标实体是否已存在（Domain/Application/Data/WebApi 文件）
- 若已存在：
  - 字段完全一致：提示"无需更新"
  - 字段有差异：询问用户是否增量更新（默认取消）

### 3. SQL 建表脚本生成 ⭐

> **强制要求**：所有实体创建必须生成 SQL 建表脚本并手工执行，不可跳过，也不得只靠 `EnsureCreated`。

1. **读取模板**：完整读取 `templates/database.md` 模板文件 ⭐
2. **确定方言**：读取 `src/Presentation/WebApi/appsettings.json` 的 `Database:Provider`（SQLite 默认 / Postgres）
3. **确定版本号**：`dotnet-service/sql/` 不存在则创建；取现有 `V*` 最大值 +1，空目录从 `V1` 开始
4. **生成脚本**：`dotnet-service/sql/V{version}__create_{module}_tables.sql`
   - 主表 + 所有子表 `CREATE TABLE IF NOT EXISTS` + 索引（幂等）
   - 表名、列名、类型必须与 EntityConfiguration 完全一致
5. **提示用户手工执行（不自动运行）**：

   ```powershell
   # SQLite：<db> 为启动目录下的 app_data/WebApi.db（直接跑 bin 下 exe 时是 bin 内 app_data）
   db-sqlite.exe query <db> -f dotnet-service/sql/V{version}__create_{module}_tables.sql
   # 或
   sqlite3 <db> ".read dotnet-service/sql/V{version}__create_{module}_tables.sql"
   ```

   ```bash
   psql -h <host> -U <user> -d <db> -f dotnet-service/sql/V{version}__create_{module}_tables.sql
   ```

6. **执行后校验**：`SELECT name FROM sqlite_master WHERE type='table' AND name='{table_name}';`（Postgres 用 `\dt`）

### 4. .NET 后端代码生成

> **性能优化**：后端各层、SQL 脚本和前端代码生成可并行执行，无依赖关系。

#### 4.1 生成顺序（按依赖关系）

1. **Domain 层**：读取 `templates/domain.md` → 生成 `{EntityName}.cs` + 子实体 + `I{EntityName}Repository.cs`
2. **Application 层**：读取 `templates/application.md` → 生成 `{EntityName}AppService.cs`（按聚合，多页共享）+ `{PageName}Dto.cs` + `{PageName}Vo.cs`（每页一大 Vo/一大 Dto）
3. **Infrastructure.Persistence 层**：读取 `templates/data.md` → 生成 `{EntityName}Configuration.cs` + `{EntityName}Repository.cs`
4. **WebApi 层**：读取 `templates/webapi.md` → 生成 `{PageName}Endpoints.cs`（按页面，路由 `{aggregate}/{page}`），并在 `{Module}Endpoints.cs` 模块聚合中注册；新模块还需在 `ApiEndpoints.cs` 中注册模块聚合

#### 4.2 代码规范

- 实体继承 `BaseEntity`（含版本字段 `Uid/ValidFrom/ValidTo`），实现 `ICopyable<T>`（内嵌 Mapperly `[Mapper(UseDeepCloning = true)]` `Copy`），枚举定义为内嵌枚举并加 `[JsonConverter(JsonStringEnumConverter)]`
- 查询"当前版本"用扩展方法 `.Current()`（全表统一拉链/SCD2；不新增版本维度全局过滤器）
- 更新写法（关旧开新）：`var next = old.Copy(); dto.ApplyTo(next); repo.Update(old, next);`（`old` 保持原样）；删除用 `repo.Delete(old)`＝原地软删除（`Deleted=true`+`UpdateTime=now`，不新增版本行）
- Service 使用 `[Scoped]`（AutoWire 自动注册），数据变更后调用 `await _unitOfWork.CommitAsync()`
- 仓储实现使用 `[Scoped(typeof(IXxxRepository))]`，继承 `RepositoryBase<T>`
- EntityConfiguration 使用 `IEntityTypeConfiguration<T>`，表名/列名与 SQL 脚本严格一致
- 端点使用 Minimal API：静态类 `{PageName}Endpoints` + `RouteGroupBuilder`，在模块聚合 `{Module}Endpoints` 中注册；路由 = 聚合前缀 + 页面子路径（如 `customer/manage`），统一返回 `Result<T>` / `PageResult<T>` 并通过 `.ToApiResult()` 转换为 HTTP 结果
- 一页一个大 Vo + 一个大 Dto：辅助结构（下拉选项、导入结果、子项）作为内嵌类，命名保留 `Vo`/`Dto` 后缀
- 无请求体 Dto 的页面不建 Dto
- 所有类添加 XML 文档注释（`/// <summary>`）
- 编码风格严格按照 `rules/code-rules.md` 执行

### 5. 前端代码生成

> **性能优化**：前端代码生成与后端并行执行。

根据设计规范生成前端代码确保页面遵循企业级设计标准。

#### 5.1 模板文件

| 模板文件 | 描述 |
|---------|------|
| `templates/frontend-type.md` | TypeScript 类型定义 |
| `templates/frontend-api.md` | API 封装 |
| `templates/frontend-component.md` | Vue 组件（核心，约850行，不含样式） |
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
| 按钮 | 主色 `var(--el-color-primary)`（品牌色），悬停 `var(--el-color-primary-light-3)` |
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
| **SQL 脚本** ⭐ | **`dotnet-service/sql/V*__create_{module}_tables.sql` 是否存在，且已提示手工执行** | **提示缺少 SQL 脚本，必须生成并给出手工执行命令** | **最高** |
| **后端端点注册** ⭐ | **`{Module}Endpoints.cs` 是否调用 `Map{PageName}Endpoints()`；新模块是否在 `ApiEndpoints.cs` 注册** | **补上聚合注册，否则 404** | **最高** |
| 路由注册 | `vue-app/src/router/index.ts` 是否导入 `{module}Routes` | 自动追加 | 高 |
| **样式代码存在** ⭐ | **检查 `<style lang="scss" scoped>` 是否存在且包含多行内容** | **提示用户重新生成** | 高 |
| **样式格式正确** ⭐ | **检查样式是否为多行格式（非压缩单行）** | **提示用户重新生成** | 高 |
| **列表页规范** ⭐ | 根容器为 `class="list-page"`，scoped 未重复声明卡片间距、未写死品牌色 | 改为 `list-page` 并删除重复声明 | 高 |
| **颜色令牌** ⭐ | 生成页不得含**任何 hex**（`npm run lint:colors` 必须 0 命中），一律用 `var(--el-*)` / `var(--app-*)` | 改为令牌后重新生成 | 高 |
| **PolyType 注解** | 实体/Vo/Dto（含内嵌类）是否 `partial` + `[GenerateShape]`，文件是否有 `using PolyType;` | 补上注解与 `using PolyType;` | 中 |
| **删除权限** 🔒 | 删除按钮含 `v-auth="'{aggregate}:{page}:delete'"`；DELETE 端点 `.RequirePermission(PermissionCodes.{PageName}Delete)`；常量与权限码一致 | 补 `v-auth` / 端点级授权 / 常量，裸删除直接判不合格 | 高 |
| **只读查看** 👁 | 表格含 `@row-dblclick`；只读态无「确定」、子表无新增/删除、主表单与子表控件禁用；选择列/操作列双击不触发 | 按模板补齐只读模式 | 中 |

> 🔒 删除权限靠菜单授权：生成后需在菜单管理为该页面新增 BUTTON 权限（权限标识 = `{aggregate}:{page}:delete`）并授予角色；未授权的非管理员看不到删除按钮，直接调接口返回 403（超级管理员不受影响）。

---

## 约束

0. **强制生成 SQL 脚本** ⭐：所有实体创建必须包含 SQL 建表脚本，这是强制要求，不可跳过。命名规则：`V{version}__create_{module}_tables.sql`（放 `dotnet-service/sql/`），版本号递增，方言跟随 `Database:Provider`；脚本随代码提交，**必须手工执行**，不得用 `EnsureCreated` 代替基线。

1. **强制读取所有模板** ⭐：必须读取 `templates/` 目录下的所有模板文件（包括 `database.md`），禁止跳过任何文件。遗漏模板文件会导致生成不完整。

2. **严格使用模板**：必须严格按照 `templates/` 目录中的模板生成代码。模板是唯一参考标准，**禁止参考项目内已有页面**（`vue-app/src/views/` 目录下的任何文件）。

### 后端代码生成规则（.NET）

- ✅ **必须**：实体继承 `BaseEntity`，不重复声明标准字段（Id/Code/CreateTime/UpdateTime/Deleted/CreateByCode/UpdateByCode/Remark）及版本字段（Uid/ValidFrom/ValidTo）
- ✅ **必须**：实体实现 `ICopyable<T>`（内嵌 Mapperly `[Mapper(UseDeepCloning = true)]`，漏实现编译失败）；查询"当前版本"用 `.Current()`
- ✅ **必须**：实体与 Vo/Dto（含**所有 public 内嵌类**）加 `[GenerateShape]` 且声明为 `partial`，文件级 `using PolyType;`（PolyType 储备，不用全局 Using）
- ✅ **必须**：枚举定义为实体内嵌枚举，属性加 `[JsonConverter(typeof(JsonStringEnumConverter))]`
- ✅ **必须**：Service 使用 `[Scoped]` 自动注册，仓储实现使用 `[Scoped(typeof(IXxxRepository))]`
- ✅ **必须**：数据变更后调用 `await _unitOfWork.CommitAsync()`
- ✅ **必须**：业务异常抛 `BusinessException(ResultCode.Xxx, "消息")`
- ✅ **必须**：EntityConfiguration 表名/列名与 SQL 脚本严格一致
- ✅ **必须**：Minimal API 端点统一返回 `Result<T>` / `Result` 后调用 `.ToApiResult()`，分页返回 `Result<PageResult<T>>`
- ✅ **必须** ⭐：**每页一个大 Vo（`{PageName}Vo`）+ 一个大 Dto（`{PageName}Dto`）**；列表/详情等出参为内嵌 `PageVo`/`DetailVo`，下拉为语义化 `*OptionVo`，创建/更新入参为内嵌 `SaveDto`，导入结果为内嵌 `ImportResultDto`（含 `ImportErrorDto`）；内嵌类保留 `Vo`/`Dto` 后缀
- ✅ **必须** ⭐：端点类按页面命名（`{PageName}Endpoints`），路由 `{aggregate}/{page}`；同一聚合多页时，按页面拆多个端点类（可共享同一 AppService），并由模块聚合 `{Module}Endpoints` 统一注册
- ❌ **禁止**：新增 MVC Controller、`[ApiController]`、`[Route]`、`ControllerBase`，或使用第三方端点生成器/程序集扫描注册端点
- ✅ **必须**：无请求体 Dto 的页面不建 Dto
- ✅ **必须**：所有类添加 XML 文档注释
- ✅ **必须**（单据实体）：继承 `BillEntity`（**不要**重复声明 `BillStatus`；`bill_status` 列与索引由 `AppDbContext` 统一映射，Configuration 里不要写），状态流转调 `Submit/Approve/Reject/Close`，写操作前 `EnsureEditable()`；前端用 `BillStatusTag` + `BILL_STATUS_OPTIONS`（见 `docs/单据审批规范.md`）
- ✅ **必须**：当存在子实体时，生成独立子实体处理方法（`AddXxx` / `UpdateXxx(old, next)` / `DeleteXxx`），禁止内联到 `CreateAsync`/`UpdateAsync` 主方法
- ✅ **必须**：删除主表时级联软删除"本聚合子表"（各聚合仓库覆盖 `CascadeDeleteChildren`，与主表同一操作）；**逻辑关联不级联**（见 `code-rules.md`）；`Menu` 有子菜单时**禁止删除**
- ✅ **必须** 🔒：DELETE 端点用端点级 `.RequirePermission(PermissionCodes.{PageName}Delete)` 覆盖组级页面权限，并在 `src/Shared/Authorization/PermissionCodes.cs`「危险操作」区新增 `public const string {PageName}Delete = "{aggregate}:{page}:delete";`
- ❌ **禁止**：引入其他 Service（只允许注入仓储接口，避免循环依赖）
- ❌ **禁止**：手写 SQL（不使用 FromSqlRaw/ExecuteSqlRaw）
- ❌ **禁止**：手动填充 CreateTime/UpdateTime/Deleted/CreateByCode/UpdateByCode（AutoFillSaveChangesInterceptor 自动处理）；删除统一调 `entity.SoftDelete()`（或 `repo.Delete(entity)`），勿在 Service 里手写这两个字段
- ❌ **禁止**：参考项目现有页面实现方式，编码风格以 `rules/code-rules.md` 为准

### 前端代码生成规则

- ✅ **必须**：完整读取模板文件，按模板结构生成
- ✅ **必须**：按页面组织前端 `api`/`types`（`{pageName}.ts`），类型与后端大 Vo/Dto **对镜**（TS 用 `interface XxxVO {}` + `namespace XxxVO { export interface PageVO ... }` 合并实现内嵌）
- ✅ **必须**：仅替换占位符（`{EntityName}`、`{PageName}`、`{module}`、`{entityName}`、`{pageName}`、`{aggregate}`、`{page}` 等）
- ✅ **必须**：根据 MD 文档字段，按模板格式生成表单项
- ✅ **必须**：导出导入功能使用前端 xlsx 库实现，不依赖后端下载接口
- ✅ **必须**：导入时前端解析 Excel 并校验格式后，调用后端 `batch-create` 接口批量提交
- ✅ **必须**：表单布局严格使用两列（`<el-col :span="12">`）或单列（`<el-col :span="24">`），禁止三列或更多列
- ✅ **必须**：根容器固定 `class="list-page"`；卡片合并/间距/内边距/分页对齐由全局 `src/styles/list-page.scss` 提供，scoped 内不得重复声明 ⭐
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
- ❌ **禁止**：压缩 Sass 样式代码为单行格式 ⭐（会导致编译错误）
- ❌ **禁止**：删除样式模板中的换行符 ⭐

---

## 占位符说明

| 占位符 | 说明 | 示例 |
|--------|------|------|
| {module} | 模块名（小写，前端目录/路由） | customer |
| {Module} | 模块名（PascalCase，后端命名空间） | Customer |
| {EntityName} | 实体名称（PascalCase，聚合名） | Customer |
| {entityName} | 实体名称（camelCase） | customer |
| {PageName} | 页面名称（PascalCase，大 Vo/Dto/端点类命名） | CustomerManage |
| {pageName} | 页面名称（camelCase，前端 api/types 文件命名） | customerManage |
| {aggregate} | 聚合路由前缀（kebab-case） | customer |
| {page} | 页面子路由（kebab-case） | manage |
| {table_name} | 主表名 | biz_customer |
| {path} | API 路由（= `{aggregate}/{page}`，kebab-case） | customer/manage |
| {中文名称} | 实体中文名称 | 客户信息 |
| {refEntity} | 关联实体名（camelCase） | department |
| {RefEntity} | 关联实体名（PascalCase） | Department |
| {ref_entity} | 关联字段列名（snake_case） | dept_code |
| {SubEntity} | 子实体名（PascalCase） | CustomerContact |
| {subEntity} | 子实体名（camelCase） | customerContact |
| {subEntities} | 子实体复数（camelCase） | customerContacts |
| {parent} | 主实体名（camelCase） | customer |
| {Parent} | 主实体名（PascalCase） | Customer |

> 🔒 删除权限码由占位符拼出：`{aggregate}:{page}:delete`（例：`customer:manage:delete`），前端 `v-auth`、`PermissionCodes.{PageName}Delete` 常量、端点授权必须完全一致。

---

## 验证方式

- 后端：`dotnet build`（编译通过）
- 前端：在 `vue-app` 下 `npm run build`（tsc 类型检查 + Vite 构建）
- 颜色校验：在 `vue-app` 下 `npm run lint:colors`（应为 0 命中）
- SQL 基线：生成 `dotnet-service/sql/V*__create_*.sql` 并**手工执行**成功（`sqlite_master` / `\dt` 能查到新表）
- 用最小实体端到端生成并核对全部文件（EntityConfiguration、后端各层、前端页面/API/类型/路由）