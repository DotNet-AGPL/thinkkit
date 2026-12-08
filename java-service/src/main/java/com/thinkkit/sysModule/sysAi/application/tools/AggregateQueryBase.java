package com.thinkkit.sysModule.sysAi.application.tools;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.github.yulichang.base.MPJBaseMapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.BaseEntity;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * 聚合查询基类：统一的 scope / 过滤 / 投影 / 排序 / 去重 / 分组。
 * <p>对齐 dotnet-service 的 AggregateQueryBase 语义。</p>
 */
public abstract class AggregateQueryBase<T extends BaseEntity> implements AggregateQuery {

    /** 单次查询最多载入的行数（防止无过滤全表扫描） */
    private static final int MAX_SCAN_ROWS = 5000;

    private static final String SEPARATOR = "\u0001";

    protected final MPJBaseMapper<T> mapper;

    protected AggregateQueryBase(MPJBaseMapper<T> mapper) {
        this.mapper = mapper;
    }

    /** 可投影字段（字段名 → 取值函数） */
    protected abstract Map<String, Function<T, Object>> projectors();

    /** 可过滤文本字段 */
    protected Map<String, SFunction<T, ?>> textFilters() {
        return Map.of();
    }

    /** 可过滤日期字段（配合 From / To 后缀） */
    protected Map<String, SFunction<T, ?>> dateFilters() {
        return Map.of();
    }

    /** 可过滤数字字段 */
    protected Map<String, SFunction<T, ?>> numberFilters() {
        return Map.of();
    }

    /** 枚举 / 布尔字段过滤 */
    protected Map<String, ValueFilter<T>> fieldFilters() {
        return Map.of();
    }

    /** 可聚合指标（显式登记：sum: 只认这里的字段） */
    protected Map<String, Function<T, ? extends Number>> metricFields() {
        return Map.of();
    }

    /** 默认返回字段 */
    protected abstract List<String> defaultFields();

    /** 聚合语义说明 */
    protected String note() {
        return null;
    }

    /** 数据源附加条件（如“在线用户”只取未登出且登录成功的会话） */
    protected void applySource(MPJLambdaWrapper<T> wrapper) {
        // 默认无附加条件
    }

    /** 实体类型（供调试/审计使用） */
    protected Class<? extends BaseEntity> entityType() {
        return null;
    }

    @Override
    public AggregateQueryResult query(AggregateQueryRequest request, int maxRows) {
        var actual = request == null ? new AggregateQueryRequest() : request;
        var scope = parseScope(actual.getScope());
        var filters = actual.getFilters() == null ? Map.<String, String>of() : actual.getFilters();

        if (scope != QueryScope.CURRENT && filters.isEmpty()) {
            throw new QueryValidationException("NEEDS_FILTERS",
                    "查历史（all/asOf）必须至少带一个过滤条件，避免全表扫描",
                    "例如 filters={\"code\":\"XXX\"} 或 日期字段From/To");
        }

        var asOf = scope == QueryScope.AS_OF ? actual.asOfTime() : null;
        if (scope == QueryScope.AS_OF && asOf == null) {
            throw new QueryValidationException("MISSING_AS_OF", "scope=asOf 时必须提供 asOf 时间",
                    "格式：2026-01-01T00:00:00");
        }

        var offset = Math.max(0, actual.getOffset() == null ? 0 : actual.getOffset());
        var limit = Math.min(Math.max(actual.getLimit() == null ? maxRows : actual.getLimit(), 1), maxRows);

        var scopeWrapper = scopeWrapper(scope, asOf);

        if ((actual.getGroupBy() != null && !actual.getGroupBy().isBlank())
                || (actual.getMetrics() != null && !actual.getMetrics().isEmpty())) {
            return group(scopeWrapper, scope, actual, offset, limit, filters);
        }

        var fields = resolveFields(actual.getFields());

        var countWrapper = scopeWrapper(scope, asOf);
        applyFilters(countWrapper, filters);
        var totalCount = mapper.selectCount(countWrapper);

        var scanWrapper = scopeWrapper(scope, asOf);
        applyFilters(scanWrapper, filters);
        scanWrapper.last("LIMIT " + MAX_SCAN_ROWS);
        List<T> scanned = mapper.selectList(scanWrapper);
        var scanCapped = scanned.size() >= MAX_SCAN_ROWS;

        List<T> candidates = scanned;
        if (Boolean.TRUE.equals(actual.getDistinct())) {
            var seen = new LinkedHashSet<String>();
            var distinct = new ArrayList<T>();
            for (var row : scanned) {
                if (seen.add(projectKey(row, fields))) {
                    distinct.add(row);
                }
            }
            candidates = distinct;
        }

        var ordered = orderRows(candidates, actual.getOrderBy());
        var page = ordered.stream().skip(offset).limit(limit).toList();

        long total = Boolean.TRUE.equals(actual.getDistinct()) ? ordered.size() : totalCount;
        total = Math.max(total, (long) offset + page.size());

        Integer aggregateTotal = null;
        String hint = null;
        if (total == 0) {
            var baseCount = mapper.selectCount(scopeWrapper);
            aggregateTotal = baseCount == null ? 0 : baseCount.intValue();
            hint = aggregateTotal > 0
                    ? "当前过滤条件命中 0 条；该聚合在 " + scope.name().toLowerCase(Locale.ROOT)
                      + " 范围内共 " + aggregateTotal + " 条。请勿反复调整条件试探，确认后再作答或放宽条件。"
                    : "该聚合没有任何数据，换聚合或直接作答。";
        }

        var result = AggregateQueryResult.of(name(), scope.name().toLowerCase(Locale.ROOT));
        result.setFields(fields);
        result.setCount(page.size());
        result.setTotal((int) total);
        result.setOffset(offset);
        result.setHasMore((long) offset + page.size() < total);
        result.setScanCapped(scanCapped);
        result.setAggregateTotal(aggregateTotal);
        result.setHint(hint);
        result.setNote(note());
        result.setRows(page.stream().map(row -> project(row, fields)).toList());
        return result;
    }

