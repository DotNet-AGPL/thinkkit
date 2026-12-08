using System.Text;
using Wisdom.Office;
using Wisdom.Office.Core;
using Wisdom.Pdf;

namespace Shared.Tools.Office;

/// <summary>
/// Office 文件工具（静态门面）：格式识别与常用文件互转。
/// <para>第三方实现（Wisdom.Office）只在本类内部使用，不向外暴露其类型。</para>
/// <para>所有方法均为无状态调用；字体目录、输入上限通过 <see cref="Options"/> 传入。</para>
/// </summary>
public static class OfficeTool
{
    /// <summary>支持的格式（对外枚举，与第三方库解耦）</summary>
    public enum Format
    {
        /// <summary>未知</summary>
        Unknown = 0,

        /// <summary>PDF</summary>
        Pdf,

        /// <summary>Word（.docx）</summary>
        Docx,

        /// <summary>Word（.doc，仅作为输入）</summary>
        Doc,

        /// <summary>Excel（.xlsx）</summary>
        Xlsx,

        /// <summary>Excel（.xls，仅作为输入）</summary>
        Xls,

        /// <summary>PowerPoint（.pptx）</summary>
        Pptx
    }

    /// <summary>工具参数</summary>
    public sealed record Options
    {
        /// <summary>自定义字体（PDF 生成时按家族名注册；为空则使用系统字体）</summary>
        public IReadOnlyList<FontFace>? Fonts { get; init; }

        /// <summary>单文件输入上限（字节），默认 64 MB</summary>
        public long MaxInputBytes { get; init; } = 64L * 1024 * 1024;

        /// <summary>默认参数</summary>
        public static Options Default { get; } = new();
    }

    /// <summary>自定义字体：家族名 + 字体文件路径（TrueType / TTC）</summary>
    public sealed record FontFace(string Family, string FilePath, bool Bold = false, bool Italic = false);

    /// <summary>按内容识别格式（无法识别返回 <see cref="Format.Unknown"/>，不抛异常）</summary>
    public static Format Detect(Stream source)
    {
        var bytes = ReadAll(source, Options.Default.MaxInputBytes);
        return Map(OfficeFileFormats.Detect(bytes));
    }

    /// <summary>DOCX → PDF</summary>
    public static byte[] DocxToPdf(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Docx, OfficeFileFormat.Pdf, options ?? Options.Default);

    /// <summary>XLSX → PDF</summary>
    public static byte[] XlsxToPdf(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Xlsx, OfficeFileFormat.Pdf, options ?? Options.Default);

    /// <summary>PPTX → PDF</summary>
    public static byte[] PptxToPdf(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Pptx, OfficeFileFormat.Pdf, options ?? Options.Default);

