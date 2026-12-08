using Domain.BI.Aggregates.BiReportAggregate;

namespace UnitTest;

/// <summary>报表配置 JSON 解析：合法数组、空值、非法 JSON 三种情况。</summary>
public class BiReportConfigParseTests
{
    private sealed class Item
    {
        public string? Name { get; set; }
    }

    [Fact]
    public void 合法数组_正常解析()
    {
        var result = BiReport.ParseConfigList<Item>("""[{"name":"a"},{"name":"b"}]""");

        Assert.NotNull(result);
        Assert.Equal(2, result!.Count);
        Assert.Equal("a", result[0].Name);
    }

    [Fact]
    public void 空值_返回null()
    {
        Assert.Null(BiReport.ParseConfigList<Item>(null));
        Assert.Null(BiReport.ParseConfigList<Item>("   "));
    }

    [Fact]
    public void 非法JSON_返回null不抛异常()
    {
        Assert.Null(BiReport.ParseConfigList<Item>("{not json"));
    }
}
