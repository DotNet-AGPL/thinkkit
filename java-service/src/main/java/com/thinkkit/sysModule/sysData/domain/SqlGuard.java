package com.thinkkit.sysModule.sysData.domain;

import com.thinkkit.exception.BusinessException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SQL 守卫：把"能不能执行"这件事收敛到一处。
 * <p>规则（不做开关）：</p>
 * <ul>
 *   <li>一次只允许一条语句；</li>
 *   <li>只允许 SELECT / WITH ... SELECT / INSERT / UPDATE / DELETE；</li>
 *   <li>DDL 与系统语句（DROP/ALTER/CREATE/PRAGMA/VACUUM/ATTACH...）一律拒绝；</li>
 *   <li>UPDATE / DELETE 必须带 WHERE；</li>
 *   <li>WITH 子句中不允许写操作。</li>
 * </ul>
 * <p>注意：这是"防手滑"的静态检查，不是安全边界；真正的边界是权限码 + 备份 + 审计 + 超时。</p>
 */
public final class SqlGuard {

    private SqlGuard() {
    }

    private static final Set<String> BLOCKED_KEYWORDS = Set.of(
            "DROP", "ALTER", "CREATE", "TRUNCATE", "ATTACH", "DETACH", "PRAGMA", "VACUUM", "REINDEX",
            "GRANT", "REVOKE", "ANALYZE", "BEGIN", "COMMIT", "ROLLBACK", "SAVEPOINT", "RELEASE", "REPLACE");

    private static final Pattern FIRST_WORD = Pattern.compile("^\\s*([A-Za-z]+)");

