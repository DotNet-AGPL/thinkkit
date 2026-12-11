# Data 层模板（EntityConfiguration + Repository 实现）

> 生成 EF Core 实体配置和仓储实现。
> 实体配置通过 `builder.ApplyConfigurationsFromAssembly` 自动注册（`AppDbContext.cs`），**无需手动添加 DbSet**。
> 仓储实现通过 `[Scoped(typeof(IXxxRepository))]` 自动注册（AutoWire 源生成器）。
> **业务标识使用 `code`**；不生成 UNIQUE 索引（编码不做限制）。命名空间不使用 `ThinkKit` 前缀。

## 文件位置

```
src/Infrastructure/Persistence/
├── EntityConfigurations/{Module}/{EntityName}Configuration.cs
├── EntityConfigurations/{Module}/{SubEntity}Configuration.cs   # 子实体
└── Repositories/{Module}/{EntityName}Repository.cs
```

## 实体配置（EntityConfigurations/{Module}/{EntityName}Configuration.cs）

> ⚠️ 表名、列名必须与生成的 SQL 基线脚本（`dotnet-service/sql/V*__create_*.sql`，手工执行）完全一致。

```csharp
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.{Module}.Aggregates.{EntityName}Aggregate;

namespace Infrastructure.Persistence.EntityConfigurations.{Module};

/// <summary>{中文名称}实体配置</summary>
public class {EntityName}Configuration : IEntityTypeConfiguration<{EntityName}>
{
    public void Configure(EntityTypeBuilder<{EntityName}> builder)
    {
        builder.ToTable("{table_name}");

        // 业务字段
        builder.Property(x => x.Name).HasColumnName("name").HasMaxLength(200);
        builder.Property(x => x.Sort).HasColumnName("sort");
        // 关联字段
        builder.Property(x => x.{RefEntity}Code).HasColumnName("{ref_entity}_code").HasMaxLength(64);

        // BaseEntity 标准字段
        builder.Property(x => x.Code).HasColumnName("code").HasMaxLength(50);
        builder.Property(x => x.CreateTime).HasColumnName("create_time");
        builder.Property(x => x.UpdateTime).HasColumnName("update_time");
        builder.Property(x => x.Deleted).HasColumnName("deleted");
        builder.Property(x => x.CreateByCode).HasColumnName("create_by_code").HasMaxLength(50);
        builder.Property(x => x.UpdateByCode).HasColumnName("update_by_code").HasMaxLength(50);
        builder.Property(x => x.Remark).HasColumnName("remark").HasMaxLength(500);

        // 索引（不生成 UNIQUE，与 SQL 脚本一致）
        builder.HasIndex(x => x.Code);
        builder.HasIndex(x => x.{RefEntity}Code);
    }
}
```

## 仓储实现（Repositories/{Module}/{EntityName}Repository.cs）

```csharp
using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.{Module}.Aggregates.{EntityName}Aggregate;

namespace Infrastructure.Persistence.Repositories.{Module};

/// <summary>{中文名称}仓库实现</summary>
[Scoped(typeof(I{EntityName}Repository))]
public class {EntityName}Repository : RepositoryBase<{EntityName}>, I{EntityName}Repository
{
    public {EntityName}Repository(AppDbContext dbContext) : base(dbContext)
    {
    }

    private DbSet<{SubEntity}> {SubEntity}s => _dbContext.Set<{SubEntity}>();

    public async Task<{EntityName}?> GetByCodeAsync(string code)
    {
        return await Entities.FirstOrDefaultAsync(x => x.Code == code);
    }

    public async Task<List<{EntityName}>> GetByCodesAsync(List<string> codes)
    {
        if (codes == null || codes.Count == 0)
            return new List<{EntityName}>();
        return await Entities.Where(x => codes.Contains(x.Code)).ToListAsync();
    }

    public async Task<bool> ExistsByNameAsync(string name, string? excludeCode = null)
    {
        return await Entities.AnyAsync(x => x.Name == name && (excludeCode == null || x.Code != excludeCode));
    }

    public async Task<bool> ExistsByCodeAsync(string code, string? excludeCode = null)
    {
        return await Entities.AnyAsync(x => x.Code == code && (excludeCode == null || x.Code != excludeCode));
    }

    // 关联字段查询（有关联字段时生成）
    public async Task<List<{EntityName}>> GetBy{RefEntity}CodeAsync(string {refEntity}Code)
    {
        return await Entities.Where(x => x.{RefEntity}Code == {refEntity}Code).ToListAsync();
    }

    // ========== 子实体实现（有子实体时生成） ==========

    public async Task<List<{SubEntity}>> Get{SubEntity}sAsync(string {parent}Code)
    {
        return await {SubEntity}s.Current()
            .Where(x => x.{Parent}Code == {parent}Code)
            .ToListAsync();
    }

    public void Add{SubEntity}({SubEntity} entity) => AddVersioned(entity);

    public void Update{SubEntity}({SubEntity} old, {SubEntity} updated) => UpdateVersioned(old, updated);

    public void Delete{SubEntity}({SubEntity} entity) => DeleteVersioned(entity);
}
```

## 占位符说明

| 占位符 | 说明 | 示例 |
|--------|------|------|
| {Module} | 模块名（PascalCase） | Customer |
| {EntityName} | 实体名（PascalCase） | Customer |
| {table_name} | 主表名 | customer |
| {ref_entity} | 关联字段列名（snake_case） | dept_code |
| {refEntity} | 关联实体名（camelCase） | customer |
| {RefEntity} | 关联实体名（PascalCase） | Customer |
| {SubEntity} | 子实体名（PascalCase） | CustomerContact |
| {parent} | 主实体名（camelCase） | customer |
| {Parent} | 主实体名（PascalCase） | Customer |

> ⚠️ `RepositoryBase<T>` 提供 `GetByIdAsync / GetPagedAsync / GetQueryable / Add / Update / Delete`（软删除），接口中无需重复声明这些基类方法。