    // ==================== 内部实现 ====================

    private enum QueryScope {
        CURRENT, ALL, AS_OF
    }

    private static QueryScope parseScope(String value) {
        if (value == null || value.isBlank() || "current".equalsIgnoreCase(value.trim())) {
            return QueryScope.CURRENT;
        }
        if ("all".equalsIgnoreCase(value.trim())) {
            return QueryScope.ALL;
        }
        if ("asof".equalsIgnoreCase(value.trim())) {
            return QueryScope.AS_OF;
        }
        throw new QueryValidationException("INVALID_SCOPE", "scope 只能是 current / all / asOf");
    }

    private MPJLambdaWrapper<T> scopeWrapper(QueryScope scope, LocalDateTime asOf) {
        var wrapper = new MPJLambdaWrapper<T>();
        switch (scope) {
            case CURRENT -> wrapper.apply("valid_to IS NULL");
            case ALL ->
                // 显式引用 valid_to，避免 SCD2 拦截器再追加“仅当前版本”
                    wrapper.apply("(valid_to IS NULL OR valid_to IS NOT NULL)");
            case AS_OF -> wrapper
                    .apply("valid_from <= {0}", asOf)
                    .apply("(valid_to IS NULL OR valid_to > {0})", asOf);
        }
        applySource(wrapper);
        return wrapper;
    }

    private void applyFilters(MPJLambdaWrapper<T> wrapper, Map<String, String> filters) {
        for (var entry : filters.entrySet()) {
            var key = entry.getKey() == null ? "" : entry.getKey().trim();
            var value = entry.getValue() == null ? "" : entry.getValue().trim();

            if (tryApplyDateRange(wrapper, key, value)) {
                continue;
            }

            var textColumn = find(textFilters(), key);
            if (textColumn != null) {
                applyTextFilter(wrapper, textColumn, value);
                continue;
            }

            var numberColumn = find(numberFilters(), key);
            if (numberColumn != null) {
                int number;
                try {
                    number = Integer.parseInt(value);
                } catch (NumberFormatException ex) {
                    throw new QueryValidationException("INVALID_NUMBER", "字段 " + key + " 需要整数", "当前值：" + value);
                }
                wrapper.eq(numberColumn, number);
                continue;
            }

            var fieldFilter = find(fieldFilters(), key);
            if (fieldFilter != null) {
                wrapper.eq(fieldFilter.column(), fieldFilter.parser().apply(value));
                continue;
            }

            throw new QueryValidationException("UNKNOWN_FILTER", "未知的过滤字段：" + key, "可用：" + filterHelp());
        }
    }

