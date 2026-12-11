package com.thinkkit.sysModule.sysData.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 数据管理 - 视图对象（字段名与 .NET 端保持一致，前端共用）。
 */
public final class DataAdminVo {

    private DataAdminVo() {
    }

    /** 表概览 */
    @Data
    @Schema(description = "数据管理-表概览")
    public static class Table {

        /** 表名 */
        private String name;

        /** 中文名/说明 */
        private String comment;

        /** 行数 */
        private Long rowCount;

        /** 列数 */
        private Integer columnCount;

        /**
         * 是否拉链（SCD2）表。
         * <p>用包装类型，Lombok 生成 getIsScd2()，Jackson 属性名才是 isScd2（boolean 会丢 is）。</p>
         */
        private Boolean isScd2;
    }

    /** 列信息 */
    @Data
    @Schema(description = "数据管理-列信息")
    public static class Column {

        /** 列名 */
        private String name;

        /** 数据库类型 */
        private String dataType;

        /** 是否非空 */
        private Boolean notNull;

        /** 是否主键 */
        private Boolean isPrimaryKey;

        /** 默认值 */
        private String defaultValue;

        /** 中文名/说明 */
        private String comment;

        /** 是否敏感列（结果脱敏） */
        private Boolean isSensitive;
    }

    /** 索引信息 */
    @Data
    @Schema(description = "数据管理-索引信息")
    public static class Index {

        /** 索引名 */
        private String name;

        /** 是否唯一索引 */
        private Boolean unique;

        /** 索引列 */
        private List<String> columns;
    }

    /** 表详情 */
    @Data
    @Schema(description = "数据管理-表详情")
    public static class TableDetail {

        /** 表名 */
        private String name;

        /** 中文名/说明 */
        private String comment;

        /** 建表语句 */
        private String ddl;

        /** 是否拉链（SCD2）表 */
        private Boolean isScd2;

        /** 列 */
        private List<Column> columns;

        /** 索引 */
        private List<Index> indexes;
    }

    /** 表数据分页结果 */
    @Data
    @Schema(description = "数据管理-表数据")
    public static class Rows {

        /** 表名 */
        private String table;

        /** 列名 */
        private List<String> columns;

        /** 行数据（值已转为展示字符串，敏感列已脱敏） */
        private List<Map<String, String>> rows;

        /** 总行数 */
        private Long total;

        /** 当前页码 */
        private Integer page;

        /** 每页大小 */
        private Integer size;

        /** 耗时（毫秒） */
        private Long durationMs;

        /** 是否包含历史版本 */
        private Boolean includeHistory;
    }

    /** SQL 执行结果 */
    @Data
    @Schema(description = "数据管理-执行结果")
    public static class Execute {

        /** 语句类别：QUERY / DML */
        private String kind;

        /** 首个关键字 */
        private String keyword;

        /** 结果列 */
        private List<String> columns;

        /** 结果行（值已转为展示字符串，敏感列已脱敏） */
        private List<Map<String, String>> rows;

        /** 影响行数 */
        private Integer affectedRows;

        /** 耗时（毫秒） */
        private Long durationMs;

        /** 是否因行数上限被截断 */
        private Boolean truncated;

        /** 是否命中拉链（SCD2）表 */
        private Boolean isScd2Table;

        /** 写前备份文件名 */
        private String backupFile;
    }

    /** 执行历史 */
    @Data
    @Schema(description = "数据管理-执行历史")
    public static class QueryLog {

        /** 主键 */
        private Long id;

        /** 操作人编码 */
        private String operatorCode;

        /** 操作人姓名 */
        private String operatorName;

        /** SQL 语句 */
        private String sqlText;

        /** 语句类型 */
        private String statementType;

        /** 目标表 */
        private String targetTable;

        /** 影响行数 */
        private Integer affectedRows;

        /** 耗时（毫秒） */
        private Long durationMs;

        /** 是否成功 */
        private Boolean success;

        /** 失败原因 */
        private String errorMessage;

        /** 客户端 IP */
        private String ipAddress;

        /** 执行时间 */
        private LocalDateTime createTime;
    }
}
