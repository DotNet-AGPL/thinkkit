using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.Ai.Aggregates.AiProviderAggregate;

/// <summary>
/// AI 模型配置（由系统管理员维护的第三方模型通道）。
/// <para>只存配置，不存运行态（在途数、冷却、上次失败等由进程内 <c>AiProviderPool</c> 维护）。</para>
/// </summary>
[Description("AI 模型配置")]
[GenerateShape]
public partial class AiProvider : BaseEntity, ICopyable<AiProvider>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(AiProvider))]
    public AiProvider() { }

    /// <summary>版本化：生成同型副本</summary>
    public AiProvider Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial AiProvider Copy(AiProvider source);
    }

    /// <summary>显示名称（如“DeepSeek 官方”）</summary>
    [Description("显示名称")]
    public string? Name { get; set; }

    /// <summary>动态会话头名称（空 = 不发送；值由系统按当前会话自动填充，如 x-opencode-session）</summary>
    [Description("会话头名称")]
    public string? SessionHeader { get; set; }

    /// <summary>OpenAI 兼容端点</summary>
    [Description("端点")]
    public string? BaseUrl { get; set; }

    /// <summary>模型标识</summary>
    [Description("模型标识")]
    public string? Model { get; set; }

    /// <summary>API Key（明文；仅管理员可读，接口不回显掩码）</summary>
    [Description("API Key")]
    public string? ApiKey { get; set; }

    /// <summary>该通道允许的并发数（个人版网关通常为 1）</summary>
    [Description("并发上限")]
    public int MaxConcurrency { get; set; } = 1;

    /// <summary>命中权重（1-100）：有空位的通道里按权重加权随机</summary>
    [Description("命中权重")]
    public int HitRate { get; set; } = 50;

    /// <summary>输出 token 预算（为空则用全局默认）</summary>
    [Description("输出 token 预算")]
    public int? MaxOutputTokens { get; set; }

    /// <summary>429 冷却秒数（为空则用全局默认）</summary>
    [Description("冷却秒数")]
    public int? CooldownSeconds { get; set; }

    /// <summary>额外请求头（JSON 对象，如 {"x-foo":"bar"}）</summary>
    [Description("额外请求头")]
    public string? ExtraHeaders { get; set; }

    /// <summary>是否启用（停用后不再参与调度）</summary>
    [Description("是否启用")]
    public bool Enabled { get; set; } = true;

    /// <summary>编码：PRV + 时间戳序号</summary>
    public override string GenerateCode() => "PRV" + base.GenerateCode();
}