    private boolean tryApplyDateRange(MPJLambdaWrapper<T> wrapper, String key, String value) {
        for (var suffix : new String[]{"From", "To"}) {
            if (!key.toLowerCase(Locale.ROOT).endsWith(suffix.toLowerCase(Locale.ROOT))) {
                continue;
            }

            var fieldName = key.substring(0, key.length() - suffix.length());
            var dateColumn = find(dateFilters(), fieldName);
            if (dateColumn == null) {
                continue;
            }

            LocalDateTime date;
            try {
                date = LocalDateTime.parse(value);
            } catch (DateTimeParseException ex) {
                throw new QueryValidationException("INVALID_DATE", "字段 " + fieldName + " 需要日期时间", "当前值：" + value);
            }

            if ("From".equalsIgnoreCase(suffix)) {
                wrapper.ge(dateColumn, date);
            } else {
                wrapper.le(dateColumn, date);
            }
            return true;
        }
        return false;
    }

    private void applyTextFilter(MPJLambdaWrapper<T> wrapper, SFunction<T, ?> column, String value) {
        var contains = value.startsWith("~");
        var target = contains ? value.substring(1) : value;

        if (target.isEmpty()) {
            throw new QueryValidationException("EMPTY_FILTER_VALUE", "过滤值不能为空", "文本精确匹配，~ 前缀表示包含");
        }

        if (contains) {
            wrapper.like(column, target);
        } else {
            wrapper.eq(column, target);
        }
    }

    private String filterHelp() {
        var keys = new LinkedHashSet<String>();
        keys.addAll(textFilters().keySet());
        keys.addAll(numberFilters().keySet());
        keys.addAll(fieldFilters().keySet());
        keys.addAll(dateFilters().keySet());
        return keys.stream().sorted().reduce((a, b) -> a + "、" + b).orElse("")
               + "（日期字段可加 From / To 后缀）";
    }

    private AggregateQueryResult group(MPJLambdaWrapper<T> scopeWrapper,
                                       QueryScope scope,
                                       AggregateQueryRequest request,
                                       int offset,
                                       int limit,
                                       Map<String, String> filters) {
        var groupField = request.getGroupBy() == null ? "" : request.getGroupBy().trim();
        if (groupField.isEmpty()) {
            throw new QueryValidationException("MISSING_GROUP_BY", "分组聚合必须提供 groupBy");
        }

        var projector = find(projectors(), groupField);
        if (projector == null) {
            throw new QueryValidationException("UNKNOWN_GROUP_FIELD", "未知的分组字段：" + groupField,
                    "可用：" + String.join("、", projectors().keySet()));
        }

        var metrics = request.getMetrics() == null || request.getMetrics().isEmpty()
                ? List.of("count")
                : request.getMetrics();

        var scanWrapper = scopeWrapper(scope, request.asOfTime());
        applyFilters(scanWrapper, filters);
        scanWrapper.last("LIMIT " + MAX_SCAN_ROWS);
        List<T> scanned = mapper.selectList(scanWrapper);
        var scanCapped = scanned.size() >= MAX_SCAN_ROWS;

        var grouped = new LinkedHashMap<String, List<T>>();
        for (var row : scanned) {
            var value = projector.apply(row);
            var key = value == null ? "(空)" : value.toString();
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }

        var groups = grouped.entrySet().stream()
                .map(entry -> {
                    var row = AggregateQueryResult.row();
                    row.put("key", entry.getKey());
                    row.put("count", entry.getValue().size());
                    row.putAll(buildMetrics(entry.getValue(), metrics));
                    return row;
                })
                .sorted(Comparator.comparingInt((Map<String, Object> r) -> (Integer) r.get("count")).reversed())
                .toList();

        var page = groups.stream().skip(offset).limit(limit).toList();

        Integer aggregateTotal = null;
        String hint = null;
        if (groups.isEmpty()) {
            var baseCount = mapper.selectCount(scopeWrapper);
            aggregateTotal = baseCount == null ? 0 : baseCount.intValue();
            hint = aggregateTotal > 0
                    ? "当前过滤条件命中 0 条；该聚合在当前范围共 " + aggregateTotal + " 条。请勿反复调整条件试探。"
                    : "该聚合没有任何数据，换聚合或直接作答。";
        }

        var result = AggregateQueryResult.of(name(), scope.name().toLowerCase(Locale.ROOT));
        result.setGroupBy(groupField);
        result.setCount(page.size());
        result.setTotal(groups.size());
        result.setOffset(offset);
        result.setHasMore(offset + page.size() < groups.size());
        result.setScanCapped(scanCapped);
        result.setAggregateTotal(aggregateTotal);
        result.setHint(hint);
        result.setNote(note());
        result.setRows(page);
        return result;
    }

