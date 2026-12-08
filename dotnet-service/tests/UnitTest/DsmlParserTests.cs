using Application.Ai.Services;

namespace UnitTest;

/// <summary>DSML 文本工具调用解析（网关偶发把 tool_calls 写成文本时的兜底）</summary>
public class DsmlParserTests
{
    private const string Sample = """
        <｜｜DSML｜｜ calls>
        <｜｜DSML｜｜ invoke name="query_notice">
        <｜｜DSML｜｜ parameter name="request" string="true">{"scope":"current","limit":5}</｜｜DSML｜｜ parameter>
        </｜｜DSML｜｜ invoke>
        </｜｜DSML｜｜ calls>
        """;

    [Fact]
    public void ContainsDsml_DetectsMarker()
    {
        Assert.True(DsmlParser.ContainsDsml(Sample));
        Assert.False(DsmlParser.ContainsDsml("普通回答"));
        Assert.False(DsmlParser.ContainsDsml(null));
    }

    [Fact]
    public void Parse_ExtractsNameAndArguments()
    {
        var calls = DsmlParser.Parse(Sample);

        Assert.Single(calls);
        Assert.Equal("query_notice", calls[0].Name);
        Assert.Contains("\"scope\":\"current\"", calls[0].ArgumentsJson);
    }

    [Fact]
    public void Parse_MultipleInvokes()
    {
        const string text = """
            <｜｜DSML｜｜ invoke name="query_notice"><｜｜DSML｜｜ parameter name="request">{"limit":1}</｜｜DSML｜｜ parameter></｜｜DSML｜｜ invoke>
            <｜｜DSML｜｜ invoke name="query_user"><｜｜DSML｜｜ parameter name="request">{"limit":2}</｜｜DSML｜｜ parameter></｜｜DSML｜｜ invoke>
            """;

        var calls = DsmlParser.Parse(text);

        Assert.Equal(2, calls.Count);
        Assert.Equal("query_user", calls[1].Name);
    }

    [Fact]
    public void StripDsml_RemovesMarkers()
    {
        var text = "开始 <｜｜DSML｜｜ calls> <｜｜DSML｜｜ invoke name=\"x\"> 结束";
        var clean = DsmlParser.StripDsml(text);

        Assert.DoesNotContain("DSML", clean);
        Assert.Contains("开始", clean);
    }
}
