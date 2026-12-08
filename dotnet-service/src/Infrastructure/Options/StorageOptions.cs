namespace Infrastructure.Options;

/// <summary>文件存储配置选项</summary>
public class StorageOptions
{
    /// <summary>配置节名称</summary>
    public const string SectionName = "Storage";

    /// <summary>文件存储根目录（相对启动目录或绝对路径），默认 ./app_data/files</summary>
    public string BasePath { get; set; } = "./app_data/files";

    /// <summary>解析为绝对路径：相对路径基于启动目录（AppContext.BaseDirectory），绝对路径原样返回</summary>
    public string ResolveBasePath()
    {
        if (string.IsNullOrWhiteSpace(BasePath))
            return Path.Combine(AppContext.BaseDirectory, "wwwroot", "files");

        return Path.IsPathRooted(BasePath)
            ? BasePath
            : Path.Combine(AppContext.BaseDirectory, BasePath);
    }
}