    protected Map<String, Object> buildMetrics(List<T> rows, List<String> metrics) {
        var result = new LinkedHashMap<String, Object>();

        for (var metric : metrics) {
            if (metric == null) {
                continue;
            }
            if ("count".equalsIgnoreCase(metric)) {
                result.put("count", rows.size());
                continue;
            }

            if (!metric.toLowerCase(Locale.ROOT).startsWith("sum:")) {
                throw new QueryValidationException("UNSUPPORTED_METRIC", "不支持的指标：" + metric,
                        "metrics 仅支持 count 或 sum:字段名");
            }

            // 只认显式登记的可求和字段（与 .NET 端 MetricFields 语义一致）
            var field = metric.substring(4).trim();
            var metricField = find(metricFields(), field);
            if (metricField == null) {
                throw new QueryValidationException("UNSUPPORTED_METRIC", "字段 " + field + " 不支持求和",
                        "可用字段：" + String.join("、", metricFields().keySet()));
            }

            var sum = rows.stream()
                    .map(metricField)
                    .filter(java.util.Objects::nonNull)
                    .mapToDouble(value -> value.doubleValue())
                    .sum();
            result.put("sum:" + field, Math.round(sum * 100.0) / 100.0);
        }

        return result;
    }

    private List<String> resolveFields(List<String> requested) {
        var fields = requested != null && !requested.isEmpty() ? requested : defaultFields();

        var valid = fields.stream()
                .filter(field -> find(projectors(), field) != null || isTraceField(field))
                .toList();

        if (valid.isEmpty()) {
            throw new QueryValidationException("EMPTY_FIELDS",
                    "没有可返回的字段：" + String.join(", ", fields),
                    "可用：" + String.join("、", projectors().keySet()));
        }

        return valid;
    }

    private static boolean isTraceField(String name) {
        return "validFrom".equals(name) || "validTo".equals(name) || "deleted".equals(name) || "uid".equals(name);
    }

    private List<T> orderRows(List<T> rows, String orderBy) {
        if (orderBy == null || orderBy.isBlank()) {
            return rows;
        }

        var desc = orderBy.startsWith("-");
        var field = desc ? orderBy.substring(1) : orderBy;
        var projector = find(projectors(), field);
        if (projector == null) {
            return rows;
        }

        Comparator<T> comparator = Comparator.comparing(
                row -> comparableValue(projector.apply(row)),
                Comparator.nullsLast(Comparator.naturalOrder()));

        return desc ? rows.stream().sorted(comparator.reversed()).toList() : rows.stream().sorted(comparator).toList();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Comparable comparableValue(Object value) {
        if (value instanceof Comparable comparable) {
            return comparable;
        }
        return value == null ? null : value.toString();
    }

    private Map<String, Object> project(T row, List<String> fields) {
        var result = new LinkedHashMap<String, Object>();
        for (var field : fields) {
            result.put(field, switch (field) {
                case "validFrom" -> row.getValidFrom();
                case "validTo" -> row.getValidTo();
                case "deleted" -> row.getDeleted();
                case "uid" -> row.getUid();
                default -> {
                    var projector = find(projectors(), field);
                    yield projector == null ? null : projector.apply(row);
                }
            });
        }
        return result;
    }

    private String projectKey(T row, List<String> fields) {
        var projected = project(row, fields);
        var builder = new StringBuilder();
        for (var field : fields) {
            var value = projected.get(field);
            builder.append(value == null ? "" : value.toString()).append(SEPARATOR);
        }
        return builder.toString();
    }

    /** 大小写不敏感的 Map 查找 */
    private static <V> V find(Map<String, V> map, String key) {
        var direct = map.get(key);
        if (direct != null) {
            return direct;
        }
        for (var entry : map.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
