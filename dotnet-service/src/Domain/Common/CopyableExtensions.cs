namespace Domain.Common;

/// <summary>实体复制扩展</summary>
public static class CopyableExtensions
{
    /// <summary>
    /// 复制为“新记录”：克隆后<b>立即换新 <c>Uid</c></b>（不留空态，避免唯一索引冲突/非法身份），
    /// <c>Code</c> 清空由仓储新增时按实体规则生成；业务字段原样复制。
    /// </summary>
    public static T CopyAsNew<T>(this T source) where T : class, IBaseEntity, ICopyable<T>
    {
        var copy = source.Copy();
        copy.Uid = Guid.NewGuid();
        copy.Code = string.Empty;
        return copy;
    }
}
