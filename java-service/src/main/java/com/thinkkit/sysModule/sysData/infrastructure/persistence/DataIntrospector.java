package com.thinkkit.sysModule.sysData.infrastructure.persistence;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysData.domain.DataAdminConstants;
import com.thinkkit.sysModule.sysData.domain.DataMasker;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableColumn;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableDetail;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableIndex;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableRows;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableRowsQuery;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SQLite 结构/数据读取实现（只读）。
 * <p>所有表名/列名都先经存在性校验并做标识符转义，值一律参数化。</p>
 * <p>其它数据库（PostgreSQL）暂不支持。</p>
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DataIntrospector {

    private final JdbcTemplate jdbcTemplate;

    private final DataSource dataSource;

    /**
     * 表列表（含行数、列数、拉链标记、中文说明）。
     */
    public List<TableSummary> getTables() {
        requireSqlite();

        var names = jdbcTemplate.queryForList(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
                String.class);

        var tableComments = loadTableComments();
        var result = new ArrayList<TableSummary>(names.size());

        for (var name : names) {
            var columns = readColumns(name, Map.of());
            result.add(new TableSummary(
                    name,
                    tableComments.get(name),
                    countRows(name, "", List.of()),
                    columns.size(),
                    isScd2(columns)));
        }

        return result;
    }

    /**
     * 表详情（列 / 索引 / DDL）。
     */
    public TableDetail getTable(String tableName) {
        requireSqlite();

        var ddl = findDdl(tableName);
        if (ddl == null) {
            throw new BusinessException(404, "表 " + tableName + " 不存在");
        }

        var comments = loadColumnComments(tableName);
        var columns = readColumns(tableName, comments);

        return new TableDetail(
                tableName,
                loadTableComments().get(tableName),
                ddl,
                isScd2(columns),
                columns.stream().map(TableColumn::name).toList(),
                columns,
                readIndexes(tableName));
    }

    /**
     * 分页读取表数据。
     */
    public TableRows queryRows(TableRowsQuery query) {
        requireSqlite();

        var tableName = query.tableName();
        if (findDdl(tableName) == null) {
            throw new BusinessException(404, "表 " + tableName + " 不存在");
        }

        var columns = readColumns(tableName, loadColumnComments(tableName));
        var scd2 = isScd2(columns);

        var page = query.safePage();
        var size = query.safeSize();

        var where = new ArrayList<String>();
        var args = new ArrayList<Object>();

        if (scd2 && !query.withHistory()) {
            where.add(quote("valid_to") + " IS NULL");
        }

        if (query.keyword() != null && !query.keyword().isBlank()) {
            var searchable = columns.stream()
                    .filter(column -> !column.sensitive())
                    .filter(column -> isTextColumn(column.dataType()))
                    .map(TableColumn::name)
                    .toList();

            if (!searchable.isEmpty()) {
                var like = searchable.stream()
                        .map(column -> "CAST(" + quote(column) + " AS TEXT) LIKE ? ESCAPE '\\'")
                        .toList();
                where.add("(" + String.join(" OR ", like) + ")");
                args.add("%" + escapeLike(query.keyword().strip()) + "%");
            }
        }

        var whereSql = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        var orderColumn = resolveOrderColumn(columns, query.orderBy());

        var sql = new StringBuilder()
                .append("SELECT * FROM ").append(quote(tableName))
                .append(whereSql);

        if (orderColumn != null) {
            sql.append(" ORDER BY ").append(quote(orderColumn)).append(query.desc() ? " DESC" : " ASC");
        }

        sql.append(" LIMIT ? OFFSET ?");

        var startedAt = System.currentTimeMillis();
        var total = countRows(tableName, whereSql, args);

        var queryArgs = new ArrayList<>(args);
        queryArgs.add(size);
        queryArgs.add((page - 1) * size);

        var rows = jdbcTemplate.queryForList(sql.toString(), queryArgs.toArray())
                .stream()
                .map(row -> toDisplayRow(row, columns))
                .toList();

        return new TableRows(
                tableName,
                columns.stream().map(TableColumn::name).toList(),
                rows,
                total,
                page,
                size,
                System.currentTimeMillis() - startedAt,
                query.withHistory());
    }

    /**
     * 是否拉链（SCD2）表。
     */
    public boolean isScd2(String tableName) {
        requireSqlite();
        if (findDdl(tableName) == null) {
            return false;
        }
        return isScd2(readColumns(tableName, Map.of()));
    }

    // ==================== 内部实现 ====================

    private void requireSqlite() {
        try (Connection connection = dataSource.getConnection()) {
            var product = connection.getMetaData().getDatabaseProductName();
            if (product == null || !product.toLowerCase(Locale.ROOT).contains("sqlite")) {
                throw new BusinessException(400, "数据管理当前仅支持 SQLite 数据库");
            }
        } catch (SQLException ex) {
            throw new BusinessException(500, "读取数据库信息失败：" + ex.getMessage());
        }
    }

    private String findDdl(String tableName) {
        var result = jdbcTemplate.queryForList(
                "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = ?",
                String.class, tableName);
        return result.isEmpty() ? null : result.getFirst();
    }

    private long countRows(String tableName, String whereSql, List<Object> args) {
        var sql = "SELECT COUNT(*) FROM " + quote(tableName) + whereSql;
        var result = jdbcTemplate.queryForObject(sql, Long.class, args.toArray());
        return result == null ? 0L : result;
    }

    private List<TableColumn> readColumns(String tableName, Map<String, String> comments) {
        var rows = jdbcTemplate.queryForList("PRAGMA table_info(" + quote(tableName) + ")");
        var columns = new ArrayList<TableColumn>(rows.size());

        for (var row : rows) {
            var name = String.valueOf(get(row, "name"));
            var dataType = get(row, "type") == null ? "" : String.valueOf(get(row, "type"));
            var notNull = toInt(get(row, "notnull")) == 1;
            var primaryKey = toInt(get(row, "pk")) > 0;
            var defaultValue = get(row, "dflt_value") == null ? null : String.valueOf(get(row, "dflt_value"));

            columns.add(new TableColumn(
                    name,
                    dataType,
                    notNull,
                    primaryKey,
                    defaultValue,
                    comments.get(name),
                    DataMasker.isSensitive(name)));
        }

        return columns;
    }

    private List<TableIndex> readIndexes(String tableName) {
        var indexes = new ArrayList<TableIndex>();
        var indexRows = jdbcTemplate.queryForList("PRAGMA index_list(" + quote(tableName) + ")");

        for (var row : indexRows) {
            var name = get(row, "name") == null ? null : String.valueOf(get(row, "name"));
            if (name == null) {
                continue;
            }

            var unique = toInt(get(row, "unique")) == 1;
            var columns = new ArrayList<String>();

            for (var columnRow : jdbcTemplate.queryForList("PRAGMA index_info(" + quote(name) + ")")) {
                var columnName = get(columnRow, "name");
                if (columnName != null) {
                    columns.add(String.valueOf(columnName));
                }
            }

            indexes.add(new TableIndex(name, unique, columns));
        }

        return indexes;
    }

    private Map<String, String> loadTableComments() {
        var comments = new LinkedHashMap<String, String>();
        var rows = jdbcTemplate.queryForList("""
                SELECT table_name AS table_name, entity_desc AS entity_desc
                FROM sys_entity_meta
                WHERE deleted = 0 AND valid_to IS NULL AND entity_desc IS NOT NULL AND entity_desc <> ''
                """);

        for (var row : rows) {
            var tableName = get(row, "table_name");
            var comment = get(row, "entity_desc");
            if (tableName == null || comment == null) {
                continue;
            }
            comments.putIfAbsent(String.valueOf(tableName), String.valueOf(comment));
        }

        return comments;
    }

    private Map<String, String> loadColumnComments(String tableName) {
        var comments = new LinkedHashMap<String, String>();
        var rows = jdbcTemplate.queryForList("""
                SELECT column_name AS column_name, field_desc AS field_desc
                FROM sys_entity_meta
                WHERE deleted = 0 AND valid_to IS NULL AND table_name = ?
                  AND field_desc IS NOT NULL AND field_desc <> ''
                """, tableName);

        for (var row : rows) {
            var columnName = get(row, "column_name");
            var comment = get(row, "field_desc");
            if (columnName == null || comment == null) {
                continue;
            }
            comments.putIfAbsent(String.valueOf(columnName), String.valueOf(comment));
        }

        return comments;
    }

    private static Map<String, String> toDisplayRow(Map<String, Object> row, List<TableColumn> columns) {
        var display = new LinkedHashMap<String, String>(columns.size());
        for (var column : columns) {
            display.put(column.name(), DataMasker.display(column.name(), get(row, column.name())));
        }
        return display;
    }

    private static String resolveOrderColumn(List<TableColumn> columns, String orderBy) {
        if (orderBy != null && !orderBy.isBlank()) {
            for (var column : columns) {
                if (column.name().equalsIgnoreCase(orderBy)) {
                    return column.name();
                }
            }
        }

        for (var column : columns) {
            if ("id".equalsIgnoreCase(column.name())) {
                return column.name();
            }
        }

        return columns.isEmpty() ? null : columns.getFirst().name();
    }

    private static boolean isScd2(List<TableColumn> columns) {
        var hasUid = columns.stream().anyMatch(column -> "uid".equalsIgnoreCase(column.name()));
        var hasValidTo = columns.stream().anyMatch(column -> "valid_to".equalsIgnoreCase(column.name()));
        return hasUid && hasValidTo;
    }

    private static boolean isTextColumn(String dataType) {
        if (dataType == null || dataType.isBlank()) {
            return true;
        }
        var upper = dataType.toUpperCase(Locale.ROOT);
        return upper.contains("CHAR") || upper.contains("TEXT") || upper.contains("CLOB");
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /**
     * SQLite 标识符转义（仅用于已校验存在的表名/列名）。
     */
    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static Object get(Map<String, Object> row, String key) {
        for (var entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static int toInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }
}
