namespace Domain.Common;

/// <summary>文件存储路径端口（由基础设施实现，供应用/领域内层依赖此抽象）</summary>
public interface IStoragePathProvider
{
    /// <summary>存储根目录（绝对路径）</summary>
    string BasePath { get; }
}
