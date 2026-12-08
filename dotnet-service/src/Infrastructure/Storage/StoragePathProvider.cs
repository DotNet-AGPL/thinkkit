using Microsoft.Extensions.Options;
using Domain.Common;
using Infrastructure.Options;

namespace Infrastructure.Storage;

/// <summary>文件存储路径提供者（读取 StorageOptions，实现应用层端口）</summary>
[Singleton(typeof(IStoragePathProvider))]
public class StoragePathProvider : IStoragePathProvider
{
    public StoragePathProvider(IOptions<StorageOptions> options)
    {
        BasePath = options.Value.ResolveBasePath();
    }

    /// <inheritdoc />
    public string BasePath { get; }
}
