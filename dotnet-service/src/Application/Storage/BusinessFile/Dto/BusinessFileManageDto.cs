using Riok.Mapperly.Abstractions;
using PolyType;
using BusinessFileEntity = Domain.Storage.Aggregates.BusinessFileAggregate.BusinessFile;

namespace Application.Storage.BusinessFile.Dto;

/// <summary>业务文件管理页 - DTO</summary>
[GenerateShape]
public partial class BusinessFileManageDto
{
    /// <summary>保存（创建/更新共用）</summary>
    [GenerateShape]
    public partial class SaveDto
    {
        /// <summary>编码（更新时用于定位）</summary>
        public string? Code { get; set; }

        /// <summary>文件（通用文件上传控件 JSON）</summary>
        public string? FileData { get; set; }

        /// <summary>备注</summary>
        public string? Remark { get; set; }

        /// <summary>创建实体（Code 由调用方生成）</summary>
        public BusinessFileEntity ToEntity(string code)
        {
            var entity = Mapper.Create(this);
            entity.Code = code;
            return entity;
        }

        /// <summary>应用到实体（保持既有 Code 不变）</summary>
        public void ApplyTo(BusinessFileEntity entity) => Mapper.Apply(this, entity);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
        private static partial class Mapper
        {
            [MapperIgnoreSource(nameof(SaveDto.Code))]
            public static partial BusinessFileEntity Create(SaveDto dto);

            [MapperIgnoreSource(nameof(SaveDto.Code))]
            public static partial void Apply(SaveDto dto, BusinessFileEntity entity);
        }
        #endregion
    }
}
