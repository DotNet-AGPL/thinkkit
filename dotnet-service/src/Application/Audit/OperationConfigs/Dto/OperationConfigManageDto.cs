using Domain.Audit.Aggregates.OperationConfigAggregate;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Application.Audit.OperationConfigs.Dto;

/// <summary>操作记录配置页 - DTO</summary>
[GenerateShape]
public partial class OperationConfigManageDto
{
    /// <summary>操作配置（列表/详情输出 + 创建/更新入参）</summary>
    [GenerateShape]
    public partial class ConfigDto
    {
        /// <summary>配置ID</summary>
        public long Id { get; set; }

        /// <summary>配置编码（稳定标识，更新/删除按它定位）</summary>
        public string? Code { get; set; }

        /// <summary>表名</summary>
        public string? TableName { get; set; }

        /// <summary>表注释</summary>
        public string? TableComment { get; set; }

        /// <summary>实体类名</summary>
        public string? EntityClass { get; set; }

        /// <summary>是否启用拦截</summary>
        public bool InterceptEnabled { get; set; }

        /// <summary>拦截操作</summary>
        public string? InterceptOperations { get; set; }

        /// <summary>主键列名</summary>
        public string? PkColumn { get; set; }

        /// <summary>主键类型</summary>
        public string? PkType { get; set; }

        /// <summary>业务键列名</summary>
        public string? BizKeyColumn { get; set; }

        /// <summary>业务键名称</summary>
        public string? BizKeyName { get; set; }

        /// <summary>忽略列</summary>
        public string? IgnoreColumns { get; set; }

        /// <summary>敏感列</summary>
        public string? SensitiveColumns { get; set; }

        /// <summary>扩展配置</summary>
        public string? ExtConfig { get; set; }

        /// <summary>表排序</summary>
        public int TableSort { get; set; }

        /// <summary>创建时间</summary>
        public DateTime CreateTime { get; set; }

        /// <summary>更新时间</summary>
        public DateTime UpdateTime { get; set; }

        public static ConfigDto From(OperationConfig c) => Mapper.Map(c);

        public void ApplyTo(OperationConfig config) => Mapper.Apply(this, config);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial ConfigDto Map(OperationConfig c);

            [MapperRequiredMapping(RequiredMappingStrategy.Source)]
            [MapProperty(nameof(ConfigDto.TableName), nameof(OperationConfig.TableName), Use = nameof(NullToEmpty))]
            [MapperIgnoreSource(nameof(ConfigDto.Id))]
            [MapperIgnoreSource(nameof(ConfigDto.Code))]
            [MapperIgnoreSource(nameof(ConfigDto.CreateTime))]
            [MapperIgnoreSource(nameof(ConfigDto.UpdateTime))]
            public static partial void Apply(ConfigDto dto, OperationConfig config);

            private static string NullToEmpty(string? value) => value ?? string.Empty;
        }
        #endregion
    }
}
