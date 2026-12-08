namespace Application.Ai.Caching;

/// <summary>
/// AI 模型配置的只读快照（进程内缓存的元素）。
/// <para>不可变：拿到即可安全使用，不受后续缓存刷新影响。</para>
/// </summary>
public sealed record AiProviderSnapshot
{
    /// <summary>编码</summary>
    public required string Code { get; init; }

    /// <summary>显示名称</summary>
    public string? Name { get; init; }

    /// <summary>动态会话头名称（空 = 不发送；值取当前会话 ID）</summary>
    public string? SessionHeader { get; init; }

    /// <summary>OpenAI 兼容端点</summary>
    public string? BaseUrl { get; init; }

    /// <summary>模型标识</summary>
    public string? Model { get; init; }

    /// <summary>API Key</summary>
    public string? ApiKey { get; init; }

    /// <summary>并发上限</summary>
    public int MaxConcurrency { get; init; } = 1;

    /// <summary>命中权重（1-100）</summary>
    public int HitRate { get; init; } = 50;

    /// <summary>输出 token 预算（空则用全局默认）</summary>
    public int? MaxOutputTokens { get; init; }

    /// <summary>429 冷却秒数（空则用全局默认）</summary>
    public int? CooldownSeconds { get; init; }

    /// <summary>额外请求头（JSON 对象）</summary>
    public string? ExtraHeaders { get; init; }

    /// <summary>是否启用</summary>
    public bool Enabled { get; init; }

    /// <summary>是否具备调用条件（端点/模型/Key 都不为空）</summary>
    public bool IsReady =>
        !string.IsNullOrWhiteSpace(BaseUrl)
        && !string.IsNullOrWhiteSpace(Model)
        && !string.IsNullOrWhiteSpace(ApiKey);
}
