namespace Domain.Common;

/// <summary>枚举解析（大小写不敏感）——全系统唯一实现</summary>
public static class EnumParseExtensions
{
    /// <summary>
    /// 解析枚举；空值或无法解析时返回 <c>null</c>（= 未指定）：
    /// 筛选条件语义为"不筛选"，部分更新语义为"保留原值"；需要缺省值时由调用方 <c>?? 缺省</c>。
    /// </summary>
    public static TEnum? ParseOrNull<TEnum>(this string? value)
        where TEnum : struct, Enum
        => Enum.TryParse<TEnum>(value, true, out var result) ? result : null;
}
