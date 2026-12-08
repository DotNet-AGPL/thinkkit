using Riok.Mapperly.Abstractions;
using PolyType;
using PersonalFileEntity = Domain.Storage.Aggregates.PersonalFileAggregate.PersonalFile;

namespace Application.Storage.PersonalFile.Vo;

/// <summary>个人文件管理页 - 视图对象</summary>
[GenerateShape]
public partial class PersonalFileManageVo
{
    /// <summary>列表项（分页查询专用）</summary>
    [GenerateShape]
    public partial class PageVo
    {
        /// <summary>ID</summary>
        public long Id { get; set; }

        /// <summary>编码</summary>
        public string? Code { get; set; }

        /// <summary>文件（通用文件上传控件 JSON）</summary>
        public string? FileData { get; set; }

        /// <summary>备注</summary>
        public string? Remark { get; set; }

        /// <summary>创建时间</summary>
        public DateTime CreateTime { get; set; }

        public static IQueryable<PageVo> Project(IQueryable<PersonalFileEntity> query) => Mapper.Project(query);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial IQueryable<PageVo> Project(IQueryable<PersonalFileEntity> query);
        }
        #endregion
    }

    /// <summary>详情</summary>
    [GenerateShape]
    public partial class DetailVo
    {
        /// <summary>ID</summary>
        public long Id { get; set; }

        /// <summary>编码</summary>
        public string? Code { get; set; }

        /// <summary>文件（通用文件上传控件 JSON）</summary>
        public string? FileData { get; set; }

        /// <summary>备注</summary>
        public string? Remark { get; set; }

        /// <summary>创建时间</summary>
        public DateTime CreateTime { get; set; }

        public static DetailVo From(PersonalFileEntity entity) => Mapper.Map(entity);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial DetailVo Map(PersonalFileEntity entity);
        }
        #endregion
    }
}
