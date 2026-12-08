package com.thinkkit.util.sqlparse;

import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.update.Update;
import net.sf.jsqlparser.util.TablesNamesFinder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SQL解析器 - JSqlParser 4.9 兼容版本
 * 使用 JSqlParser 解析INSERT、UPDATE、DELETE语句，支持批量操作
 */
@Slf4j
@Component
public class MyBatisSqlParser {

    /**
     * 解析SQL语句
     *
     * @param sql SQL语句
     * @return 解析结果
     */
    public SqlParseResult parse(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return null;
        }

        try {
            var statement = CCJSqlParserUtil.parse(sql);

            if (statement instanceof Insert insert) {
                return parseInsert(insert, sql);
            } else if (statement instanceof Update update) {
                return parseUpdate(update, sql);
            } else if (statement instanceof Delete delete) {
                return parseDelete(delete, sql);
            }

            log.debug("不支持的SQL类型: {}", statement.getClass().getSimpleName());
            return null;

        } catch (JSQLParserException e) {
            log.error("SQL解析失败: {}", sql, e);
            return null;
        }
    }

    /**
     * 解析INSERT语句 - JSqlParser 4.9 API
     * 支持单条和批量 INSERT
     */
    private SqlParseResult parseInsert(Insert insert, String originalSql) {
        var table = insert.getTable();
        var tableName = table != null ? table.getName() : null;

        var columns = insert.getColumns();
        var columnNames = columns != null ?
                columns.stream().map(Column::getColumnName).toList() : List.<String>of();

        var batchOperations = new ArrayList<SqlParseResult.SingleOperation>();
        var isBatch = false;

        // 通过原始 SQL 判断是否是批量 INSERT
        var valuesCount = countValuesClauses(originalSql);
        isBatch = valuesCount > 1;

        // JSqlParser 4.9: 使用 getValues() 获取 Values 对象
        if (insert.getValues() != null) {
            var values = insert.getValues();
            var exprList = values.getExpressions();
            if (exprList instanceof ExpressionList<?> expressionList) {
                @SuppressWarnings("unchecked")
                var expressions = (List<Expression>) expressionList.getExpressions();

                // JSqlParser 4.9: 处理 Parenthesis 表达式（括号表达式）
                var extractedValues = (List<Object>) null;
                if (expressions.size() == 1 && expressions.get(0) instanceof net.sf.jsqlparser.expression.Parenthesis parenthesis) {
                    // 展开括号内的表达式
                    var innerExpr = parenthesis.getExpression();
                    if (innerExpr instanceof net.sf.jsqlparser.expression.operators.relational.ExpressionList<?> innerExprList) {
                        @SuppressWarnings("unchecked")
                        var innerExpressions = (List<Expression>) innerExprList.getExpressions();
                        extractedValues = extractValues(innerExpressions);
                    } else {
                        extractedValues = List.of(extractValue(innerExpr));
                    }
                } else {
                    extractedValues = extractValues(expressions);
                }

                var pkValue = extractPrimaryKeyValue(columnNames, extractedValues);
                batchOperations.add(SqlParseResult.SingleOperation.builder()
                        .primaryKeyValue(pkValue)
                        .columns(columnNames)
                        .values(extractedValues)
                        .build());

                // 如果是批量 INSERT，为其他记录创建占位操作
                if (isBatch && valuesCount > batchOperations.size()) {
                    for (var i = batchOperations.size(); i < valuesCount; i++) {
                        batchOperations.add(SqlParseResult.SingleOperation.builder()
                                .primaryKeyValue(null)
                                .columns(columnNames)
                                .values(List.of())
                                .build());
                    }
                }
            }
        } else if (insert.getSelect() != null) {
            // INSERT INTO ... SELECT ...
            batchOperations.add(SqlParseResult.SingleOperation.builder()
                    .columns(columnNames)
                    .build());
        }

        return SqlParseResult.builder()
                .sqlType("INSERT")
                .tableName(tableName)
                .batchOperation(isBatch)
                .batchSize(batchOperations.size())
                .batchOperations(isBatch ? batchOperations : null)
                .singleOperation(isBatch ? null : batchOperations.get(0))
                .originalSql(originalSql)
                .build();
    }

    /**
     * 计算 SQL 中 VALUES 子句的数量（用于判断批量 INSERT）
     * 批量 INSERT 格式: INSERT INTO ... VALUES (...), (...), (...)
     */
    private int countValuesClauses(String sql) {
        if (sql == null) return 0;

        var upperSql = sql.toUpperCase().trim();

        // 找到 VALUES 关键字位置
        var valuesIndex = upperSql.indexOf("VALUES");
        if (valuesIndex == -1) {
            valuesIndex = upperSql.indexOf("VALUE");
        }
        if (valuesIndex == -1) return 0;

        // 从 VALUES 之后开始计算顶层括号组数量
        var count = 0;
        var parenDepth = 0;

        for (var i = valuesIndex; i < sql.length(); i++) {
            var c = sql.charAt(i);
            if (c == '(') {
                if (parenDepth == 0) {
                    count++;
                }
                parenDepth++;
            } else if (c == ')') {
                parenDepth--;
            }
        }

        return count;
    }

    /**
     * 解析UPDATE语句 - JSqlParser 4.9 API
     */
    private SqlParseResult parseUpdate(Update update, String originalSql) {
        var table = update.getTable();
        var tableName = table != null ? table.getName() : null;

        // 解析SET子句 - JSqlParser 4.9: UpdateSet API 更新
        var updateSets = update.getUpdateSets();
        var setColumns = new LinkedHashMap<String, Object>();

        for (var updateSet : updateSets) {
            var columns = updateSet.getColumns();
            // JSqlParser 4.9: getValues() 返回 ExpressionList
            var valuesList = updateSet.getValues();
            @SuppressWarnings("unchecked")
            var values = valuesList != null ?
                    valuesList.<Expression>getExpressions() : List.<Expression>of();

            for (var i = 0; i < columns.size() && i < values.size(); i++) {
                var column = columns.get(i);
                if (column != null) {
                    var columnName = column.getColumnName();
                    var value = extractValue(values.get(i));
                    setColumns.put(columnName, value);
                }
            }
        }

        // 解析WHERE条件
        var whereExpression = update.getWhere();
        var whereClause = whereExpression != null ? whereExpression.toString() : null;
        var whereConditions = parseWhereConditions(whereExpression);

        // 检查是否是批量更新
        var isBatch = isBatchUpdate(whereExpression);

        var batchOperations = new ArrayList<SqlParseResult.SingleOperation>();

        if (isBatch && whereConditions.containsKey("id_in_list")) {
            @SuppressWarnings("unchecked")
            var idList = (List<Object>) whereConditions.get("id_in_list");
            for (var id : idList) {
                batchOperations.add(SqlParseResult.SingleOperation.builder()
                        .primaryKeyValue(id)
                        .primaryKeyColumn("id")
                        .setColumns(setColumns)
                        .whereClause("id = " + id)
                        .whereConditions(Map.of("id", id))
                        .build());
            }
        } else {
            var pkValue = whereConditions.get("id");
            batchOperations.add(SqlParseResult.SingleOperation.builder()
                    .primaryKeyValue(pkValue)
                    .primaryKeyColumn("id")
                    .setColumns(setColumns)
                    .whereClause(whereClause)
                    .whereConditions(whereConditions)
                    .build());
        }

        return SqlParseResult.builder()
                .sqlType("UPDATE")
                .tableName(tableName)
                .batchOperation(isBatch)
                .batchSize(batchOperations.size())
                .batchOperations(isBatch ? batchOperations : null)
                .singleOperation(isBatch ? null : batchOperations.get(0))
                .originalSql(originalSql)
                .build();
    }

    /**
     * 解析DELETE语句
     */
    private SqlParseResult parseDelete(Delete delete, String originalSql) {
        var table = delete.getTable();
        var tableName = table != null ? table.getName() : null;

        // 解析WHERE条件
        var whereExpression = delete.getWhere();
        var whereClause = whereExpression != null ? whereExpression.toString() : null;
        var whereConditions = parseWhereConditions(whereExpression);

        // 检查是否是批量删除
        var isBatch = isBatchDelete(whereExpression);

        var batchOperations = new ArrayList<SqlParseResult.SingleOperation>();

        if (isBatch && whereConditions.containsKey("id_in_list")) {
            @SuppressWarnings("unchecked")
            var idList = (List<Object>) whereConditions.get("id_in_list");
            for (var id : idList) {
                batchOperations.add(SqlParseResult.SingleOperation.builder()
                        .primaryKeyValue(id)
                        .primaryKeyColumn("id")
                        .whereClause("id = " + id)
                        .whereConditions(Map.of("id", id))
                        .build());
            }
        } else {
            var pkValue = whereConditions.get("id");
            batchOperations.add(SqlParseResult.SingleOperation.builder()
                    .primaryKeyValue(pkValue)
                    .primaryKeyColumn("id")
                    .whereClause(whereClause)
                    .whereConditions(whereConditions)
                    .build());
        }

        return SqlParseResult.builder()
                .sqlType("DELETE")
                .tableName(tableName)
                .batchOperation(isBatch)
                .batchSize(batchOperations.size())
                .batchOperations(isBatch ? batchOperations : null)
                .singleOperation(isBatch ? null : batchOperations.get(0))
                .originalSql(originalSql)
                .build();
    }

    /**
     * 提取值列表
     */
    private List<Object> extractValues(List<Expression> expressions) {
        var values = new ArrayList<Object>();
        for (var expr : expressions) {
            values.add(extractValue(expr));
        }
        return values;
    }

    /**
     * 提取单个值 - JSqlParser 4.9 兼容
     */
    private Object extractValue(Expression expression) {
        return switch (expression) {
            case StringValue stringValue -> stringValue.getValue();
            case LongValue longValue -> longValue.getValue();
            case net.sf.jsqlparser.expression.DoubleValue doubleValue -> doubleValue.getValue();
            case net.sf.jsqlparser.expression.NullValue nullValue -> null;
            default -> expression.toString();
        };
    }

    /**
     * 提取主键值
     */
    private Object extractPrimaryKeyValue(List<String> columnNames, List<Object> values) {
        var idIndex = -1;
        for (var i = 0; i < columnNames.size(); i++) {
            if ("id".equalsIgnoreCase(columnNames.get(i))) {
                idIndex = i;
                break;
            }
        }

        if (idIndex >= 0 && idIndex < values.size()) {
            return values.get(idIndex);
        }
        return values.isEmpty() ? null : values.get(0);
    }

    /**
     * 解析WHERE条件
     */
    private Map<String, Object> parseWhereConditions(Expression whereExpression) {
        var conditions = new LinkedHashMap<String, Object>();

        if (whereExpression == null) {
            return conditions;
        }

        parseExpression(whereExpression, conditions);

        return conditions;
    }

    /**
     * 递归解析表达式 - JSqlParser 4.9 兼容
     */
    private void parseExpression(Expression expression, Map<String, Object> conditions) {
        switch (expression) {
            case EqualsTo equalsTo -> {
                var leftExpression = equalsTo.getLeftExpression();
                var rightExpression = equalsTo.getRightExpression();

                if (leftExpression instanceof Column column) {
                    var columnName = column.getColumnName();
                    var value = extractValue(rightExpression);
                    conditions.put(columnName, value);
                }
            }
            case AndExpression andExpression -> {
                parseExpression(andExpression.getLeftExpression(), conditions);
                parseExpression(andExpression.getRightExpression(), conditions);
            }
            case net.sf.jsqlparser.expression.operators.relational.InExpression inExpression -> {
                var leftExpression = inExpression.getLeftExpression();
                if (leftExpression instanceof Column column) {
                    var columnName = column.getColumnName();
                    var itemsList = inExpression.getRightExpression();
                    if (itemsList instanceof ExpressionList<?> exprList) {
                        @SuppressWarnings("unchecked")
                        var expressions = (List<Expression>) exprList.getExpressions();
                        var values = new ArrayList<Object>();
                        for (var item : expressions) {
                            values.add(extractValue(item));
                        }
                        conditions.put(columnName + "_in_list", values);
                    }
                }
            }
            default -> {
                // 其他类型的表达式暂不处理
            }
        }
    }

    /**
     * 判断是否是批量更新
     */
    private boolean isBatchUpdate(Expression whereExpression) {
        if (whereExpression instanceof net.sf.jsqlparser.expression.operators.relational.InExpression inExpression) {
            var leftExpression = inExpression.getLeftExpression();
            if (leftExpression instanceof Column column) {
                return "id".equalsIgnoreCase(column.getColumnName());
            }
        }
        return false;
    }

    /**
     * 判断是否是批量删除
     */
    private boolean isBatchDelete(Expression whereExpression) {
        return isBatchUpdate(whereExpression);
    }

    /**
     * 判断是否是可记录的SQL类型
     */
    public boolean isLoggableSql(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return false;
        }
        var upperSql = sql.trim().toUpperCase();
        return upperSql.startsWith("INSERT") ||
               upperSql.startsWith("UPDATE") ||
               upperSql.startsWith("DELETE");
    }

    /**
     * 提取表名
     */
    public String extractTableName(String sql) {
        var result = parse(sql);
        return result != null ? result.getTableName() : null;
    }

    /**
     * 提取SQL中所有的表名 - JSqlParser 4.9 API
     */
    public List<String> extractAllTableNames(String sql) {
        try {
            var statement = CCJSqlParserUtil.parse(sql);
            var tablesNamesFinder = new TablesNamesFinder();
            var tableNames = tablesNamesFinder.getTableList(statement);
            return tableNames != null ? tableNames : List.of();
        } catch (JSQLParserException e) {
            log.error("提取表名失败: {}", sql, e);
            return List.of();
        }
    }
}
