using PolyType;

namespace Application.Ai.Vo;

/// <summary>AI 模型通道 - 视图对象</summary>
[GenerateShape]
public partial class AiProviderVo
{
    /// <summary>通道（配置 + 运行态）</summary>
    [GenerateShape]
    public partial class ProviderVo
    {
        /// <summary>编码</summary>
        public string Code { get; set; } = string.Empty;

        /// <summary>显示名称</summary>
        public string? Name { get; set; }

        /// <summary>通道类型</summary>
        public string? SessionHeader { get; set; }

        /// <summary>端点</summary>
        public string? BaseUrl { get; set; }

        /// <summary>模型</summary>
        public string? Model { get; set; }

        /// <summary>API Key（明文，仅管理员可读）</summary>
        public string? ApiKey { get; set; }

        /// <summary>并发上限</summary>
        public int MaxConcurrency { get; set; }

        /// <summary>命中权重（1-100）</summary>
        public int HitRate { get; set; }

        /// <summary>输出 token 预算（空则用全局默认）</summary>
        public int? MaxOutputTokens { get; set; }

        /// <summary>冷却秒数（空则用全局默认）</summary>
        public int? CooldownSeconds { get; set; }

        /// <summary>额外请求头（JSON）</summary>
        public string? ExtraHeaders { get; set; }

        /// <summary>是否启用</summary>
        public bool Enabled { get; set; }

        /// <summary>备注</summary>
        public string? Remark { get; set; }

        /// <summary>创建时间</summary>
        public DateTime CreateTime { get; set; }

        // ==================== 运行态 ====================

        /// <summary>当前在途请求数</summary>
        public int Inflight { get; set; }

        /// <summary>运行态状态：OK / COOLING / INVALID / DISABLED</summary>
        public string Status { get; set; } = "OK";

        /// <summary>冷却截止时间</summary>
        public DateTime? CoolingUntil { get; set; }

        /// <summary>上次使用时间</summary>
        public DateTime? LastUsedTime { get; set; }

        /// <summary>上次失败原因</summary>
        public string? LastError { get; set; }
    }

    /// <summary>连通性测试结果</summary>
    [GenerateShape]
    public partial class TestVo
    {
        /// <summary>是否可用</summary>
        public bool Ok { get; set; }

        /// <summary>耗时（毫秒）</summary>
        public long DurationMs { get; set; }

        /// <summary>错误信息（失败或提示）</summary>
        public string? Error { get; set; }
    }
}
