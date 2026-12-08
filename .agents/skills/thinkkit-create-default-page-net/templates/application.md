# Application 层模板（Service + 大 Vo + 大 Dto）

> 生成 Application 层的 Service、大 Vo、大 Dto。
> Service 使用 `[Scoped]` 自动注册（AutoWire 源生成器），无需手动 DI。
> **业务标识使用 `code`**：详情/更新/删除按 `code` 定位。
> 命名空间不使用 `ThinkKit` 前缀（本项目为 `Application.{Module}...`）。
>
> ⭐ **核心约定**：**每页一个大 Vo + 一个大 Dto**，辅助结构（列表/详情/下拉/导入结果/子项）作为**内嵌类**，内嵌类保留 `Vo`/`Dto` 后缀。无请求体 Dto 的页面不建 Dto。

## 文件位置

```
src/Application/{Module}/{EntityName}/
├── Services/{EntityName}AppService.cs      # 按聚合；同聚合多页共享
├── Dto/{PageName}Dto.cs                    # 一个大 Dto（内嵌 SaveDto / ImportResultDto / ImportErrorDto / 子实体 Dto）
└── Vo/{PageName}Vo.cs                      # 一个大 Vo（内嵌 PageVo / DetailVo / 各 *OptionVo / 子实体 Vo）
```

> 示例：演讲模块三页 → `CustomerManageVo/Dto`、`CustomerFileManageVo/Dto`、`CustomerMaintainManageVo/Dto`，均置于 `Customer/` 聚合目录下，共享 `CustomerAppService`。

## 大 Dto（Dto/{PageName}Dto.cs）

```csharp
using PolyType;

namespace Application.{Module}.{EntityName}.Dto;

/// <summary>{中文名称}管理页 - DTO</summary>
[GenerateShape]
public partial class {PageName}Dto
{
    /// <summary>保存（创建/更新共用）</summary>
    [GenerateShape]
    public partial class SaveDto
    {
        /// <summary>编码（更新时用于定位）</summary>
        public string? Code { get; set; }

        /// <summary>{字段中文名}</summary>
        public string? Name { get; set; }

        // 其他业务字段：按 MD 文档字段列表生成

        // 子实体列表（有子实体时生成，引用内嵌子实体 Dto）
        /// <summary>{子实体中文名}列表</summary>
        public List<{SubEntity}Dto>? {subEntities} { get; set; }
    }

    /// <summary>{子实体中文名}</summary>
    [GenerateShape]
    public partial class {SubEntity}Dto
    {
        /// <summary>{字段中文名}</summary>
        public string? Name { get; set; }
    }

    /// <summary>导入结果</summary>
    [GenerateShape]
    public partial class ImportResultDto
    {
        public int Total { get; set; }
        public int Success { get; set; }
        public int Failed { get; set; }
        public List<ImportErrorDto> Errors { get; set; } = new();
    }

    /// <summary>导入错误项</summary>
    [GenerateShape]
    public partial class ImportErrorDto
    {
        public int Row { get; set; }
        public string? Field { get; set; }
        public string? Message { get; set; }
    }
}
```

## 大 Vo（Vo/{PageName}Vo.cs）

> ⚠️ 职责分离：`PageVo` 仅含基本信息 + 关联显示名，**不含子实体列表**；`DetailVo` 含完整信息与子实体完整列表。

```csharp
using PolyType;

namespace Application.{Module}.{EntityName}.Vo;

/// <summary>{中文名称}管理页 - 视图对象</summary>
[GenerateShape]
public partial class {PageName}Vo
{
    /// <summary>列表项（分页查询专用）</summary>
    [GenerateShape]
    public partial class PageVo
    {
        /// <summary>ID</summary>
        public long Id { get; set; }

        /// <summary>编码</summary>
        public string? Code { get; set; }

        /// <summary>{字段中文名}</summary>
        public string? Name { get; set; }

        /// <summary>{关联实体中文名}编码</summary>
        public string? {RefEntity}Code { get; set; }

        /// <summary>{关联实体中文名}名称</summary>
        public string? {RefEntity}Name { get; set; }

        /// <summary>创建时间</summary>
        public DateTime CreateTime { get; set; }
    }

    /// <summary>详情</summary>
    [GenerateShape]
    public partial class DetailVo
    {
        /// <summary>ID</summary>
        public long Id { get; set; }

        /// <summary>编码</summary>
        public string? Code { get; set; }

        /// <summary>{字段中文名}</summary>
        public string? Name { get; set; }

        /// <summary>{关联实体中文名}编码</summary>
        public string? {RefEntity}Code { get; set; }

        /// <summary>{关联实体中文名}名称</summary>
        public string? {RefEntity}Name { get; set; }

        // 子实体完整列表（有子实体时生成）
        /// <summary>{子实体中文名}列表</summary>
        public List<{SubEntity}Vo>? {subEntities} { get; set; }

        /// <summary>创建时间</summary>
        public DateTime CreateTime { get; set; }
    }

    /// <summary>{子实体中文名}</summary>
    [GenerateShape]
    public partial class {SubEntity}Vo
    {
        /// <summary>{字段中文名}</summary>
        public string? Name { get; set; }
    }

    /// <summary>{中文名称}下拉选项</summary>
    [GenerateShape]
    public partial class OptionVo
    {
        /// <summary>值（编码）</summary>
        public string Value { get; set; } = string.Empty;

        /// <summary>名称</summary>
        public string Label { get; set; } = string.Empty;
    }

    // 关联实体下拉（按需；语义化命名，保留 Vo 后缀）
    // /// <summary>{关联实体中文名}选项</summary>
    // [GenerateShape]
    // public partial class {RefEntity}OptionVo
    // {
    //     public string Value { get; set; } = string.Empty;
    //     public string Label { get; set; } = string.Empty;
    // }
}
```

