using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.Ai.Aggregates.AiConversationAggregate;

/// <summary>AI 会话（会话级元数据：自定义标题、归档）</summary>
[Description("AI 会话")]
[GenerateShape]
public partial class AiConversation : BaseEntity, ICopyable<AiConversation>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(AiConversation))]
    public AiConversation() { }

    /// <summary>版本化：生成同型副本</summary>
    public AiConversation Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial AiConversation Copy(AiConversation source);
    }

    /// <summary>会话标识</summary>
    [Description("会话标识")]
    public string? SessionId { get; set; }

    /// <summary>所属用户编码</summary>
    [Description("所属用户编码")]
    public string? UserCode { get; set; }

    /// <summary>自定义标题（为空时回落到首问）</summary>
    [Description("自定义标题")]
    public string? Title { get; set; }

    /// <summary>是否置顶</summary>
    [Description("是否置顶")]
    public bool Pinned { get; set; }

    /// <summary>上下文记忆：上一轮查询生效的条件（JSON，用于跨多轮保持筛选条件）</summary>
    [Description("上下文记忆")]
    public string? Context { get; set; }
}