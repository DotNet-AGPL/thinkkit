using System.Linq.Expressions;
using Application.Ai.Tools;
using Domain.Notice.Aggregates.NoticeAggregate;
using NoticeEntity = Domain.Notice.Aggregates.NoticeAggregate.Notice;

namespace Application.Ai.Tools.Descriptors;

/// <summary>公告</summary>
public sealed class NoticeQuery(INoticeRepository repository) : AggregateQueryBase<NoticeEntity>
{
    public override string Name => "notice";

    public override string Description =>
        "查询公告。字段：code/title/content/noticeType/level/isTop/status/publishTime/expireTime/createTime。" +
        "过滤：title（~前缀模糊）、code，publishTime/expireTime（From/To 后缀），noticeType/level（枚举）、isTop/status（布尔）。";

    protected override IQueryable<NoticeEntity> Source() => repository.GetQueryable();

    protected override IReadOnlyDictionary<string, Func<NoticeEntity, object?>> Projectors { get; } =
        new Dictionary<string, Func<NoticeEntity, object?>>(StringComparer.OrdinalIgnoreCase)
        {
            ["code"] = x => x.Code,
            ["title"] = x => x.Title,
            ["content"] = x => x.Content,
            ["noticeType"] = x => x.NoticeType.ToString(),
            ["level"] = x => x.Level.ToString(),
            ["isTop"] = x => x.IsTop,
            ["status"] = x => x.Status,
            ["publishTime"] = x => x.PublishTime,
            ["expireTime"] = x => x.ExpireTime,
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<NoticeEntity, string?>>> TextFilters { get; } =
        new Dictionary<string, Expression<Func<NoticeEntity, string?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["code"] = x => x.Code,
            ["title"] = x => x.Title
        };

    protected override IReadOnlyDictionary<string, Expression<Func<NoticeEntity, DateTime?>>> DateFilters { get; } =
        new Dictionary<string, Expression<Func<NoticeEntity, DateTime?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["publishTime"] = x => x.PublishTime,
            ["expireTime"] = x => x.ExpireTime,
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<NoticeEntity, int?>>> NumberFilters { get; } =
        new Dictionary<string, Expression<Func<NoticeEntity, int?>>>(StringComparer.OrdinalIgnoreCase);

    protected override IReadOnlyDictionary<string, IFieldFilter<NoticeEntity>> FieldFilters { get; } =
        new Dictionary<string, IFieldFilter<NoticeEntity>>(StringComparer.OrdinalIgnoreCase)
        {
            ["noticeType"] = new EnumFilter<NoticeEntity, NoticeEntity.NoticeTypeEnum>(x => x.NoticeType),
            ["level"] = new EnumFilter<NoticeEntity, NoticeEntity.LevelEnum>(x => x.Level),
            ["isTop"] = new BoolFilter<NoticeEntity>(x => x.IsTop),
            ["status"] = new BoolFilter<NoticeEntity>(x => x.Status)
        };

    protected override string[] DefaultFields { get; } = ["code", "title", "noticeType", "publishTime"];
}
