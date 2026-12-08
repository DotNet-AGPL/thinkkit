using PolyType;

namespace Application.Ai.Dto;

/// <summary>AI 助手 - DTO</summary>
[GenerateShape]
public partial class AiChatDto
{
    /// <summary>提问</summary>
    [GenerateShape]
    public partial class ChatDto
    {
        /// <summary>用户问题</summary>
        public string? Question { get; set; }

        /// <summary>会话标识（为空表示新会话，由服务端生成）</summary>
        public string? SessionId { get; set; }

        /// <summary>历史对话（无会话标识时作为兜底；服务端会裁剪并白名单校验）</summary>
        public List<HistoryTurnDto>? History { get; set; }
    }

    /// <summary>历史对话轮次</summary>
    [GenerateShape]
    public partial class HistoryTurnDto
    {
        /// <summary>角色：user / assistant（其它值会被丢弃）</summary>
        public string? Role { get; set; }

        /// <summary>内容</summary>
        public string? Content { get; set; }
    }

    /// <summary>会话置顶</summary>
    [GenerateShape]
    public partial class PinDto
    {
        /// <summary>是否置顶</summary>
        public bool Pinned { get; set; }
    }

    /// <summary>会话改名</summary>
    [GenerateShape]
    public partial class RenameDto
    {
        /// <summary>标题（空字符串表示恢复默认 = 使用首问）</summary>
        public string? Title { get; set; }
    }
}
