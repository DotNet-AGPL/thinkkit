using PolyType;

namespace Application.Ai.Vo;

/// <summary>AI 助手 - 视图对象</summary>
[GenerateShape]
public partial class AiChatVo
{
    /// <summary>回答</summary>
    [GenerateShape]
    public partial class AnswerVo
    {
        /// <summary>回答文本</summary>
        public string Answer { get; set; } = string.Empty;

        /// <summary>是否仍可继续提问（当前固定 true）</summary>
        public bool CanContinue { get; set; } = true;

        /// <summary>会话标识（多轮对话共用；用于历史列表与上下文恢复）</summary>
        public string? SessionId { get; set; }

        /// <summary>本次提问耗时（毫秒）</summary>
        public long DurationMs { get; set; }

        /// <summary>工具调用明细（无调用时为 null）</summary>
        public List<ToolCallVo>? ToolCalls { get; set; }
    }

    /// <summary>历史会话概要</summary>
    [GenerateShape]
    public partial class SessionVo
    {
        /// <summary>会话标识</summary>
        public string SessionId { get; set; } = string.Empty;

        /// <summary>首问（用作会话标题）</summary>
        public string? FirstQuestion { get; set; }

        /// <summary>自定义标题（为空时前端回落到首问）</summary>
        public string? Title { get; set; }

        /// <summary>是否置顶</summary>
        public bool Pinned { get; set; }

        /// <summary>最后一条提问时间</summary>
        public DateTime LastTime { get; set; }

        /// <summary>记录条数</summary>
        public int Turns { get; set; }

        /// <summary>输入 token 合计</summary>
        public long PromptTokens { get; set; }

        /// <summary>命中缓存 token 合计</summary>
        public long CachedTokens { get; set; }

        /// <summary>最后一条记录状态</summary>
        public string? Status { get; set; }
    }

    /// <summary>历史会话消息</summary>
    [GenerateShape]
    public partial class SessionMessageVo
    {
        /// <summary>角色：user / assistant</summary>
        public string Role { get; set; } = string.Empty;

        /// <summary>内容</summary>
        public string Content { get; set; } = string.Empty;

        /// <summary>时间</summary>
        public DateTime Time { get; set; }

        /// <summary>本次提问耗时（毫秒，主要用于助手消息）</summary>
        public long DurationMs { get; set; }
    }

    /// <summary>对话记录（运维列表）</summary>
    [GenerateShape]
    public partial class LogVo
    {
        /// <summary>记录 ID</summary>
        public long Id { get; set; }

        /// <summary>提问人</summary>
        public string? UserCode { get; set; }

        /// <summary>问题</summary>
        public string? Question { get; set; }

        /// <summary>状态</summary>
        public string? Status { get; set; }

        /// <summary>错误码</summary>
        public string? ErrorCode { get; set; }

        /// <summary>模型</summary>
        public string? Model { get; set; }

        /// <summary>模型通道编码</summary>
        public string? ProviderCode { get; set; }

        /// <summary>会话标识</summary>
        public string? SessionId { get; set; }

        /// <summary>输入 / 输出 / 缓存 token</summary>
        public int? PromptTokens { get; set; }

        /// <summary>输出 token</summary>
        public int? CompletionTokens { get; set; }

        /// <summary>缓存 token</summary>
        public int? CachedTokens { get; set; }

        /// <summary>耗时（毫秒）</summary>
        public long DurationMs { get; set; }

        /// <summary>首字延迟（毫秒，非流式为空）</summary>
        public long? FirstTokenMs { get; set; }

        /// <summary>时间</summary>
        public DateTime CreateTime { get; set; }
    }

    /// <summary>对话记录详情</summary>
    [GenerateShape]
    public partial class LogDetailVo
    {
        /// <summary>基本信息</summary>
        public LogVo Log { get; set; } = new();

        /// <summary>回答全文</summary>
        public string? Answer { get; set; }

        /// <summary>工具调用明细（JSON 文本）</summary>
        public string? ToolCalls { get; set; }
    }

    /// <summary>对话统计（近 N 天）</summary>
    [GenerateShape]
    public partial class LogStatsVo
    {
        /// <summary>总调用数</summary>
        public int Total { get; set; }

        /// <summary>成功数</summary>
        public int Ok { get; set; }

        /// <summary>失败数（ERROR）</summary>
        public int Error { get; set; }

        /// <summary>超时数</summary>
        public int Timeout { get; set; }

        /// <summary>达到调用上限数</summary>
        public int MaxCalls { get; set; }

        /// <summary>客户端取消数</summary>
        public int Canceled { get; set; }

        /// <summary>平均耗时（毫秒）</summary>
        public double AvgDurationMs { get; set; }

        /// <summary>平均首字延迟（毫秒，仅有流式数据的样本）</summary>
        public double AvgFirstTokenMs { get; set; }

        /// <summary>耗时中位数（毫秒）</summary>
        public double P50DurationMs { get; set; }

        /// <summary>耗时 P95（毫秒）</summary>
        public double P95DurationMs { get; set; }

        /// <summary>缓存命中率（0-1）</summary>
        public double CacheRate { get; set; }

        /// <summary>错误码分布</summary>
        public List<ErrorCodeCountVo> ErrorCodes { get; set; } = new();
    }

    /// <summary>错误码计数</summary>
    [GenerateShape]
    public partial class ErrorCodeCountVo
    {
        /// <summary>错误码</summary>
        public string Code { get; set; } = string.Empty;

        /// <summary>次数</summary>
        public int Count { get; set; }
    }

    /// <summary>AI 工具（聚合）清单项</summary>
    [GenerateShape]
    public partial class ToolVo
    {
        /// <summary>聚合名（工具参数取值）</summary>
        public string Name { get; set; } = string.Empty;

        /// <summary>中文摘要</summary>
        public string Summary { get; set; } = string.Empty;

        /// <summary>字段与过滤说明</summary>
        public string Description { get; set; } = string.Empty;
    }

    /// <summary>工具调用</summary>
    [GenerateShape]
    public partial class ToolCallVo
    {
        /// <summary>工具名</summary>
        public string Name { get; set; } = string.Empty;

        /// <summary>参数（JSON 文本）</summary>
        public string? Arguments { get; set; }
    }

    /// <summary>流式事件（SSE data 内容）</summary>
    [GenerateShape]
    public partial class StreamEventVo
    {
        /// <summary>事件类型：step（开始调用工具）/ delta（文本增量）/ done（最终答复）/ error</summary>
        public string Type { get; set; } = string.Empty;

        /// <summary>工具名（step）</summary>
        public string? Name { get; set; }

        /// <summary>工具参数（step）</summary>
        public string? Arguments { get; set; }

        /// <summary>文本增量（delta）</summary>
        public string? Text { get; set; }

        /// <summary>最终回答（done，已剥离 DSML 标记）</summary>
        public string? Answer { get; set; }

        /// <summary>工具调用明细（done）</summary>
        public List<ToolCallVo>? ToolCalls { get; set; }

        /// <summary>错误消息（error）</summary>
        public string? Message { get; set; }

        /// <summary>错误码（error）</summary>
        public string? Code { get; set; }

        /// <summary>会话标识（session / done 事件）</summary>
        public string? SessionId { get; set; }

        /// <summary>本次提问耗时（毫秒，done 事件）</summary>
        public long? DurationMs { get; set; }
    }
}
