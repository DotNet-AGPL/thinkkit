using Application.Ai.Options;
using Application.Ai.Services;
using Microsoft.Extensions.AI;
using Microsoft.Extensions.Options;

namespace UnitTest;

/// <summary>
/// 渐进发现（progressive discovery）：常驻工具只有 search_tools + query_aggregate，
/// 聚合清单与字段说明按需检索进入上下文（避免每个聚合重复一份 schema 撑爆每轮 prompt）。
/// </summary>
public class AiToolSearchTests
{
    private static AiToolRegistry CreateRegistry()
    {
        var options = Options.Create(new AiOptions { MaxRows = 50 });

        // 只验证工具构建与检索逻辑，仓储不参与（查询才用到）
        return new AiToolRegistry(
            null!, null!, null!, null!, null!, null!,
            options);
    }

    [Fact]
    public void BuildTools_RegistersOnlyTwoLightweightTools()
    {
        var tools = CreateRegistry().BuildTools();

        Assert.Equal(2, tools.Count);
        Assert.Equal(AiToolRegistry.SearchToolName, Assert.IsAssignableFrom<AIFunction>(tools[0]).Name);
        Assert.Equal(AiToolRegistry.QueryToolName, Assert.IsAssignableFrom<AIFunction>(tools[1]).Name);
    }

    [Fact]
    public void BuildTools_SchemaStaysSmall()
    {
        var tools = CreateRegistry().BuildTools();
        var total = tools.Sum(tool => Assert.IsAssignableFrom<AIFunction>(tool).JsonSchema.GetRawText().Length);

        // 多工具各自注册时 schema 合计会到 10k+ 字符；单入口应远低于此
        Assert.True(total < 4000, $"工具 schema 过大：{total} 字符");
    }

    [Theory]
    [InlineData("有多少个公告", "notice")]
    [InlineData("操作日志里的失败请求", "operation_log")]
    [InlineData("最近登录过的人", "login_history")]
    [InlineData("现在谁在线", "online_user")]
    [InlineData("用户手机号", "user")]
    [InlineData("公告置顶", "notice")]
    public void Search_MatchesByBusinessKeyword(string query, string expected)
    {
        var matches = CreateRegistry().Search(query);

        Assert.NotEmpty(matches);
        Assert.Contains(matches, match => match.Aggregate == expected);
    }

    [Fact]
    public void Search_ReturnsDetailOnlyOnHit()
    {
        var registry = CreateRegistry();

        var hit = registry.Search("公告").First();
        Assert.NotNull(hit.Detail);
        Assert.Contains("字段", hit.Detail);

        var miss = registry.Search("完全无关的词xyz");
        Assert.All(miss, match => Assert.Null(match.Detail));
        Assert.Equal(7, miss.Count);
    }

    [Fact]
    public void Search_EmptyQueryReturnsCatalogWithoutDetail()
    {
        var matches = CreateRegistry().Search(null);

        Assert.NotEmpty(matches);
        Assert.All(matches, match => Assert.Null(match.Detail));
    }

    [Fact]
    public void Verify_AcceptsCurrentSurface()
    {
        AiToolRegistry.Verify(CreateRegistry().BuildTools());
    }

    [Fact]
    public void Verify_RejectsExtraTool()
    {
        var tools = CreateRegistry().BuildTools().ToList();
        tools.Add(AIFunctionFactory.Create((string sql) => sql, "run_sql", "执行任意 SQL"));

        Assert.Throws<InvalidOperationException>(() => AiToolRegistry.Verify(tools));
    }
}
