using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Storage.Aggregates.SysFileAggregate;

/// <summary>文件实体 - 聚合根</summary>
[Description("文件实体 - 聚合根")]
[GenerateShape]
public partial class SysFile : BaseEntity, ICopyable<SysFile>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(SysFile))]
    public SysFile() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public SysFile Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial SysFile Copy(SysFile source);
    }

    /// <summary>文件名称</summary>
    [Description("文件名称")]
    public string FileName { get; set; } = string.Empty;

    /// <summary>原始文件名</summary>
    [Description("原始文件名")]
    public string OriginalFileName { get; set; } = string.Empty;

    /// <summary>文件路径</summary>
    [Description("文件路径")]
    public string FilePath { get; set; } = string.Empty;

    /// <summary>文件大小（字节）</summary>
    [Description("文件大小（字节）")]
    public long FileSize { get; set; }

    /// <summary>文件类型</summary>
    [Description("文件类型")]
    public string? FileType { get; set; }

    /// <summary>文件扩展名</summary>
    [Description("文件扩展名")]
    public string? FileExtension { get; set; }

    /// <summary>文件MD5</summary>
    [Description("文件MD5")]
    public string? FileMd5 { get; set; }

    /// <summary>存储方式</summary>
    [Description("存储方式")]
    public string? StorageType { get; set; }

    /// <summary>下载次数</summary>
    [Description("下载次数")]
    public int DownloadCount { get; set; }
}
