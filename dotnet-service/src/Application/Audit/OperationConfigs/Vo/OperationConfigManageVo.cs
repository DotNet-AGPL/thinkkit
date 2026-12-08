using Riok.Mapperly.Abstractions;
using PolyType;
using EntityMetaEntity = Domain.Permission.Aggregates.EntityMetaAggregate.EntityMeta;

namespace Application.Audit.OperationConfigs.Vo;

/// <summary>操作记录配置页 - 视图对象</summary>
[GenerateShape]
public partial class OperationConfigManageVo
{
    /// <summary>可选实体信息（“添加配置”选择器；由实体元数据构建）</summary>
    [GenerateShape]
    public partial class EntityInfoVo
    {
        public string? TableName { get; set; }
        public string? EntityClass { get; set; }
        public string? EntityName { get; set; }
        public string? TableComment { get; set; }
        public string? ModuleName { get; set; }

        /// <summary>由实体元数据构建（表注释直接取实体名；模块名由实体类名派生）</summary>
        public static EntityInfoVo From(EntityMetaEntity e) => Mapper.From(e);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapProperty(nameof(EntityMetaEntity.EntityName), nameof(EntityInfoVo.TableComment))]
            [MapPropertyFromSource(nameof(EntityInfoVo.ModuleName), Use = nameof(BuildModuleName))]
            public static partial EntityInfoVo From(EntityMetaEntity e);

            private static string BuildModuleName(EntityMetaEntity e) => EntityMetaEntity.GetModuleName(e.EntityClass);
        }
        #endregion
    }

    /// <summary>表字段信息（字段列表；由实体元数据构建）</summary>
    [GenerateShape]
    public partial class FieldInfoVo
    {
        public string? ColumnName { get; set; }
        public string? FieldName { get; set; }
        public string? FieldType { get; set; }
        public bool IsPrimaryKey { get; set; }
        public bool IsLogicDelete { get; set; }
        public string? FillStrategy { get; set; }

        /// <summary>由实体元数据构建</summary>
        public static FieldInfoVo From(EntityMetaEntity e) => Mapper.From(e);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial FieldInfoVo From(EntityMetaEntity e);
        }
        #endregion
    }
}