## Service（Services/{EntityName}AppService.cs）

> Service 按**聚合**保留一个（同聚合多页共享），方法按页面分组。

```csharp
using Microsoft.EntityFrameworkCore;
using Application.{Module}.{EntityName}.Dto;
using Application.{Module}.{EntityName}.Vo;
using Domain.Common;
using Domain.{Module}.Aggregates.{EntityName}Aggregate;

// ⚠️ 块作用域命名空间 + 类型别名：避免命名空间段 {EntityName} 遮蔽实体类型
namespace Application.{Module}.{EntityName}.Services
{
    using {EntityName} = Domain.{Module}.Aggregates.{EntityName}Aggregate.{EntityName};

    /// <summary>{中文名称}服务</summary>
    [Scoped]
    public class {EntityName}AppService
    {
        private readonly I{EntityName}Repository _{entityName}Repository;
        private readonly IUnitOfWork _unitOfWork;

        public {EntityName}AppService(I{EntityName}Repository {entityName}Repository, IUnitOfWork unitOfWork)
        {
            _{entityName}Repository = {entityName}Repository;
            _unitOfWork = unitOfWork;
        }

        /// <summary>分页查询</summary>
        public async Task<PageResult<{PageName}Vo.PageVo>> GetPagedAsync(
            int page, int size, string? keyword, string? {refEntity}Code)
        {
            size = Math.Min(size, 500);
            var query = _{entityName}Repository.GetQueryable();

            if (!string.IsNullOrEmpty(keyword))
                query = query.Where(x => x.Name.Contains(keyword));

            if (!string.IsNullOrEmpty({refEntity}Code))
                query = query.Where(x => x.{RefEntity}Code == {refEntity}Code);

            var total = await query.CountAsync();
            var records = await query
                .OrderBy(x => x.Sort)
                .ThenByDescending(x => x.CreateTime)
                .Skip((page - 1) * size)
                .Take(size)
                .Select(x => new {PageName}Vo.PageVo
                {
                    Id = x.Id,
                    Code = x.Code,
                    Name = x.Name,
                    {RefEntity}Code = x.{RefEntity}Code,
                    CreateTime = x.CreateTime
                })
                .ToListAsync();

            return new PageResult<{PageName}Vo.PageVo>
            {
                Records = records,
                Total = total,
                Size = size,
                Current = page
            };
        }

        /// <summary>按编码获取详情</summary>
        public async Task<{PageName}Vo.DetailVo?> GetByCodeAsync(string code)
        {
            var entity = await _{entityName}Repository.GetByCodeAsync(code);
            if (entity == null) return null;

            return new {PageName}Vo.DetailVo
            {
                Id = entity.Id,
                Code = entity.Code,
                Name = entity.Name,
                {RefEntity}Code = entity.{RefEntity}Code,
                CreateTime = entity.CreateTime
            };
        }

        /// <summary>获取下拉选项</summary>
        public async Task<List<{PageName}Vo.OptionVo>> GetOptionsAsync()
        {
            var list = await _{entityName}Repository.GetQueryable()
                .OrderBy(x => x.Sort)
                .ToListAsync();

            return list.Select(x => new {PageName}Vo.OptionVo
            {
                Value = x.Code,
                Label = x.Name ?? x.Code
            }).ToList();
        }

        // 创建/更新/删除/批量创建（导入）按 rules/code-rules.md 与实际情况生成
        // 类型引用示例：
        //   CreateAsync({PageName}Dto.SaveDto dto)
        //   BatchCreateAsync(List<{PageName}Dto.SaveDto> dtoList) → {PageName}Dto.ImportResultDto
    }
}
```

## 关键约束

| 项 | 规则 |
|----|------|
| 文件数量 | 每页 `1 Vo + 1 Dto`（无请求体 Dto 则不建 Dto） |
| 内嵌后缀 | 内嵌类保留 `Vo`/`Dto` 后缀（`PageVo`/`DetailVo`/`OptionVo`/`SaveDto`/`ImportResultDto`） |
| 引用方式 | `{PageName}Vo.PageVo`、`{PageName}Dto.SaveDto` 等 |
| Service 归属 | 按聚合一个 Service，同聚合多页共享 |
| 枚举 | 枚举字段在 Dto/Vo 中用 `string`，Service 负责 `Enum.TryParse` |
| PolyType 注解 ⭐ | 大 Vo/大 Dto 及其**所有 public 内嵌类**必须 `partial` + `[GenerateShape]`，文件级 `using PolyType;`（不用全局 Using） |
