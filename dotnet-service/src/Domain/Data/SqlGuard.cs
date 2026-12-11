using System.Text;
using System.Text.RegularExpressions;
using Domain.Common;

namespace Domain.Data;

/// <summary>
/// SQL 守卫：把"能不能执行"这件事收敛到一处。
/// <para>规则（不做开关）：</para>
/// <list type="bullet">
///   <item>一次只允许一条语句；</item>
///   <item>只允许 SELECT / WITH ... SELECT / INSERT / UPDATE / DELETE；</item>
///   <item>DDL 与系统语句（DROP/ALTER/CREATE/PRAGMA/VACUUM/ATTACH...）一律拒绝；</item>
///   <item>UPDATE / DELETE 必须带 WHERE；</item>
///   <item>WITH 子句中不允许写操作。</item>
/// </list>
/// <para>注意：这是"防手滑"的静态检查，不是安全边界；真正的边界是权限码 + 备份 + 审计 + 超时。</para>
/// </summary>
public static class SqlGuard
{
    private static readonly HashSet<string> BlockedKeywords = new(StringComparer.OrdinalIgnoreCase)
    {
        "DROP", "ALTER", "CREATE", "TRUNCATE", "ATTACH", "DETACH", "PRAGMA", "VACUUM", "REINDEX",
        "GRANT", "REVOKE", "ANALYZE", "BEGIN", "COMMIT", "ROLLBACK", "SAVEPOINT", "RELEASE", "REPLACE"
    };

    private static readonly Regex FirstWord = new(@"^\s*([A-Za-z]+)", RegexOptions.Compiled);
    private static readonly Regex WhereClause = new(@"\bWHERE\b", RegexOptions.Compiled | RegexOptions.IgnoreCase);
    private static readonly Regex DmlInCte = new(@"\b(INSERT|UPDATE|DELETE|REPLACE)\b", RegexOptions.Compiled | RegexOptions.IgnoreCase);
    private static readonly Regex TableRef = new(
        @"\b(?:FROM|JOIN|UPDATE|INTO)\s+(?:""(?<d>[^""]+)""|`(?<b>[^`]+)`|\[(?<s>[^\]]+)\]|(?<p>[A-Za-z_][A-Za-z0-9_$]*))",
        RegexOptions.Compiled | RegexOptions.IgnoreCase);

    /// <summary>分析 SQL（不执行）</summary>
    public static SqlAnalysis Analyze(string? sql)
    {
        if (string.IsNullOrWhiteSpace(sql))
            return Blocked("SQL 不能为空");

        var original = sql.Trim();
        var stripped = StripLiteralsAndComments(original).Trim();

        // 去掉结尾分号后再看是否还有分号：有则说明是多语句
        while (stripped.EndsWith(';'))
            stripped = stripped[..^1].TrimEnd();

        if (stripped.Contains(';'))
            return Blocked("一次只能执行一条语句");

        var first = FirstWord.Match(stripped);
        if (!first.Success)
            return Blocked("无法识别的 SQL 语句");

        var keyword = first.Groups[1].Value.ToUpperInvariant();
        var tables = ExtractTables(original);
        var hasWhere = WhereClause.IsMatch(stripped);

        if (BlockedKeywords.Contains(keyword))
            return new SqlAnalysis
            {
                Kind = SqlStatementKind.Blocked,
                PrimaryKeyword = keyword,
                HasWhere = hasWhere,
                Tables = tables,
                BlockReason = $"不允许执行 {keyword} 语句（数据管理仅支持查询与增删改）"
            };

        return keyword switch
        {
            "SELECT" => new SqlAnalysis
            {
                Kind = SqlStatementKind.Query,
                PrimaryKeyword = keyword,
                HasWhere = hasWhere,
                Tables = tables
            },
            "WITH" when DmlInCte.IsMatch(stripped) => new SqlAnalysis
            {
                Kind = SqlStatementKind.Blocked,
                PrimaryKeyword = keyword,
                HasWhere = hasWhere,
                Tables = tables,
                BlockReason = "WITH 语句中不允许包含写操作"
            },
            "WITH" => new SqlAnalysis
            {
                Kind = SqlStatementKind.Query,
                PrimaryKeyword = keyword,
                HasWhere = hasWhere,
                Tables = tables
            },
            "INSERT" => new SqlAnalysis
            {
                Kind = SqlStatementKind.Dml,
                PrimaryKeyword = keyword,
                HasWhere = hasWhere,
                Tables = tables
            },
            "UPDATE" or "DELETE" => new SqlAnalysis
            {
                Kind = SqlStatementKind.Dml,
                PrimaryKeyword = keyword,
                HasWhere = hasWhere,
                Tables = tables
            },
            _ => new SqlAnalysis
            {
                Kind = SqlStatementKind.Blocked,
                PrimaryKeyword = keyword,
                HasWhere = hasWhere,
                Tables = tables,
                BlockReason = $"仅支持 SELECT / WITH / INSERT / UPDATE / DELETE，收到 {keyword}"
            }
        };
    }

