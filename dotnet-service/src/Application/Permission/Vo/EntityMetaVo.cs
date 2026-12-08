using Domain.Permission.Aggregates.EntityMetaAggregate;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Application.Permission.Vo;

/// <summary>实体元数据视图对象（对应前端 EntityMeta）</summary>
[GenerateShape]
public partial class EntityMetaVo
{
    public long Id { get; set; }
    public string? EntityClass { get; set; }
    public string? EntityName { get; set; }
    public string? EntityDesc { get; set; }
    public string? TableName { get; set; }
    public string? ColumnName { get; set; }
    public string? ColumnComment { get; set; }
    public string? FieldName { get; set; }
    public string? FieldType { get; set; }
    public bool IsPrimaryKey { get; set; }
    public bool IsLogicDelete { get; set; }
    public string? FillStrategy { get; set; }
    public DateTime CreateTime { get; set; }
    public DateTime UpdateTime { get; set; }
    public string? CreateByCode { get; set; }
    public string? UpdateByCode { get; set; }

    public static EntityMetaVo From(EntityMeta m) => Mapper.Map(m);

    #region Mapper 内嵌封装（私有，外部感知不到）
    [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
    private static partial class Mapper
    {
        [MapProperty(nameof(EntityMeta.FieldDesc), nameof(EntityMetaVo.ColumnComment))]
        public static partial EntityMetaVo Map(EntityMeta m);
    }
    #endregion
}