    /// <summary>PDF → DOCX（按内容重新排版，不保证与原文逐像素一致）</summary>
    public static byte[] PdfToDocx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Pdf, OfficeFileFormat.Docx, options ?? Options.Default);

    /// <summary>XLSX → DOCX</summary>
    public static byte[] XlsxToDocx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Xlsx, OfficeFileFormat.Docx, options ?? Options.Default);

    /// <summary>DOCX → PPTX（按标题层级拆页）</summary>
    public static byte[] DocxToPptx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Docx, OfficeFileFormat.Pptx, options ?? Options.Default);

    /// <summary>PDF → PPTX</summary>
    public static byte[] PdfToPptx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Pdf, OfficeFileFormat.Pptx, options ?? Options.Default);

    /// <summary>XLSX → PPTX</summary>
    public static byte[] XlsxToPptx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Xlsx, OfficeFileFormat.Pptx, options ?? Options.Default);

    /// <summary>PPTX → DOCX</summary>
    public static byte[] PptxToDocx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Pptx, OfficeFileFormat.Docx, options ?? Options.Default);

    /// <summary>任意受支持文档 → Markdown（丢弃字体、字号等版式）</summary>
    public static string ToMarkdown(Stream source, Options? options = null)
        => Encoding.UTF8.GetString(Convert(source, null, OfficeFileFormat.Markdown, options ?? Options.Default));

    /// <summary>Markdown → PDF</summary>
    public static byte[] MarkdownToPdf(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Markdown, OfficeFileFormat.Pdf, options ?? Options.Default);

    /// <summary>Markdown → DOCX</summary>
    public static byte[] MarkdownToDocx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Markdown, OfficeFileFormat.Docx, options ?? Options.Default);

    /// <summary>Markdown → PPTX（按标题层级拆页）</summary>
    public static byte[] MarkdownToPptx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Markdown, OfficeFileFormat.Pptx, options ?? Options.Default);

    /// <summary>DOC（旧版二进制）→ PDF</summary>
    public static byte[] DocToPdf(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Doc, OfficeFileFormat.Pdf, options ?? Options.Default);

    /// <summary>DOC → DOCX</summary>
    public static byte[] DocToDocx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Doc, OfficeFileFormat.Docx, options ?? Options.Default);

    /// <summary>DOC → PPTX</summary>
    public static byte[] DocToPptx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Doc, OfficeFileFormat.Pptx, options ?? Options.Default);

    /// <summary>XLS（旧版二进制）→ PDF</summary>
    public static byte[] XlsToPdf(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Xls, OfficeFileFormat.Pdf, options ?? Options.Default);

    /// <summary>XLS → DOCX</summary>
    public static byte[] XlsToDocx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Xls, OfficeFileFormat.Docx, options ?? Options.Default);

    /// <summary>XLS → XLSX</summary>
    public static byte[] XlsToXlsx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Xls, OfficeFileFormat.Xlsx, options ?? Options.Default);

    /// <summary>XLS → PPTX</summary>
    public static byte[] XlsToPptx(Stream source, Options? options = null)
        => Convert(source, OfficeFileFormat.Xls, OfficeFileFormat.Pptx, options ?? Options.Default);

    // ==================== 内部实现 ====================

    /// <summary>读取 + 转换（<paramref name="from"/> 为空时按内容自动识别）</summary>
    private static byte[] Convert(Stream source, OfficeFileFormat? from, OfficeFileFormat to, Options options)
    {
        RegisterFonts(options);

        var bytes = ReadAll(source, options.MaxInputBytes);

        // 指定源格式：输入与实际内容不符时直接失败，避免"传错文件也悄悄转换"
        var file = from is null ? OfficeFile.Load(bytes) : OfficeFile.Load(bytes, from.Value);
        return file.ToArray(to);
    }

    /// <summary>把自定义字体注册到默认解析器（PDF 生成时使用）</summary>
    private static void RegisterFonts(Options options)
    {
        if (options.Fonts is not { Count: > 0 })
            return;

        foreach (var font in options.Fonts)
        {
            if (string.IsNullOrWhiteSpace(font.Family) || string.IsNullOrWhiteSpace(font.FilePath))
                continue;
            if (!File.Exists(font.FilePath))
                continue;

            FontResolver.Default.RegisterFont(font.Family, font.Bold, font.Italic, font.FilePath);
        }
    }

    /// <summary>整块读入并校验上限（避免不可寻址流与大文件拖垮进程）</summary>
    private static byte[] ReadAll(Stream source, long maxBytes)
    {
        ArgumentNullException.ThrowIfNull(source);

        if (source.CanSeek)
        {
            var remaining = source.Length - source.Position;
            if (remaining > maxBytes)
                throw new InvalidOperationException($"文件超过大小上限（{maxBytes} 字节）");
        }

        using var buffer = new MemoryStream();
        var chunk = new byte[81920];
        long total = 0;

        int read;
        while ((read = source.Read(chunk, 0, chunk.Length)) > 0)
        {
            total += read;
            if (total > maxBytes)
                throw new InvalidOperationException($"文件超过大小上限（{maxBytes} 字节）");

            buffer.Write(chunk, 0, read);
        }

        return buffer.ToArray();
    }

    /// <summary>第三方格式枚举 → 对外枚举</summary>
    private static Format Map(OfficeFileFormat format) => format switch
    {
        OfficeFileFormat.Pdf => Format.Pdf,
        OfficeFileFormat.Docx => Format.Docx,
        OfficeFileFormat.Doc => Format.Doc,
        OfficeFileFormat.Xlsx => Format.Xlsx,
        OfficeFileFormat.Xls => Format.Xls,
        OfficeFileFormat.Pptx => Format.Pptx,
        _ => Format.Unknown
    };
}
