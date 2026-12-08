using System.Text.RegularExpressions;

namespace Application.Ai.Services;

/// <summary>工具调用（统一结构，兼容标准 tool_calls 与 DSML 文本格式）</summary>
public sealed record ToolInvocation(string Id, string Name, string? ArgumentsJson);

/// <summary>
/// DSML 文本工具调用解析器。
/// <para>部分模型（经网关时）会把工具调用写成 <c>&lt;|DSML|&gt; invoke name="x"</c> 的文本，
/// 而不是标准 <c>tool_calls</c>；这里做兜底解析。</para>
/// </summary>
public static partial class DsmlParser
{
    /// <summary>判断文本里是否包含 DSML 工具调用</summary>
    public static bool ContainsDsml(string? text)
        => !string.IsNullOrEmpty(text) && DsmlTokenRegex().IsMatch(text);

    /// <summary>解析文本中的工具调用；无则返回空列表</summary>
    public static List<ToolInvocation> Parse(string? text)
    {
        var result = new List<ToolInvocation>();
        if (string.IsNullOrEmpty(text) || !ContainsDsml(text))
            return result;

        // MatchCollection 是非泛型集合，Cast<Match> 之后才能用 var 推断
        foreach (var invoke in InvokeRegex().Matches(text).Cast<Match>())
        {
            var name = invoke.Groups[1].Value.Trim();
            if (name.Length == 0)
                continue;

            var section = text[invoke.Index..];
            var parameters = ParameterRegex().Match(section);
            var arguments = parameters.Success ? parameters.Groups[1].Value.Trim() : null;

            result.Add(new ToolInvocation($"dsml_{result.Count}", name, arguments));
        }

        return result;
    }

    /// <summary>去掉 DSML 标记后的正文</summary>
    public static string StripDsml(string? text)
        => string.IsNullOrEmpty(text) ? string.Empty : DsmlTokenRegex().Replace(text, string.Empty).Trim();

    [GeneratedRegex(@"[<＜]?/?[|｜]{2}DSML[|｜]{2}[^>＞]*[>＞]?", RegexOptions.IgnoreCase)]
    private static partial Regex DsmlTokenRegex();

    [GeneratedRegex(@"invoke\s+name\s*=\s*""([^""]+)""", RegexOptions.IgnoreCase)]
    private static partial Regex InvokeRegex();

    [GeneratedRegex(@"parameter\s+name\s*=\s*""[^""]*""[^>]*>(.*?)</", RegexOptions.IgnoreCase | RegexOptions.Singleline)]
    private static partial Regex ParameterRegex();
}
