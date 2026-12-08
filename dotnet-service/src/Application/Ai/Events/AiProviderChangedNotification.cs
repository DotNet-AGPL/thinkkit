using Mediator;

namespace Application.Ai.Events;

/// <summary>AI 模型配置变更（提交事务之后发布，由处理器刷新静态缓存）</summary>
/// <param name="Code">变更的配置编码（手动刷新时可传空）</param>
/// <param name="Action">变更类型</param>
public sealed record AiProviderChangedNotification(string Code, AiProviderChangeAction Action) : INotification;

/// <summary>配置变更类型</summary>
public enum AiProviderChangeAction
{
    /// <summary>新增</summary>
    Created,

    /// <summary>编辑 / 启停</summary>
    Updated,

    /// <summary>删除</summary>
    Removed,

    /// <summary>手动刷新缓存</summary>
    ReloadRequested
}
