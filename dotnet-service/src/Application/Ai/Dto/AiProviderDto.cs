using PolyType;

namespace Application.Ai.Dto;

/// <summary>AI 模型通道 - 入参</summary>
[GenerateShape]
public partial class AiProviderDto
{
    /// <summary>新增 / 编辑</summary>
    [GenerateShape]
    public partial class SaveDto
    {
        /// <summary>显示名称</summary>
        public string? Name { get; set; }

        /// <summary>通道类型：opencode-go / deepseek / generic</summary>
        public string? SessionHeader { get; set; }

        /// <summary>OpenAI 兼容端点</summary>
        public string? BaseUrl { get; set; }

        /// <summary>模型标识</summary>
        public string? Model { get; set; }

        /// <summary>API Key</summary>
        public string? ApiKey { get; set; }

        /// <summary>并发上限</summary>
        public int MaxConcurrency { get; set; } = 1;

        /// <summary>命中权重（1-100）</summary>
        public int HitRate { get; set; } = 50;

        /// <summary>输出 token 预算（空则用全局默认）</summary>
        public int? MaxOutputTokens { get; set; }

        /// <summary>冷却秒数（空则用全局默认）</summary>
        public int? CooldownSeconds { get; set; }

        /// <summary>额外请求头（JSON 对象）</summary>
        public string? ExtraHeaders { get; set; }

        /// <summary>是否启用</summary>
        public bool Enabled { get; set; } = true;

        /// <summary>备注</summary>
        public string? Remark { get; set; }
    }

    /// <summary>启停</summary>
    [GenerateShape]
    public partial class ToggleDto
    {
        /// <summary>是否启用</summary>
        public bool Enabled { get; set; }
    }
}
