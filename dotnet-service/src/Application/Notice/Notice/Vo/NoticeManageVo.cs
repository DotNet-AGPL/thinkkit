using Riok.Mapperly.Abstractions;
using PolyType;
using NoticeEntity = Domain.Notice.Aggregates.NoticeAggregate.Notice;

namespace Application.Notice.Notice.Vo;

/// <summary>系统公告管理页 - 视图对象</summary>
[GenerateShape]
public partial class NoticeManageVo
{
    /// <summary>列表项（分页查询专用）</summary>
    [GenerateShape]
    public partial class PageVo
    {
        /// <summary>ID</summary>
        public long Id { get; set; }

        /// <summary>编码</summary>
        public string? Code { get; set; }

        /// <summary>标题</summary>
        public string? Title { get; set; }

        /// <summary>公告类型</summary>
        public string? NoticeType { get; set; }

        /// <summary>级别</summary>
        public string? Level { get; set; }

        /// <summary>是否置顶</summary>
        public bool IsTop { get; set; }

        /// <summary>排序</summary>
        public int Sort { get; set; }

        /// <summary>是否启用</summary>
        public bool Status { get; set; }

        /// <summary>发布时间</summary>
        public DateTime? PublishTime { get; set; }

        /// <summary>过期时间</summary>
        public DateTime? ExpireTime { get; set; }

        /// <summary>创建时间</summary>
        public DateTime CreateTime { get; set; }

        public static IQueryable<PageVo> Project(IQueryable<NoticeEntity> query) => Mapper.Project(query);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial IQueryable<PageVo> Project(IQueryable<NoticeEntity> query);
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

        /// <summary>标题</summary>
        public string? Title { get; set; }

        /// <summary>正文</summary>
        public string? Content { get; set; }

        /// <summary>公告类型</summary>
        public string? NoticeType { get; set; }

        /// <summary>级别</summary>
        public string? Level { get; set; }

        /// <summary>是否置顶</summary>
        public bool IsTop { get; set; }

        /// <summary>排序</summary>
        public int Sort { get; set; }

        /// <summary>是否启用</summary>
        public bool Status { get; set; }

        /// <summary>发布时间</summary>
        public DateTime? PublishTime { get; set; }

        /// <summary>过期时间</summary>
        public DateTime? ExpireTime { get; set; }

        /// <summary>创建时间</summary>
        public DateTime CreateTime { get; set; }

        public static DetailVo From(NoticeEntity entity) => Mapper.Map(entity);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial DetailVo Map(NoticeEntity entity);
        }
        #endregion
    }
}
