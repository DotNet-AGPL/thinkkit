using Application.Ai.Services;
using Application.Ai.Vo;
using Microsoft.Extensions.AI;

namespace UnitTest;

/// <summary>会话上下文记忆：条件提取、提示生成、注入位置</summary>
public class AiPriorContextTests
{
    private static AiChatVo.ToolCallVo Call(string name, string? arguments) => new() { Name = name, Arguments = arguments };

    [Fact]
    public void Capture_ReturnsNull_WhenOnlySearchToolCalled()
    {
        var calls = new List<AiChatVo.ToolCallVo> { Call("search_tools", "{\"query\":\"会议\"}") };

        Assert.Null(AiPriorContext.Capture(calls));
    }

    [Fact]
    public void Capture_ReturnsNull_WhenNoCalls()
        => Assert.Null(AiPriorContext.Capture([]));

    [Fact]
    public void Capture_KeepsAggregateAndFilters()
    {
        var calls = new List<AiChatVo.ToolCallVo>
        {
            Call("query_aggregate", "{\"aggregate\":\"notice\",\"request\":{\"filters\":{\"code\":\"MTG-2026-ACAD\"}}}")
        };

        var snapshot = AiPriorContext.Capture(calls);

        Assert.NotNull(snapshot);
        Assert.Contains("notice", snapshot);
        Assert.Contains("MTG-2026-ACAD", snapshot);
    }

    [Fact]
    public void Capture_TakesLastQueryCall()
    {
        var calls = new List<AiChatVo.ToolCallVo>
        {
            Call("query_aggregate", "{\"aggregate\":\"role\"}"),
            Call("query_aggregate", "{\"aggregate\":\"menu\",\"request\":{\"filters\":{\"code\":\"R-ACAD-1\"}}}")
        };

        var snapshot = AiPriorContext.Capture(calls);

        Assert.NotNull(snapshot);
        Assert.Contains("menu", snapshot);
        Assert.Contains("R-ACAD-1", snapshot);
        Assert.DoesNotContain("role", snapshot);
    }

    [Fact]
    public void Capture_FallsBackToToolName_WhenAggregateMissing()
    {
        // 模型偶尔直接把聚合名当工具名
        var calls = new List<AiChatVo.ToolCallVo> { Call("user", "{\"filters\":{}}") };

        var snapshot = AiPriorContext.Capture(calls);

        Assert.NotNull(snapshot);
        Assert.Contains("user", snapshot);
    }

    [Fact]
    public void Capture_IgnoresBrokenArguments()
    {
        var calls = new List<AiChatVo.ToolCallVo> { Call("query_aggregate", "{not-json") };

        Assert.Null(AiPriorContext.Capture(calls));
    }

    [Fact]
    public void BuildPrompt_ReturnsNull_ForEmpty()
    {
        Assert.Null(AiPriorContext.BuildPrompt(null));
        Assert.Null(AiPriorContext.BuildPrompt("   "));
    }

    [Fact]
    public void BuildPrompt_MarksStaleAndKeepsCondition()
    {
        var prompt = AiPriorContext.BuildPrompt("{\"aggregate\":\"notice\",\"filters\":{\"code\":\"MTG-2026-ACAD\"}}");

        Assert.NotNull(prompt);
        Assert.Contains("可能已过时", prompt);
        Assert.Contains("MTG-2026-ACAD", prompt);
        Assert.Contains("忽略", prompt);
    }

    [Fact]
    public void Build_InjectsPriorContextAsSystemMessage()
    {
        var messages = AiHistoryBuilder.Build(
            "系统提示",
            "上下文记忆：aggregate=notice",
            "这些会场在哪里？",
            [("user", "2026 大会有哪些会场？"), ("assistant", "有 2 个")],
            6,
            6000,
            2000);

        Assert.Equal(5, messages.Count);
        Assert.Equal(ChatRole.System, messages[0].Role);
        Assert.Equal(ChatRole.System, messages[1].Role);
        Assert.Contains("上下文记忆", messages[1].Text);
        Assert.Equal(ChatRole.User, messages[2].Role);
        Assert.Equal(ChatRole.Assistant, messages[3].Role);
        Assert.Equal(ChatRole.User, messages[4].Role);
        Assert.Equal("这些会场在哪里？", messages[4].Text);
    }

    [Fact]
    public void Build_WithoutPriorContext_KeepsOriginalShape()
    {
        var messages = AiHistoryBuilder.Build("系统提示", null, "问题", null, 6, 6000, 2000);

        Assert.Equal(2, messages.Count);
        Assert.Equal(ChatRole.System, messages[0].Role);
        Assert.Equal(ChatRole.User, messages[1].Role);
    }
}
