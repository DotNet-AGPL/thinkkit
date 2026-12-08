using Domain.Storage.Aggregates.SysFileAggregate;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Application.Storage.Files.Vo;

/// <summary>文件视图对象（对应前端 FileVO）</summary>
[GenerateShape]
public partial class SysFileVo
{
    public long Id { get; set; }
    public string Code { get; set; } = string.Empty;
    public string Name { get; set; } = string.Empty;
    public string Url { get; set; } = string.Empty;
    public long Size { get; set; }
    public string FileSizeDisplay { get; set; } = string.Empty;
    public string? FileType { get; set; }
    public string? MimeType { get; set; }
    public DateTime CreateTime { get; set; }

    public static SysFileVo From(SysFile f) => Mapper.Map(f);

    #region Mapper 内嵌封装（私有，外部感知不到）
    [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
    private static partial class Mapper
    {
        [MapProperty(nameof(SysFile.OriginalFileName), nameof(SysFileVo.Name))]
        [MapProperty(nameof(SysFile.FileSize), nameof(SysFileVo.Size))]
        [MapProperty(nameof(SysFile.FileExtension), nameof(SysFileVo.FileType))]
        [MapProperty(nameof(SysFile.FileType), nameof(SysFileVo.MimeType))]
        [MapPropertyFromSource(nameof(SysFileVo.Url), Use = nameof(MapUrl))]
        [MapPropertyFromSource(nameof(SysFileVo.FileSizeDisplay), Use = nameof(MapFileSizeDisplay))]
        public static partial SysFileVo Map(SysFile f);

        private static string MapUrl(SysFile f) => $"/files/{f.FilePath}";

        private static string MapFileSizeDisplay(SysFile f) => FormatSize(f.FileSize);
    }
    #endregion

    private static string FormatSize(long bytes)
    {
        if (bytes < 1024) return $"{bytes} B";
        if (bytes < 1024 * 1024) return $"{bytes / 1024.0:0.##} KB";
        if (bytes < 1024L * 1024 * 1024) return $"{bytes / (1024.0 * 1024):0.##} MB";
        return $"{bytes / (1024.0 * 1024 * 1024):0.##} GB";
    }
}
