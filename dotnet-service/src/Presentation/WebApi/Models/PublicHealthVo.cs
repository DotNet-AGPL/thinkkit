namespace Presentation.Models;

/// <summary>公共健康检查响应</summary>
public sealed class PublicHealthVo
{
    /// <summary>状态（固定 ok）</summary>
    public string Status { get; set; } = string.Empty;

    /// <summary>服务器时间</summary>
    public DateTime Timestamp { get; set; }
}
