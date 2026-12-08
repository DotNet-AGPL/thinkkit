namespace Application.Ai.Tools;

/// <summary>
/// 聚合查询的参数校验失败——属于**预期内**错误，消息与提示可以回显给模型让它自我纠正。
/// <para>与系统故障（EF 翻译失败、数据库异常）区分开：后者只记日志并回通用提示，
/// 避免把内部细节当"参数错误"喂给模型，也避免真故障被静默吞掉。</para>
/// </summary>
public sealed class QueryValidationException(string code, string message, string? hint = null)
    : InvalidOperationException(message)
{
    /// <summary>错误码（模型据此判断如何纠正，如 UNKNOWN_FILTER / NEEDS_FILTERS）</summary>
    public string Code { get; } = code;

    /// <summary>补充提示（可用字段清单等）</summary>
    public string? Hint { get; } = hint;
}
