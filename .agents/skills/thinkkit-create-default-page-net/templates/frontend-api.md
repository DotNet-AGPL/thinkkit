# 前端 API 封装模板

> 根据 MD 文档中的字段定义动态生成 API 接口。
> 子实体数据包含在主表 `SaveDTO` 中，随主表接口一起提交，后端自动处理级联保存。
> 所有 API 函数仅调用自身页面端点，不跨模块导入（接口聚合原则）。
> **业务标识使用 `code`**：详情/更新/删除按 `code`。
>
> ⭐ **核心约定**：**按页面组织**（`{pageName}.ts`），类型引用后端对镜的**大 Vo / 大 Dto 内嵌成员**。

## 文件位置

```
vue-app/src/api/{module}/{pageName}.ts
```

> 示例：`api/customer/customerManage.ts`、`orderFileManage.ts`、`orderMaintainManage.ts`。

```typescript
import { get, post, put, del } from '@/utils/request'
import type {
  {PageName}VO,
  {PageName}DTO,
  {EntityName}QueryParams
} from '@/types/{module}/{pageName}'

/** 分页查询（返回列表专用 VO，不含子实体完整列表） */
export function get{EntityName}Page(params: {EntityName}QueryParams) {
  return get<{ records: {PageName}VO.PageVO[]; total: number }>('/{aggregate}/{page}/page', { params })
}

/** 按编码获取详情 */
export function get{EntityName}ByCode(code: string) {
  return get<{PageName}VO.DetailVO>(`/{aggregate}/{page}/code/${code}`)
}

/** 创建 */
export function create{EntityName}(data: {PageName}DTO.SaveDTO) {
  return post<{PageName}VO.DetailVO>('/{aggregate}/{page}', data)
}

/** 更新（按编码） */
export function update{EntityName}(code: string, data: {PageName}DTO.SaveDTO) {
  return put<{PageName}VO.DetailVO>(`/{aggregate}/{page}/code/${code}`, data)
}

/** 删除（软删除，按编码） */
export function delete{EntityName}(code: string) {
  return del(`/{aggregate}/{page}/code/${code}`)
}

/** 获取自身下拉选项 */
export function get{EntityName}Options() {
  return get<{PageName}VO.OptionVO[]>('/{aggregate}/{page}/options')
}

/** 批量创建（导入用） */
export function batchCreate{EntityName}(data: {PageName}DTO.SaveDTO[]) {
  return post<{PageName}DTO.ImportResultDTO>('/{aggregate}/{page}/batch-create', data)
}

// ========== 子实体相关说明 ==========
// 子实体数据不需要单独的 API 接口：
// 1. 子实体数据包含在主表 DTO 的 {subEntities} 字段中（内嵌 {SubEntity}DTO）
// 2. 创建/更新主表时，后端自动处理子表的新增/更新/删除
// 3. 删除主表时，后端自动级联软删除子表（deleted=true）
// 4. 获取详情接口返回的主表 VO 中包含子实体数组数据（内嵌 {SubEntity}VO）
```

## 端点对应关系

| 前端函数 | 方法 | 路径 | 对应 .NET Minimal API |
|----------|------|------|------------------------|
| `get{EntityName}Page` | GET | `/{aggregate}/{page}/page` | `group.MapGet("/page", ...)` |
| `get{EntityName}ByCode` | GET | `/{aggregate}/{page}/code/{code}` | `group.MapGet("/code/{code}", ...)` |
| `create{EntityName}` | POST | `/{aggregate}/{page}` | `group.MapPost("", ...)` |
| `update{EntityName}` | PUT | `/{aggregate}/{page}/code/{code}` | `group.MapPut("/code/{code}", ...)` |
| `delete{EntityName}` | DELETE | `/{aggregate}/{page}/code/{code}` | `group.MapDelete("/code/{code}", ...)` |
| `get{EntityName}Options` | GET | `/{aggregate}/{page}/options` | `group.MapGet("/options", ...)` |
| `batchCreate{EntityName}` | POST | `/{aggregate}/{page}/batch-create` | `group.MapPost("/batch-create", ...)` |

> ⚠️ 前端路径不写 `/api`：`request.ts` 的 `baseURL` 已配置为 `/api`。
> ⚠️ 关联下拉数据源：若被关联实体也提供 options 端点，可直接复用（不额外造接口）；若需按当前页授权过滤（如维护页的授权会场），则在本页大 Vo 内新增语义化 `*OptionVO` 并新增端点。
