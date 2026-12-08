using Riok.Mapperly.Abstractions;
using PolyType;
using NoticeEntity = Domain.Notice.Aggregates.NoticeAggregate.Notice;

namespace Application.Notice.Notice.Vo;

/// <summary>系统公告门户页 - 视图对象</summary>
[GenerateShape]
public partial class NoticePortalVo
{
    /// <summary>ID</summary>
    public long Id { get; set; }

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

    /// <summary>发布时间</summary>
    public DateTime? PublishTime { get; set; }

    public static IQueryable<NoticePortalVo> Project(IQueryable<NoticeEntity> query) => Mapper.Project(query);

    #region Mapper 内嵌封装（私有，外部感知不到）
    [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
    private static partial class Mapper
    {
        public static partial IQueryable<NoticePortalVo> Project(IQueryable<NoticeEntity> query);
    }
    #endregion
}
