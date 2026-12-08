using System.Text.Json;
using Application.Ai.Tools;
using Application.Ai.Vo;

namespace Application.Ai.Services;

/// <summary>
/// 会话上下文记忆：把「上一轮真正生效的查询条件」记住，下一轮作为提示注入。
/// <para>
/// 为什么不回放工具结果：结果体积不可控且容易掺入历史噪声；
/// 而用户追问时真正依赖的是<b>条件</b>（哪个会议、什么时间范围、哪个聚合），
/// 这些条件本来就在 tool_calls 的 JSON 里，提取不需要额外模型调用。
/// </para>
/// </summary>
public static class AiPriorContext
{
    /// <summary>查询工具名</summary>
    private const string QueryToolName = "query_aggregate";

    /// <summary>检索工具名（不参与条件提取）</summary>
    private const string SearchToolName = "search_tools";

    /// <summary>存储长度上限（防止 filters 特别多时撑爆字段）</summary>
    private const int MaxStoredChars = 1500;

    private static readonly JsonSerializerOptions Json = new(JsonSerializerDefaults.Web);

    /// <summary>
    /// 从本轮工具调用中提取最后一次生效的查询条件。
    /// <para>本轮没有任何查询调用时返回 null（调用方据此保留原记忆）。</para>
    /// </summary>
    public static string? Capture(IEnumerable<AiChatVo.ToolCallVo> calls)
    {
        string? snapshot = null;

        foreach (var call in calls)
        {
            if (string.Equals(call.Name, SearchToolName, StringComparison.OrdinalIgnoreCase))
                continue;

            try
            {
                var (parsedAggregate, request) = ParseArguments(call.Arguments, call.Name);
                if (string.IsNullOrWhiteSpace(parsedAggregate))
                    continue;

                snapshot = JsonSerializer.Serialize(new Dictionary<string, object?>
                {
                    ["aggregate"] = parsedAggregate,
                    ["scope"] = string.IsNullOrWhiteSpace(request.Scope) ? null : request.Scope,
                    ["asOf"] = request.AsOf,
                    ["filters"] = request.Filters is { Count: > 0 } ? request.Filters : null,
                    ["groupBy"] = string.IsNullOrWhiteSpace(request.GroupBy) ? null : request.GroupBy
                }, Json);
            }
            catch (JsonException)
            {
                // 单个调用的参数不合法不影响其它调用
            }
        }

        if (snapshot is null)
            return null;

        return snapshot.Length <= MaxStoredChars ? snapshot : snapshot[..MaxStoredChars];
    }

    /// <summary>把存储的条件格式化成一条 system 提示（无需注入时返回 null）</summary>
    public static string? BuildPrompt(string? stored)
    {
        if (string.IsNullOrWhiteSpace(stored))
            return null;

        return "上下文记忆（上一轮查询使用的条件，可能已过时）：" + stored + "\n" +
               "如果本轮问题没有指定新的对象/时间范围，可以沿用这些条件；" +
               "如果用户换了会议、换了时间范围，或说“重新开始/换个话题”，请忽略它并按新条件查询。";
    }

    /// <summary>
    /// 解析工具参数：<c>{ aggregate, request:{...} }</c>、<c>{ aggregate, ...扁平参数 }</c> 或 <c>{ request:{...} }</c>；
    /// 模型偶尔把聚合名当工具名，此时用 <paramref name="toolName"/> 兜底作为聚合名。
    /// </summary>
    public static (string? Aggregate, AggregateQueryRequest Request) ParseArguments(string? argumentsJson, string? toolName = null)
    {
        if (string.IsNullOrWhiteSpace(argumentsJson))
            return (Fallback(toolName), new AggregateQueryRequest());

        using var document = JsonDocument.Parse(argumentsJson);
        var root = document.RootElement;

        if (root.ValueKind != JsonValueKind.Object)
            return (Fallback(toolName), new AggregateQueryRequest());

        var aggregate = default(string?);
        if (root.TryGetProperty("aggregate", out var aggregateElement) && aggregateElement.ValueKind == JsonValueKind.String)
            aggregate = aggregateElement.GetString();

        aggregate ??= Fallback(toolName);

        if (root.TryGetProperty("request", out var requestElement) && requestElement.ValueKind == JsonValueKind.Object)
            return (aggregate, requestElement.Deserialize<AggregateQueryRequest>(Json) ?? new AggregateQueryRequest());

        return (aggregate, root.Deserialize<AggregateQueryRequest>(Json) ?? new AggregateQueryRequest());
    }

    /// <summary>模型把聚合名当工具名时，用它作为聚合名（通用工具名不兜底）</summary>
    private static string? Fallback(string? toolName)
        => string.IsNullOrWhiteSpace(toolName)
           || string.Equals(toolName, QueryToolName, StringComparison.OrdinalIgnoreCase)
           || string.Equals(toolName, SearchToolName, StringComparison.OrdinalIgnoreCase)
            ? null
            : toolName.Trim();
}
