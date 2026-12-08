namespace Application.Ai.Options;

/// <summary>
/// AI 助手行为参数（连接信息由 <c>sys_ai_provider</c> 维护，不再放在配置里）。
/// </summary>
public sealed class AiOptions
{
    /// <summary>配置节点名</summary>
    public const string SectionName = "Ai";

    /// <summary>总开关（关闭时不注册端点与工具；紧急关停用）</summary>
    public bool Enabled { get; set; }

    /// <summary>单次请求超时（秒；排队等待不计时）</summary>
    public int TimeoutSeconds { get; set; } = 120;

    /// <summary>单次提问最多工具调用次数（按调用累计，不是轮数）</summary>
    public int MaxToolCalls { get; set; } = 6;

    /// <summary>单次查询最大行数</summary>
    public int MaxRows { get; set; } = 50;

    /// <summary>输出 token 预算默认值（通道可覆盖）</summary>
    public int MaxOutputTokens { get; set; } = 2048;

    /// <summary>429 冷却秒数默认值（通道可覆盖）</summary>
    public int CooldownSeconds { get; set; } = 60;

    /// <summary>随请求回放的历史轮数（一问一答算一轮）</summary>
    public int HistoryTurns { get; set; } = 6;

    /// <summary>历史内容总字数上限（超出从最早开始丢弃）</summary>
    public int HistoryMaxChars { get; set; } = 6000;

    /// <summary>单条历史消息字数上限（超出截断）</summary>
    public int HistoryMessageMaxChars { get; set; } = 2000;
}
