using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.Ai.Aggregates.AiChatLogAggregate;

/// <summary>AI 对话记录实体</summary>
[Description("AI 对话记录实体")]
[GenerateShape]
public partial class AiChatLog : BaseEntity, ICopyable<AiChatLog>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(AiChatLog))]
    public AiChatLog() { }

    /// <summary>版本化：生成同型副本</summary>
    public AiChatLog Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial AiChatLog Copy(AiChatLog source);
    }

    /// <summary>提问人编码</summary>
    [Description("提问人编码")]
    public string? UserCode { get; set; }

    /// <summary>问题</summary>
    [Description("问题")]
    public string? Question { get; set; }

    /// <summary>回答</summary>
    [Description("回答")]
    public string? Answer { get; set; }

    /// <summary>工具调用明细（JSON）</summary>
    [Description("工具调用明细")]
    public string? ToolCalls { get; set; }

    /// <summary>模型标识</summary>
    [Description("模型标识")]
    public string? Model { get; set; }

    /// <summary>实际使用的模型通道编码</summary>
    [Description("模型通道编码")]
    public string? ProviderCode { get; set; }

    /// <summary>输入 token（多轮累加）</summary>
    [Description("输入 token（多轮累加）")]
    public int? PromptTokens { get; set; }

    /// <summary>输出 token（多轮累加）</summary>
    [Description("输出 token（多轮累加）")]
    public int? CompletionTokens { get; set; }

    /// <summary>命中前缀缓存的输入 token（含在 PromptTokens 内）</summary>
    [Description("命中缓存的输入 token")]
    public int? CachedTokens { get; set; }

    /// <summary>会话标识（同一轮对话的多条记录共用；空表示未启用会话）</summary>
    [Description("会话标识")]
    public string? SessionId { get; set; }

    /// <summary>错误码（失败/截断时的原因，如 QUERY_FAILED / TIMEOUT）</summary>
    [Description("错误码")]
    public string? ErrorCode { get; set; }

    /// <summary>首字延迟（毫秒，流式回答的首个输出出现耗时；非流式为空）</summary>
    [Description("首字延迟（毫秒）")]
    public long? FirstTokenMs { get; set; }

    /// <summary>耗时（毫秒）</summary>
    [Description("耗时（毫秒）")]
    public long DurationMs { get; set; }

    /// <summary>状态（OK / ERROR）</summary>
    [Description("状态")]
    public string? Status { get; set; }
}
