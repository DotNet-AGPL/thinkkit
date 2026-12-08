using System.Text;
using Shared.Tools.Office;
using Wisdom.Office;
using Wisdom.Office.Core;

namespace UnitTest;

/// <summary>
/// Office 静态工具：格式识别与常见互转（DOCX/XLSX → PDF、PDF → DOCX、XLSX → DOCX）。
/// 输入样本由第三方库自身的 Report 生成，避免向仓库提交二进制样本。
/// </summary>
public class OfficeToolTests
{
    private static Report BuildReport()
    {
        var report = new Report("测试报表")
        {
            Subtitle = "自测",
            ShowGeneratedTime = false
        };

        var table = report.AddTable("明细");
        table.AddColumn("名称", 120, null, HorizontalAlignment.Left);
        table.AddColumn("数量", 60, "0", HorizontalAlignment.Right);
        table.AddRow("无线键盘", 12);
        table.AddRow("机械鼠标", 30);

        return report;
    }

    private static byte[] BuildDocx() => BuildReport().ToWord();

    private static byte[] BuildXlsx() => BuildReport().ToExcel();

    private static byte[] BuildPdf() => BuildReport().ToPdf();

    private static bool StartsWith(byte[] data, string magic)
    {
        if (data.Length < magic.Length)
            return false;

        return Encoding.ASCII.GetString(data, 0, magic.Length) == magic;
    }

    [Fact]
    public void Detect_RecognizesCommonFormats()
    {
        Assert.Equal(OfficeTool.Format.Docx, OfficeTool.Detect(new MemoryStream(BuildDocx())));
        Assert.Equal(OfficeTool.Format.Xlsx, OfficeTool.Detect(new MemoryStream(BuildXlsx())));
        Assert.Equal(OfficeTool.Format.Pdf, OfficeTool.Detect(new MemoryStream(BuildPdf())));
    }

    [Fact]
    public void Detect_UnknownForRandomBytes()
    {
        var random = new byte[] { 1, 2, 3, 4, 5, 6, 7, 8 };
        Assert.Equal(OfficeTool.Format.Unknown, OfficeTool.Detect(new MemoryStream(random)));
    }

    [Fact]
    public void DocxToPdf_ProducesPdfHeader()
    {
        var pdf = OfficeTool.DocxToPdf(new MemoryStream(BuildDocx()));
        Assert.True(pdf.Length > 1000);
        Assert.True(StartsWith(pdf, "%PDF-"));
    }

    [Fact]
    public void XlsxToPdf_ProducesPdfHeader()
    {
        var pdf = OfficeTool.XlsxToPdf(new MemoryStream(BuildXlsx()));
        Assert.True(StartsWith(pdf, "%PDF-"));
    }

    [Fact]
    public void PdfToDocx_ProducesDocxAndKeepsText()
    {
        var docx = OfficeTool.PdfToDocx(new MemoryStream(BuildPdf()));
        Assert.True(StartsWith(docx, "PK"));

        var text = OfficeFile.Load(docx).ExtractText();
        Assert.Contains("测试报表", text);
    }

    [Fact]
    public void XlsxToDocx_ProducesDocx()
    {
        var docx = OfficeTool.XlsxToDocx(new MemoryStream(BuildXlsx()));
        Assert.True(StartsWith(docx, "PK"));
    }

    [Fact]
    public void WrongSourceFormat_Throws()
    {
        var docx = BuildDocx();
        Assert.ThrowsAny<Exception>(() => OfficeTool.PdfToDocx(new MemoryStream(docx)));
    }

    [Fact]
    public void InputOverLimit_Throws()
    {
        var docx = BuildDocx();
        var options = new OfficeTool.Options { MaxInputBytes = 10 };

        Assert.Throws<InvalidOperationException>(() => OfficeTool.DocxToPdf(new MemoryStream(docx), options));
    }

    // ==================== Markdown 与 PPTX 方向 ====================

    private const string SampleMarkdown = """
        # 测试标题

        | 名称 | 数量 |
        | --- | --- |
        | 无线键盘 | 12 |
        """;

    private static MemoryStream MarkdownStream()
        => new(Encoding.UTF8.GetBytes(SampleMarkdown));

    [Fact]
    public void ToMarkdown_FromDocx_ContainsTitle()
    {
        var markdown = OfficeTool.ToMarkdown(new MemoryStream(BuildDocx()));
        Assert.Contains("测试报表", markdown);
    }

