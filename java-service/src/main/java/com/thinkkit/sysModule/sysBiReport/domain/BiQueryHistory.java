package com.thinkkit.sysModule.sysBiReport.domain;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import com.baomidou.mybatisplus.annotation.IEnum;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonValue;
import com.thinkkit.util.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.function.*;

/**
 * BI报表查询历史实体类
 * 记录报表的查询历史、执行信息、导出信息等
 **/
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "BI报表查询历史")
@TableName(value = "sys_bi_query_history", autoResultMap = true)
public class BiQueryHistory extends BaseEntity implements Copyable<BiQueryHistory> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public BiQueryHistory copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        BiQueryHistory copy(BiQueryHistory source);
    }


    // ==================== 关联报表 ====================

    /**
     * 报表编码（冗余）
     */
    @Schema(description = "报表编码（冗余）")
    @TableField("report_code")
    private String reportCode;

    /**
     * 报表名称（冗余）
     */
    @Schema(description = "报表名称（冗余）")
    @TableField("report_name")
    private String reportName;

    /**
     * 关联的数据表名（冗余）
     */
    @Schema(description = "关联的数据表名（冗余）")
    @TableField("data_table_name")
    private String dataTableName;

    /**
     * 关联的表名（冗余）
     */
    @Schema(description = "关联的表名（冗余）")
    @TableField("table_name")
    private String tableName;

    // ==================== 查询用户信息 ====================

    /**
     * 查询用户编码
     */
    @Schema(description = "查询用户编码")
    @TableField("query_user_code")
    private String queryUserCode;

    /**
     * 查询用户名
     */
    @Schema(description = "查询用户名")
    @TableField("query_user_name")
    private String queryUserName;

    /**
     * 查询用户部门编码
     */
    @Schema(description = "查询用户部门编码")
    @TableField("query_dept_code")
    private String queryDeptCode;

    /**
     * 查询用户部门名称
     */
    @Schema(description = "查询用户部门名称")
    @TableField("query_dept_name")
    private String queryDeptName;

    // ==================== 查询参数 ====================

    /**
     * 查询参数JSON（前端传入的参数）
     */
    @Schema(description = "查询参数JSON（前端传入的参数）")
    @TableField("query_params")
    private String queryParams;

    /**
     * 实际执行的SQL
     */
    @Schema(description = "实际执行的SQL")
    @TableField("query_sql")
    private String querySql;

    // ==================== 执行信息 ====================

    /**
     * 开始时间
     */
    @Schema(description = "开始时间")
    @TableField("start_time")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @Schema(description = "结束时间")
    @TableField("end_time")
    private LocalDateTime endTime;

    /**
     * 执行时长(毫秒)
     */
    @Schema(description = "执行时长(毫秒)")
    @TableField("execution_time")
    private Integer executionTime;

    /**
     * 查询结果
     */
    @Schema(description = "查询结果: SUCCESS-成功, FAILED-失败")
    @TableField("query_result")
    private QueryResult queryResult;

    /**
     * 返回数据条数
     */
    @Schema(description = "返回数据条数")
    @TableField("result_count")
    private Integer resultCount;

    /**
     * 错误信息
     */
    @Schema(description = "错误信息")
    @TableField("error_message")
    private String errorMessage;

    // ==================== 导出信息 ====================

    /**
     * 是否导出: 0-否, 1-是
     */
    @Schema(description = "是否导出: 0-否, 1-是")
    @TableField("is_export")
    private Boolean isExport;

    /**
     * 导出格式
     */
    @Schema(description = "导出格式: EXCEL, CSV, PDF")
    @TableField("export_format")
    private ExportFormat exportFormat;

    /**
     * 导出行数
     */
    @Schema(description = "导出行数")
    @TableField("export_rows")
    private Integer exportRows;

    /**
     * 导出时间
     */
    @Schema(description = "导出时间")
    @TableField("export_time")
    private LocalDateTime exportTime;

    // ==================== 客户端信息 ====================

    /**
     * 客户端IP
     */
    @Schema(description = "客户端IP")
    @TableField("client_ip")
    private String clientIp;

    /**
     * User-Agent
     */
    @Schema(description = "User-Agent")
    @TableField("user_agent")
    private String userAgent;

    // ==================== 便捷方法 ====================

    /**
     * 是否查询成功
     */
    public boolean isSuccess() {
        return queryResult == QueryResult.SUCCESS;
    }

    /**
     * 是否导出操作
     */
    public boolean isExportOperation() {
        return isExport != null && isExport;
    }

    /**
     * 计算执行时长
     */
    public void calculateExecutionTime() {
        if (startTime != null && endTime != null) {
            this.executionTime = (int) (java.time.Duration.between(startTime, endTime).toMillis());
        }
    }

    public static String getTableField(Function<BiQueryHistory, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(BiQueryHistory.class, fieldGetter);
    }

    /**
     * 查询结果枚举
     */
    public enum QueryResult implements IEnum<String> {
        SUCCESS("SUCCESS", "成功"),
        FAILED("FAILED", "失败");
        
        private final String value;
        private final String desc;
        
        QueryResult(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
        
        @Override
        @JsonValue
        public String getValue() { return value; }
        
        public String getDesc() { return desc; }
        
        public static QueryResult getByValue(String value) {
            for (var q : values()) {
                if (q.value.equals(value)) return q;
            }
            return null;
        }
    }

    /**
     * 导出格式枚举
     */
    public enum ExportFormat implements IEnum<String> {
        EXCEL("EXCEL", "Excel"),
        CSV("CSV", "CSV"),
        PDF("PDF", "PDF");
        
        private final String value;
        private final String desc;
        
        ExportFormat(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
        
        @Override
        @JsonValue
        public String getValue() { return value; }
        
        public String getDesc() { return desc; }
        
        public static ExportFormat getByValue(String value) {
            for (var e : values()) {
                if (e.value.equals(value)) return e;
            }
            return null;
        }
    }
}
