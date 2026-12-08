using System.Linq.Expressions;

namespace Application.Ai.Tools;

/// <summary>单字段过滤器（枚举 / 布尔等强类型条件）</summary>
public interface IFieldFilter<T>
{
    /// <summary>应用过滤</summary>
    IQueryable<T> Apply(IQueryable<T> query, string value);
}

/// <summary>枚举字段过滤（值按名称解析，大小写不敏感）</summary>
public sealed class EnumFilter<T, TEnum>(Expression<Func<T, TEnum>> selector) : IFieldFilter<T>
    where TEnum : struct, Enum
{
    /// <inheritdoc />
    public IQueryable<T> Apply(IQueryable<T> query, string value)
    {
        if (!Enum.TryParse<TEnum>(value, true, out var parsed))
            throw new QueryValidationException(
                "INVALID_ENUM_VALUE",
                $"字段值不合法：{value}",
                $"可用：{string.Join("、", Enum.GetNames<TEnum>())}");

        var body = Expression.Equal(selector.Body, Expression.Constant(parsed, typeof(TEnum)));
        return query.Where(Expression.Lambda<Func<T, bool>>(body, selector.Parameters));
    }
}

/// <summary>布尔字段过滤（true/false/1/0）</summary>
public sealed class BoolFilter<T>(Expression<Func<T, bool>> selector) : IFieldFilter<T>
{
    /// <inheritdoc />
    public IQueryable<T> Apply(IQueryable<T> query, string value)
    {
        if (!bool.TryParse(value, out var parsed))
        {
            parsed = value switch
            {
                "1" => true,
                "0" => false,
                _ => throw new QueryValidationException("INVALID_BOOL_VALUE", $"字段值不合法：{value}", "可用：true / false / 1 / 0")
            };
        }

        var body = Expression.Equal(selector.Body, Expression.Constant(parsed));
        return query.Where(Expression.Lambda<Func<T, bool>>(body, selector.Parameters));
    }
}
