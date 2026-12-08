using Application.Storage.Files.Vo;
using Domain.Storage.Aggregates.SysFileAggregate;

namespace UnitTest;

public class SysFileVoMappingTests
{
    [Fact]
    public void From_MapsAllFields()
    {
        var createTime = new DateTime(2026, 1, 2, 3, 4, 5);
        var file = new SysFile
        {
            Id = 42,
            Code = "abc",
            OriginalFileName = "report.pdf",
            FilePath = "2026-01-02/xyz.pdf",
            FileSize = 2048,
            FileType = "application/pdf",
            FileExtension = ".pdf",
            CreateTime = createTime
        };

        var vo = SysFileVo.From(file);

        Assert.Equal(42, vo.Id);
        Assert.Equal("abc", vo.Code);
        Assert.Equal("report.pdf", vo.Name);
        Assert.Equal("/files/2026-01-02/xyz.pdf", vo.Url);
        Assert.Equal(2048, vo.Size);
        Assert.Equal("2 KB", vo.FileSizeDisplay);
        Assert.Equal(".pdf", vo.FileType);
        Assert.Equal("application/pdf", vo.MimeType);
        Assert.Equal(createTime, vo.CreateTime);
    }

    [Theory]
    [InlineData(512, "512 B")]
    [InlineData(2048, "2 KB")]
    [InlineData(1536, "1.5 KB")]
    [InlineData(5L * 1024 * 1024, "5 MB")]
    [InlineData(3L * 1024 * 1024 * 1024, "3 GB")]
    public void From_FormatsFileSize(long bytes, string expected)
    {
        var vo = SysFileVo.From(new SysFile { FileSize = bytes });
        Assert.Equal(expected, vo.FileSizeDisplay);
    }
}
