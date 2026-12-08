package com.thinkkit.sysModule.sysBiReport.application;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class BiSqlExecutor {

    private final JdbcTemplate jdbcTemplate;

    private static final Pattern DANGEROUS_PATTERN = Pattern.compile(
            "(?i)(;\\s*)?\\b(DROP|DELETE|TRUNCATE|ALTER|CREATE|GRANT|REVOKE|EXEC|EXECUTE)\\b" +
                    "|(XP_|SP_)" +
                    "|\\bUNION\\b\\s+\\bSELECT\\b" +
                    "|\\bINSERT\\s+INTO\\b" +
                    "|\\bUPDATE\\s+\\w+\\s+SET\\b" +
                    "|--\\s*$" +
                    "|(/\\*.*\\*/)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PARAM_PATTERN = Pattern.compile("\\$\\{(\\w+)\\}|#\\{(\\w+)\\}");

    private static final Pattern DATE_FORMAT_PATTERN = Pattern.compile("#\\{(\\w+):([^}]+)\\}");

    public BiQueryResult executeQuery(String sql, Map<String, Object> params, Integer pageNum, Integer pageSize) {
        var startTime = System.currentTimeMillis();

        try {
            var processedSql = replaceParameters(sql, params);

            if (!validateSqlSafety(processedSql)) {
                throw new RuntimeException("SQL语句存在安全风险，拒绝执行");
            }

            var total = 0L;
            var needPagination = pageNum != null && pageSize != null && pageNum > 0 && pageSize > 0;

            if (needPagination) {
                var countSql = buildCountSql(processedSql);
                total = executeCount(countSql, params);
            }

            var data = (List<Map<String, Object>>) null;
            if (needPagination) {
                var paginationSql = buildPaginationSql(processedSql, pageNum, pageSize);
                data = jdbcTemplate.queryForList(paginationSql);
            } else {
                data = jdbcTemplate.queryForList(processedSql);
            }

            var executionTime = System.currentTimeMillis() - startTime;

            var result = new BiQueryResult(data, total, executionTime);
            if (!data.isEmpty()) {
                result.setColumns(new ArrayList<>(data.getFirst().keySet()));
            }

            return result;

        } catch (Exception e) {
            log.error("执行SQL查询失败: {}", e.getMessage(), e);
            throw new RuntimeException("执行SQL查询失败: " + e.getMessage(), e);
        }
    }

    public BiQueryResult executeQuery(String sql, Map<String, Object> params) {
        return executeQuery(sql, params, null, null);
    }

    public long executeCount(String sql, Map<String, Object> params) {
        try {
            var count = jdbcTemplate.queryForObject(sql, Long.class);
            return count != null ? count : 0L;
        } catch (Exception e) {
            log.error("执行计数SQL失败: {}", e.getMessage(), e);
            return 0L;
        }
    }

    private boolean validateSqlSafety(String sql) {
        if (!StringUtils.isNotBlank(sql)) {
            return false;
        }

        var matcher = DANGEROUS_PATTERN.matcher(sql);
        if (matcher.find()) {
            log.warn("SQL包含危险关键字: {}", matcher.group());
            return false;
        }

        var upperSql = sql.trim().toUpperCase();
        if (!upperSql.startsWith("SELECT")) {
            log.warn("SQL不是SELECT语句");
            return false;
        }

        return true;
    }

    public String buildPaginationSql(String sql, Integer pageNum, Integer pageSize) {
        if (pageNum == null || pageSize == null || pageNum <= 0 || pageSize <= 0) {
            return sql;
        }

        var offset = (pageNum - 1) * pageSize;
        return sql + " LIMIT " + offset + ", " + pageSize;
    }

    public String buildCountSql(String sql) {
        var processedSql = sql.replaceAll("(?i)\\s+ORDER\\s+BY\\s+[^)]+$", "");
        return "SELECT COUNT(1) FROM (" + processedSql + ") AS _count_wrapper";
    }

    public String replaceParameters(String sql, Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return sql;
        }

        var result = sql;
        
        var dateFormatMatcher = DATE_FORMAT_PATTERN.matcher(result);
        while (dateFormatMatcher.find()) {
            var paramName = dateFormatMatcher.group(1);
            var format = dateFormatMatcher.group(2);
            var paramValue = params.get(paramName);
            
            if (paramValue != null) {
                var formattedValue = (String)null;
                if (paramValue instanceof java.time.LocalDateTime) {
                    var ldt = (java.time.LocalDateTime) paramValue;
                    formattedValue = "'" + ldt.format(java.time.format.DateTimeFormatter.ofPattern(format)) + "'";
                } else if (paramValue instanceof java.time.LocalDate) {
                    var ld = (java.time.LocalDate) paramValue;
                    formattedValue = "'" + ld.format(java.time.format.DateTimeFormatter.ofPattern(format)) + "'";
                } else if (paramValue instanceof java.util.Date) {
                    var date = (java.util.Date) paramValue;
                    formattedValue = "'" + new java.text.SimpleDateFormat(format).format(date) + "'";
                } else {
                    formattedValue = "'" + escapeSql(String.valueOf(paramValue)) + "'";
                }
                result = result.replace(dateFormatMatcher.group(), formattedValue);
            }
        }

        var matcher = PARAM_PATTERN.matcher(result);

        while (matcher.find()) {
            var paramName = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
            var paramValue = params.get(paramName);

            if (paramValue != null) {
                var replacement = (String)null;
                var isDirectReplace = matcher.group(1) != null;
                
                if (isDirectReplace) {
                    replacement = String.valueOf(paramValue);
                } else {
                    replacement = formatParamValue(paramValue);
                }
                result = result.replace(matcher.group(), replacement);
            }
        }

        return result;
    }

    private String formatParamValue(Object value) {
        if (value == null) {
            return "NULL";
        }

        if (value instanceof String) {
            return "'" + escapeSql((String) value) + "'";
        }

        if (value instanceof java.time.LocalDateTime) {
            return "'" + ((java.time.LocalDateTime) value)
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "'";
        }

        if (value instanceof java.time.LocalDate) {
            return "'" + ((java.time.LocalDate) value)
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) + "'";
        }

        if (value instanceof java.util.Date) {
            var sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            return "'" + sdf.format((java.util.Date) value) + "'";
        }

        if (value instanceof List) {
            var list = (List<?>) value;
            var sb = new StringBuilder();
            for (var i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(",");
                var item = list.get(i);
                if (item instanceof String) {
                    sb.append("'").append(escapeSql(String.valueOf(item))).append("'");
                } else if (item == null) {
                    sb.append("NULL");
                } else {
                    sb.append(item);
                }
            }
            return sb.toString();
        }

        if (value.getClass().isArray()) {
            var array = (Object[]) value;
            var sb = new StringBuilder();
            for (var i = 0; i < array.length; i++) {
                if (i > 0) sb.append(",");
                var item = array[i];
                if (item instanceof String) {
                    sb.append("'").append(escapeSql(String.valueOf(item))).append("'");
                } else if (item == null) {
                    sb.append("NULL");
                } else {
                    sb.append(item);
                }
            }
            return sb.toString();
        }

        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }

        return "'" + escapeSql(String.valueOf(value)) + "'";
    }

    private String escapeSql(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("'", "''")
                .replace("\\", "\\\\")
                .replace("\0", "\\0")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    public static class BiQueryResult {
        private List<Map<String, Object>> data;
        private long total;
        private long executionTime;
        private List<String> columns;

        public BiQueryResult() {
        }

        public BiQueryResult(List<Map<String, Object>> data, long total, long executionTime) {
            this.data = data;
            this.total = total;
            this.executionTime = executionTime;
        }

        public List<Map<String, Object>> getData() {
            return data;
        }

        public void setData(List<Map<String, Object>> data) {
            this.data = data;
        }

        public long getTotal() {
            return total;
        }

        public void setTotal(long total) {
            this.total = total;
        }

        public long getExecutionTime() {
            return executionTime;
        }

        public void setExecutionTime(long executionTime) {
            this.executionTime = executionTime;
        }

        public List<String> getColumns() {
            return columns;
        }

        public void setColumns(List<String> columns) {
            this.columns = columns;
        }
    }
}
