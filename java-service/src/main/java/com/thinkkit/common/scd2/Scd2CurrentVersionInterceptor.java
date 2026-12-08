package com.thinkkit.common.scd2;

import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.toolkit.PluginUtils;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.relational.IsNullExpression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.select.FromItem;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.update.Update;
import org.apache.ibatis.executor.statement.StatementHandler;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * SCD2 当前版本过滤器
 *
 * <p>对所有「拉链表」（含 valid_to 列的实体表）的 SELECT / UPDATE / DELETE 自动追加
 * <c>valid_to IS NULL</c>，业务代码默认只看到当前版本；需要历史版本时显式书写 valid_to 条件即可（自动注入会跳过）。</p>
 *
 * <p>基于 <c>beforePrepare</c> 统一改写，此时分页/数据权限插件已完成 SQL 重写。</p>
 */
@Slf4j
public class Scd2CurrentVersionInterceptor implements InnerInterceptor {

    private static final String VALID_TO = "valid_to";


    @Override
    public void beforePrepare(StatementHandler sh, Connection connection, Integer transactionTimeout) {
        var boundSql = sh.getBoundSql();
        if (boundSql == null) {
            return;
        }
        var original = boundSql.getSql();
        if (original == null || original.isEmpty()) {
            return;
        }

        try {
            var statement = CCJSqlParserUtil.parse(original);
            var changed = false;

            if (statement instanceof Select select) {
                changed = processSelect(select);
            } else if (statement instanceof Update update) {
                changed = appendToWhere(update.getTable(), update.getWhere(), update::setWhere);
            } else if (statement instanceof Delete delete) {
                changed = appendToWhere(delete.getTable(), delete.getWhere(), delete::setWhere);
            }
            if (changed) {
                PluginUtils.mpBoundSql(boundSql).sql(statement.toString());
            }
        } catch (Exception e) {
            // 解析失败时保持原 SQL，避免影响业务
            log.warn("SCD2 版本条件注入跳过: {} sql={}", e.getMessage(), original);
        }
    }

    private boolean processSelect(Select select) {
        if (select instanceof PlainSelect plain) {
            return processPlainSelect(plain);
        }
        if (select instanceof SetOperationList setOperation) {
            var changed = false;
            for (var item : setOperation.getSelects()) {
                changed |= processSelect(item);
            }
            return changed;
        }
        if (select instanceof net.sf.jsqlparser.statement.select.ParenthesedSelect parenthesed) {
            return processSelect(parenthesed.getSelect());
        }
        return false;
    }

    private boolean processPlainSelect(PlainSelect plain) {
        if (whereHasValidTo(plain.getWhere())) {
            return false;
        }
        var tables = collectTables(plain.getFromItem(), plain.getJoins());
        Expression condition = null;
        var changed = false;
        for (var table : tables) {
            if (!isVersioned(table.getName())) {
                continue;
            }
            condition = and(condition, isNull(aliasOf(table)));
            changed = true;
        }
        if (!changed) {
            return false;
        }
        plain.setWhere(and(plain.getWhere(), condition));
        return true;
    }

    private boolean appendToWhere(Table table, Expression where, Consumer<Expression> setter) {
        if (table == null || !isVersioned(table.getName()) || whereHasValidTo(where)) {
            return false;
        }
        setter.accept(and(where, isNull(aliasOf(table))));
        return true;
    }

    private static boolean whereHasValidTo(Expression where) {
        return where != null && where.toString().toLowerCase(Locale.ROOT).contains(VALID_TO);
    }

    private static String aliasOf(Table table) {
        return table.getAlias() != null ? table.getAlias().getName() : table.getName();
    }

    private static List<Table> collectTables(FromItem fromItem, List<Join> joins) {
        var tables = new ArrayList<Table>();
        if (fromItem instanceof Table table) {
            tables.add(table);
        }
        if (joins != null) {
            for (var join : joins) {
                if (join.getRightItem() instanceof Table table) {
                    tables.add(table);
                }
            }
        }
        return tables;
    }

    private static IsNullExpression isNull(String tableAlias) {
        var expression = new IsNullExpression();
        expression.setLeftExpression(new Column(tableAlias + "." + VALID_TO));
        expression.setNot(false);
        return expression;
    }

    private static Expression and(Expression left, Expression right) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        return new AndExpression(left, right);
    }

    /**
     * 该表是否为拉链表（实体配置了 valid_to 字段）
     */
    private boolean isVersioned(String tableName) {
        if (tableName == null) {
            return false;
        }
        // 不能缓存：Mapper/TableInfo 是懒加载的，首次查询时清单可能不完整
        return loadVersionedTables().contains(tableName.toLowerCase(Locale.ROOT));
    }

    private Set<String> loadVersionedTables() {
        var tables = new HashSet<String>();
        try {
            for (TableInfo info : TableInfoHelper.getTableInfos()) {
                var hasValidTo = info.getFieldList().stream()
                        .anyMatch(f -> VALID_TO.equalsIgnoreCase(f.getColumn()));
                if (hasValidTo && info.getTableName() != null) {
                    tables.add(info.getTableName().toLowerCase(Locale.ROOT));
                }
            }
        } catch (Exception e) {
            log.debug("SCD2 拉链表清单加载失败: {}", e.getMessage());
        }
        return tables;
    }
}
