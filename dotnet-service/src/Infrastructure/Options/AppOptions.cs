namespace Infrastructure.Options;

/// <summary>应用级配置选项（App 节）</summary>
public class AppOptions
{
    /// <summary>配置节名称</summary>
    public const string SectionName = "App";

    /// <summary>多级部署路径前缀</summary>
    public string PathBase { get; set; } = string.Empty;
}