    private static final Pattern WHERE_CLAUSE = Pattern.compile("\\bWHERE\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern DML_IN_CTE = Pattern.compile("\\b(INSERT|UPDATE|DELETE|REPLACE)\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern TABLE_REF = Pattern.compile(
            "\\b(?:FROM|JOIN|UPDATE|INTO)\\s+(?:\"([^\"]+)\"|`([^`]+)`|\\[([^\\]]+)\\]|([A-Za-z_][A-Za-z0-9_$]*))",
            Pattern.CASE_INSENSITIVE);

    /**
     * 分析 SQL（不执行）。
     */
    public static SqlAnalysis analyze(String sql) {
        if (sql == null || sql.isBlank()) {
            return blocked("SQL 不能为空");
        }

        var original = sql.strip();
        var stripped = stripLiteralsAndComments(original).strip();

        // 去掉结尾分号后再看是否还有分号：有则说明是多语句
        while (stripped.endsWith(";")) {
            stripped = stripped.substring(0, stripped.length() - 1).stripTrailing();
        }

        if (stripped.indexOf(';') >= 0) {
            return new SqlAnalysis(SqlStatementKind.BLOCKED, "", true, false, extractTables(original), "一次只能执行一条语句");
        }

        var firstMatcher = FIRST_WORD.matcher(stripped);
        if (!firstMatcher.find()) {
            return blocked("无法识别的 SQL 语句");
        }

        var keyword = firstMatcher.group(1).toUpperCase(Locale.ROOT);
        var tables = extractTables(original);
        var hasWhere = WHERE_CLAUSE.matcher(stripped).find();

        if (BLOCKED_KEYWORDS.contains(keyword)) {
            return new SqlAnalysis(SqlStatementKind.BLOCKED, keyword, false, hasWhere, tables,
                    "不允许执行 " + keyword + " 语句（数据管理仅支持查询与增删改）");
        }

        return switch (keyword) {
            case "SELECT" -> new SqlAnalysis(SqlStatementKind.QUERY, keyword, false, hasWhere, tables, null);
            case "WITH" -> DML_IN_CTE.matcher(stripped).find()
                    ? new SqlAnalysis(SqlStatementKind.BLOCKED, keyword, false, hasWhere, tables, "WITH 语句中不允许包含写操作")
                    : new SqlAnalysis(SqlStatementKind.QUERY, keyword, false, hasWhere, tables, null);
            case "INSERT", "UPDATE", "DELETE" -> new SqlAnalysis(SqlStatementKind.DML, keyword, false, hasWhere, tables, null);
            default -> new SqlAnalysis(SqlStatementKind.BLOCKED, keyword, false, hasWhere, tables,
                    "仅支持 SELECT / WITH / INSERT / UPDATE / DELETE，收到 " + keyword);
        };
    }

    /**
     * 分析并校验；不通过时抛 {@link BusinessException}（400）。
     */
    public static SqlAnalysis validate(String sql) {
        var analysis = analyze(sql);

        if (analysis.isBlocked()) {
            throw new BusinessException(400, analysis.blockReason() == null ? "SQL 不允许执行" : analysis.blockReason());
        }

        if (analysis.isDml()
                && ("UPDATE".equals(analysis.primaryKeyword()) || "DELETE".equals(analysis.primaryKeyword()))
                && !analysis.hasWhere()) {
            throw new BusinessException(400, analysis.primaryKeyword() + " 必须带 WHERE 条件");
        }

        return analysis;
    }

    /**
     * 把字符串字面量与注释替换为中性内容，避免关键字被 "内容" 误伤。
     * <p>保留引号包裹的空串（''），因此不会把字面量里的分号当成语句分隔符。</p>
     */
    static String stripLiteralsAndComments(String sql) {
        var sb = new StringBuilder(sql.length());
        var i = 0;

        while (i < sql.length()) {
            var c = sql.charAt(i);

            // 单引号字符串：'' 视为转义
            if (c == '\'') {
                sb.append("''");
                i++;
                while (i < sql.length()) {
                    if (sql.charAt(i) == '\'') {
                        if (i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
                            i += 2;
                            continue;
                        }
                        break;
                    }
                    i++;
                }
                i++;
                continue;
            }

            // 双引号 / 反引号 / 方括号：标识符，直接丢弃内容
            if (c == '"' || c == '`') {
                var quote = c;
                i++;
                while (i < sql.length() && sql.charAt(i) != quote) {
                    i++;
                }
                i++;
                sb.append(' ');
                continue;
            }

            if (c == '[') {
                i++;
                while (i < sql.length() && sql.charAt(i) != ']') {
                    i++;
                }
                i++;
                sb.append(' ');
                continue;
            }

            // 行注释
            if (c == '-' && i + 1 < sql.length() && sql.charAt(i + 1) == '-') {
                while (i < sql.length() && sql.charAt(i) != '\n') {
                    i++;
                }
                sb.append(' ');
                continue;
            }

            // 块注释
            if (c == '/' && i + 1 < sql.length() && sql.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < sql.length() && !(sql.charAt(i) == '*' && sql.charAt(i + 1) == '/')) {
                    i++;
                }
                i += 2;
                sb.append(' ');
                continue;
            }

            sb.append(c);
            i++;
        }

        return sb.toString();
    }

    private static List<String> extractTables(String sql) {
        var names = new ArrayList<String>();
        var matcher = TABLE_REF.matcher(sql);

        while (matcher.find()) {
            String name = null;
            for (var group = 1; group <= 4; group++) {
                if (matcher.group(group) != null) {
                    name = matcher.group(group);
                    break;
                }
            }

            if (name == null || name.isBlank()) {
                continue;
            }

            // 排除参数占位符
            if (name.startsWith("@") || name.startsWith("$")) {
                continue;
            }

            var tableName = name;
            var exists = names.stream().anyMatch(n -> n.equalsIgnoreCase(tableName));
            if (!exists) {
                names.add(tableName);
            }
        }

        return names;
    }

    private static SqlAnalysis blocked(String reason) {
        return new SqlAnalysis(SqlStatementKind.BLOCKED, "", false, false, List.of(), reason);
    }
}
