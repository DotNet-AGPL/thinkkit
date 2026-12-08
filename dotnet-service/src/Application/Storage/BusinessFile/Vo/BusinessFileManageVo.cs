using Riok.Mapperly.Abstractions;
using PolyType;
using BusinessFileEntity = Domain.Storage.Aggregates.BusinessFileAggregate.BusinessFile;

namespace Application.Storage.BusinessFile.Vo;

/// <summary>业务文件管理页 - 视图对象</summary>
[GenerateShape]
public partial class BusinessFileManageVo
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

        public static IQueryable<PageVo> Project(IQueryable<BusinessFileEntity> query) => Mapper.Project(query);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial IQueryable<PageVo> Project(IQueryable<BusinessFileEntity> query);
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

        public static DetailVo From(BusinessFileEntity entity) => Mapper.Map(entity);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial DetailVo Map(BusinessFileEntity entity);
        }
        #endregion
    }
}