    [Fact]
    public void ToMarkdown_FromXlsx_ProducesText()
    {
        var markdown = OfficeTool.ToMarkdown(new MemoryStream(BuildXlsx()));
        Assert.False(string.IsNullOrWhiteSpace(markdown));
    }

    [Fact]
    public void MarkdownToDocx_ProducesDocxWithText()
    {
        var docx = OfficeTool.MarkdownToDocx(MarkdownStream());
        Assert.True(StartsWith(docx, "PK"));

        var text = OfficeFile.Load(docx).ExtractText();
        Assert.Contains("测试标题", text);
    }

    [Fact]
    public void MarkdownToPdf_ProducesPdf()
    {
        var pdf = OfficeTool.MarkdownToPdf(MarkdownStream());
        Assert.True(StartsWith(pdf, "%PDF-"));
    }

    [Fact]
    public void MarkdownToPptx_ProducesZip()
    {
        var pptx = OfficeTool.MarkdownToPptx(MarkdownStream());
        Assert.True(StartsWith(pptx, "PK"));
    }

    [Fact]
    public void DocxToPptx_ProducesZip()
    {
        var pptx = OfficeTool.DocxToPptx(new MemoryStream(BuildDocx()));
        Assert.True(StartsWith(pptx, "PK"));
    }

    [Fact]
    public void PdfToPptx_ProducesZip()
    {
        var pptx = OfficeTool.PdfToPptx(new MemoryStream(BuildPdf()));
        Assert.True(StartsWith(pptx, "PK"));
    }

    [Fact]
    public void XlsxToPptx_ProducesZip()
    {
        var pptx = OfficeTool.XlsxToPptx(new MemoryStream(BuildXlsx()));
        Assert.True(StartsWith(pptx, "PK"));
    }

    [Fact]
    public void PptxToDocx_ProducesDocx()
    {
        var pptx = OfficeTool.DocxToPptx(new MemoryStream(BuildDocx()));
        var docx = OfficeTool.PptxToDocx(new MemoryStream(pptx));
        Assert.True(StartsWith(docx, "PK"));
    }

    // ==================== 旧版二进制源（.doc / .xls） ====================

    private static MemoryStream LegacyDoc() => new(File.ReadAllBytes(Path.Combine(AppContext.BaseDirectory, "Assets", "legacy.doc")));

    private static MemoryStream LegacyXls() => new(File.ReadAllBytes(Path.Combine(AppContext.BaseDirectory, "Assets", "legacy.xls")));

    [Fact]
    public void DocToPdf_ProducesPdf()
    {
        var pdf = OfficeTool.DocToPdf(LegacyDoc());
        Assert.True(StartsWith(pdf, "%PDF-"));
    }

    [Fact]
    public void DocToDocx_ProducesDocxWithText()
    {
        var docx = OfficeTool.DocToDocx(LegacyDoc());
        Assert.True(StartsWith(docx, "PK"));

        var text = OfficeFile.Load(docx).ExtractText();
        Assert.Contains("测试文档", text);
    }

    [Fact]
    public void DocToPptx_ProducesZip()
    {
        var pptx = OfficeTool.DocToPptx(LegacyDoc());
        Assert.True(StartsWith(pptx, "PK"));
    }

    [Fact]
    public void XlsToPdf_ProducesPdf()
    {
        var pdf = OfficeTool.XlsToPdf(LegacyXls());
        Assert.True(StartsWith(pdf, "%PDF-"));
    }

    [Fact]
    public void XlsToDocx_ProducesDocx()
    {
        var docx = OfficeTool.XlsToDocx(LegacyXls());
        Assert.True(StartsWith(docx, "PK"));
    }

    [Fact]
    public void XlsToXlsx_ProducesXlsx()
    {
        var xlsx = OfficeTool.XlsToXlsx(LegacyXls());
        Assert.True(StartsWith(xlsx, "PK"));
    }

    [Fact]
    public void XlsToPptx_ProducesZip()
    {
        var pptx = OfficeTool.XlsToPptx(LegacyXls());
        Assert.True(StartsWith(pptx, "PK"));
    }

    [Fact]
    public void ToMarkdown_FromLegacyDoc_ContainsText()
    {
        var markdown = OfficeTool.ToMarkdown(LegacyDoc());
        Assert.Contains("测试文档", markdown);
    }
}
