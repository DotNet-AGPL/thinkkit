using Riok.Mapperly.Abstractions;
using PolyType;
using NoticeEntity = Domain.Notice.Aggregates.NoticeAggregate.Notice;

namespace Application.Notice.Notice.Dto;

/// <summary>系统公告管理页 - DTO</summary>
[GenerateShape]
public partial class NoticeManageDto
{
    /// <summary>保存（创建/更新共用）</summary>
    [GenerateShape]
    public partial class SaveDto
    {
        /// <summary>编码（更新时用于定位）</summary>
        public string? Code { get; set; }

        /// <summary>标题</summary>
        public string? Title { get; set; }

        /// <summary>正文</summary>
        public string? Content { get; set; }

        /// <summary>公告类型</summary>
        public string? NoticeType { get; set; }

        /// <summary>级别</summary>
        public string? Level { get; set; }

        /// <summary>是否置顶</summary>
        public bool? IsTop { get; set; }

        /// <summary>排序</summary>
        public int? Sort { get; set; }

        /// <summary>是否启用</summary>
        public bool? Status { get; set; }

        /// <summary>发布时间</summary>
        public DateTime? PublishTime { get; set; }

        /// <summary>过期时间</summary>
        public DateTime? ExpireTime { get; set; }

        /// <summary>创建实体（Code 由调用方生成；枚举/可空/缺省字段在此做转换与默认值）</summary>
        public NoticeEntity ToEntity(string code)
        {
            var entity = Mapper.Create(this);
            entity.Code = code;
            entity.Title = Title ?? string.Empty;
            entity.NoticeType = NoticeEntity.ParseType(NoticeType);
            entity.Level = NoticeEntity.ParseLevel(Level);
            entity.IsTop = IsTop ?? false;
            entity.Sort = Sort ?? 0;
            entity.Status = Status ?? true;
            return entity;
        }

        /// <summary>应用到实体（保持既有 Code 不变；枚举/可空/缺省字段在此做转换与默认值）</summary>
        public void ApplyTo(NoticeEntity entity)
        {
            Mapper.Apply(this, entity);
            entity.Title = Title ?? string.Empty;
            entity.NoticeType = NoticeEntity.ParseType(NoticeType);
            entity.Level = NoticeEntity.ParseLevel(Level);
            entity.IsTop = IsTop ?? false;
            entity.Sort = Sort ?? 0;
            entity.Status = Status ?? true;
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
        private static partial class Mapper
        {
            [MapperIgnoreSource(nameof(SaveDto.Code))]
            [MapperIgnoreSource(nameof(SaveDto.Title))]
            [MapperIgnoreSource(nameof(SaveDto.NoticeType))]
            [MapperIgnoreSource(nameof(SaveDto.Level))]
            [MapperIgnoreSource(nameof(SaveDto.IsTop))]
            [MapperIgnoreSource(nameof(SaveDto.Sort))]
            [MapperIgnoreSource(nameof(SaveDto.Status))]
            public static partial NoticeEntity Create(SaveDto dto);

            [MapperIgnoreSource(nameof(SaveDto.Code))]
            [MapperIgnoreSource(nameof(SaveDto.Title))]
            [MapperIgnoreSource(nameof(SaveDto.NoticeType))]
            [MapperIgnoreSource(nameof(SaveDto.Level))]
            [MapperIgnoreSource(nameof(SaveDto.IsTop))]
            [MapperIgnoreSource(nameof(SaveDto.Sort))]
            [MapperIgnoreSource(nameof(SaveDto.Status))]
            public static partial void Apply(SaveDto dto, NoticeEntity entity);
        }
        #endregion
    }
}
