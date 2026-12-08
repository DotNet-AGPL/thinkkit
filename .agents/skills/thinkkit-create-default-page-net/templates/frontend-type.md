# 前端类型定义模板

> 根据 MD 文档中的字段定义动态生成 TypeScript 类型。
> 类型与后端 .NET 大 Vo / 大 Dto **一一对镜**（camelCase JSON 序列化）。
>
> ⭐ **核心约定**：**一页一个大 `{PageName}VO` + 一个大 `{PageName}DTO`**，辅助结构作为内嵌成员。
> TS 无内嵌类，使用 **`interface Xxx {}` + `namespace Xxx { export interface ... }` 合并**实现 `Xxx.PageVO` 形式的引用；内嵌名保留 `VO`/`DTO` 后缀。

## 文件位置

```
vue-app/src/types/{module}/{pageName}.ts
```

> 示例：`types/customer/customerManage.ts`、`customerFileManage.ts`、`customerMaintainManage.ts`。

## 单据实体（需要审批）

- 后端字段 `billStatus`（`BillStatusEnum`）、列 `bill_status`；TS 直接复用共享类型，**不要**在页面里重复定义状态字符串：

```ts
import type { BillStatus } from '@/types/common/billStatus'
// 大 Vo / Dto 中：
billStatus?: BillStatus
```

## 命名映射

| 后端 | 前端 TS |
|------|---------|
| `{PageName}Vo` | `{PageName}VO`（+ `namespace`） |
| `{PageName}Vo.PageVo` | `{PageName}VO.PageVO` |
| `{PageName}Vo.DetailVo` | `{PageName}VO.DetailVO` |
| `{PageName}Vo.*OptionVo` | `{PageName}VO.*OptionVO` |
| `{PageName}Dto` | `{PageName}DTO`（+ `namespace`） |
| `{PageName}Dto.SaveDto` | `{PageName}DTO.SaveDTO` |
| `{PageName}Dto.ImportResultDto` | `{PageName}DTO.ImportResultDTO` |
| `{PageName}Dto.ImportErrorDto` | `{PageName}DTO.ImportErrorDTO` |

```typescript
/** {中文名称}管理页 - 视图对象 */
export interface {PageName}VO {}

export namespace {PageName}VO {
  /** {中文名称}列表项（分页查询专用） */
  export interface PageVO {
    id: number
    code?: string
    name?: string
    // 关联字段显示名
    {refEntity}Code?: string
    {refEntity}Name?: string
    // 标准字段
    createTime: string
    updateTime?: string
  }

  /** {中文名称}详情 */
  export interface DetailVO {
    id: number
    code?: string
    name?: string
    {refEntity}Code?: string
    {refEntity}Name?: string
    // 子实体完整列表（有子实体时生成）
    // {subEntities}?: {SubEntity}VO[]
    createTime: string
    updateTime?: string
  }

  // 子实体（有子实体时生成）
  // export interface {SubEntity}VO { id: number; name?: string }

  /** {中文名称}下拉选项 */
  export interface OptionVO {
    value: string
    label: string
  }

  // 关联实体下拉（按需；语义化命名，保留 VO 后缀）
  // export interface {RefEntity}OptionVO { value: string; label: string }
}

/** {中文名称}管理页 - DTO */
export interface {PageName}DTO {}

export namespace {PageName}DTO {
  /** 保存（创建/更新共用） */
  export interface SaveDTO {
    code?: string
    name?: string
    // 子实体列表（有子实体时生成）
    // {subEntities}?: {SubEntity}DTO[]
  }

  // 子实体（有子实体时生成）
  // export interface {SubEntity}DTO { code?: string; name?: string }

  /** 导入结果 */
  export interface ImportResultDTO {
    total: number
    success: number
    failed: number
    errors: ImportErrorDTO[]
  }

  /** 导入错误项 */
  export interface ImportErrorDTO {
    row: number
    field: string
    message: string
  }
}

/** 查询参数 */
export interface {EntityName}QueryParams {
  page: number
  size: number
  keyword?: string
  status?: string
  {refEntity}Code?: string
}
```

## 与 .NET 后端类型映射

| .NET 类型 | TS 类型 | 说明 |
|-----------|---------|------|
| `long` / `int` | `number` | 数字 |
| `string` / `string?` | `string` / `string?` | 字符串 |
| `bool` | `boolean` | `true/false`（非 0/1） |
| 枚举（ToString） | `string` | 枚举名称字符串，如 `'ENABLED'` |
| `DateTime` | `string` | 序列化为 `yyyy-MM-dd HH:mm:ss` |
| `DateOnly` | `string` | 序列化为 `yyyy-MM-dd` |
| `decimal` | `number` | 数字 |
| `List<T>` | `T[]` | 数组 |
| `PageResult<T>` | `{ records: T[]; total: number }` | 分页（camelCase） |

> **规范依据**：
> - code-rules.md DTO/VO 规范：「每页一个大 Vo + 一个大 Dto，辅助结构内嵌」
> - 接口聚合原则：「Vue 页面仅调用自身 Controller 端点」
> - 查询参数（`{EntityName}QueryParams`）可保持平级结构
> - 分页返回 `PageResult<T>` 序列化为 `{ records, total, size, current }`（camelCase）
