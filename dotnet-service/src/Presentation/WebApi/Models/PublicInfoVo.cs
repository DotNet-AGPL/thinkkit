namespace Presentation.Models;

/// <summary>公共服务信息响应</summary>
public sealed class PublicInfoVo
{
    /// <summary>应用名称</summary>
    public string AppName { get; set; } = string.Empty;

    /// <summary>应用版本</summary>
    public string Version { get; set; } = string.Empty;

    /// <summary>运行环境</summary>
    public string Environment { get; set; } = string.Empty;
}
