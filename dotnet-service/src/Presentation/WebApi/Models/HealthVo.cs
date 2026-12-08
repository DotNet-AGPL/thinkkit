using PolyType;

namespace Presentation.Models;

/// <summary>健康检查响应</summary>
[GenerateShape]
public partial class HealthVo
{
    /// <summary>状态（固定 ok）</summary>
    public string Status { get; set; } = string.Empty;
}