    /// <summary>分析并校验；不通过时抛 <see cref="BusinessException"/>（400）</summary>
    public static SqlAnalysis Validate(string? sql)
    {
        var analysis = Analyze(sql);

        if (analysis.IsBlocked)
            throw new BusinessException(400, analysis.BlockReason ?? "SQL 不允许执行");

        if (analysis.Kind == SqlStatementKind.Dml
            && analysis.PrimaryKeyword is "UPDATE" or "DELETE"
            && !analysis.HasWhere)
        {
            throw new BusinessException(400, $"{analysis.PrimaryKeyword} 必须带 WHERE 条件");
        }

        return analysis;
    }

    /// <summary>
    /// 把字符串字面量与注释替换为中性内容，避免关键字被 "内容" 误伤。
    /// 保留引号包裹的空串（''），因此不会把字面量里的分号当成语句分隔符。
    /// </summary>
    internal static string StripLiteralsAndComments(string sql)
    {
        var sb = new StringBuilder(sql.Length);
        for (var i = 0; i < sql.Length; i++)
        {
            var c = sql[i];

            // 单引号字符串：'' 视为转义
            if (c == '\'')
            {
                sb.Append("''");
                i++;
                while (i < sql.Length)
                {
                    if (sql[i] == '\'')
                    {
                        if (i + 1 < sql.Length && sql[i + 1] == '\'')
                        {
                            i += 2;
                            continue;
                        }
                        break;
                    }
                    i++;
                }
                continue;
            }

            // 双引号 / 反引号 / 方括号：标识符，直接丢弃内容
            if (c is '"' or '`')
            {
                var quote = c;
                i++;
                while (i < sql.Length && sql[i] != quote)
                    i++;
                sb.Append(' ');
                continue;
            }

            if (c == '[')
            {
                i++;
                while (i < sql.Length && sql[i] != ']')
                    i++;
                sb.Append(' ');
                continue;
            }

            // 行注释
            if (c == '-' && i + 1 < sql.Length && sql[i + 1] == '-')
            {
                while (i < sql.Length && sql[i] != '\n')
                    i++;
                sb.Append(' ');
                continue;
            }

            // 块注释
            if (c == '/' && i + 1 < sql.Length && sql[i + 1] == '*')
            {
                i += 2;
                while (i + 1 < sql.Length && !(sql[i] == '*' && sql[i + 1] == '/'))
                    i++;
                i++;
                sb.Append(' ');
                continue;
            }

            sb.Append(c);
        }

        return sb.ToString();
    }

    private static IReadOnlyList<string> ExtractTables(string sql)
    {
        var names = new List<string>();
        foreach (Match match in TableRef.Matches(sql))
        {
            var name = match.Groups["d"].Success ? match.Groups["d"].Value
                : match.Groups["b"].Success ? match.Groups["b"].Value
                : match.Groups["s"].Success ? match.Groups["s"].Value
                : match.Groups["p"].Value;

            if (string.IsNullOrWhiteSpace(name))
                continue;

            // 排除子查询别名/参数占位符
            if (name.StartsWith('@') || name.StartsWith('$'))
                continue;

            if (!names.Contains(name, StringComparer.OrdinalIgnoreCase))
                names.Add(name);
        }

        return names;
    }

    private static SqlAnalysis Blocked(string reason) => new()
    {
        Kind = SqlStatementKind.Blocked,
        BlockReason = reason
    };
}
