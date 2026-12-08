namespace Application.Ai.Options;

/// <summary>AI 助手的固定常量（收敛散落的魔法数字）</summary>
public static class AiConstants
{
    /// <summary>对话温度</summary>
    public const float ChatTemperature = 0.2f;

    /// <summary>会话标题的输出上限（推理 token 也计入，给太小会返回空内容）</summary>
    public const int TitleMaxOutputTokens = 512;

    /// <summary>推理类通道的输出下限（低于此值思考 token 会吃满配额，正文为空）</summary>
    public const int MinOutputTokens = 256;

    /// <summary>单个通道并发上限的合理范围</summary>
    public const int MinConcurrency = 1;

    /// <summary>单个通道并发上限的合理范围</summary>
    public const int MaxConcurrency = 32;

    /// <summary>命中权重范围</summary>
    public const int MinHitRate = 1;

    /// <summary>命中权重范围</summary>
    public const int MaxHitRate = 100;

    /// <summary>默认外发 User-Agent</summary>
    public const string UserAgent = "ThinkKit/1.0";
}
