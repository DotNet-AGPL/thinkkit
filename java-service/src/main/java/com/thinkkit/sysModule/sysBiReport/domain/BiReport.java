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
 * BI报表配置实体类
 * 定义BI报表的基本信息、查询配置、展示配置等
 **/
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "BI报表配置")
@TableName(value = "sys_bi_report", autoResultMap = true)
public class BiReport extends BaseEntity implements Copyable<BiReport> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public BiReport copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        BiReport copy(BiReport source);
    }

    // ==================== 报表基本信息 ====================
    /**
     * 报表名称
     */
    @Schema(description = "报表名称")
    @TableField("report_name")
    private String reportName;

    /**
     * 报表类型
     */
    @Schema(description = "报表类型: TABLE-表格, CHART-图表, CARD-卡片, MIXED-混合")
    @TableField("report_type")
    private ReportType reportType;

    /**
     * 报表图标
     */
    @Schema(description = "报表图标")
    @TableField("report_icon")
    private String reportIcon;

    /**
     * 报表描述
     */
    @Schema(description = "报表描述")
    @TableField("description")
    private String description;

    // ==================== 数据表关联 ====================

    /**
     * 关联的sys_data_table表名
     */
    @Schema(description = "关联的sys_data_table表名")
    @TableField("data_table_name")
    private String dataTableName;

    /**
     * 绑定菜单编码
     */
    @Schema(description = "绑定菜单编码")
    @TableField("menu_code")
    private String menuCode;

    /**
     * 关联的数据库表名（冗余，方便查询）
     */
    @Schema(description = "关联的数据库表名（冗余，方便查询）")
    @TableField("table_name")
    private String tableName;

    // ==================== 查询配置 ====================

    /**
     * 自定义SQL查询语句（为空则自动生成基础查询）
     */
    @Schema(description = "自定义SQL查询语句（为空则自动生成基础查询）")
    @TableField("query_sql")
    private String querySql;

    /**
     * 查询字段配置JSON（字段列表、别名、聚合函数等）
     */
    @Schema(description = "查询字段配置JSON（字段列表、别名、聚合函数等）")
    @TableField("query_fields")
    private String queryFields;

    /**
     * 关联查询配置JSON（关联表、关联条件等）
     */
    @Schema(description = "关联查询配置JSON（关联表、关联条件等）")
    @TableField("query_joins")
    private String queryJoins;

    /**
     * 查询条件SQL片段（WHERE后的条件）
     */
    @Schema(description = "查询条件SQL片段（WHERE后的条件）")
    @TableField("query_where")
    private String queryWhere;

    /**
     * 分组字段（逗号分隔）
     */
    @Schema(description = "分组字段（逗号分隔）")
    @TableField("query_group_by")
    private String queryGroupBy;

    /**
     * HAVING条件
     */
    @Schema(description = "HAVING条件")
    @TableField("query_having")
    private String queryHaving;

    /**
     * 排序字段（逗号分隔）
     */
    @Schema(description = "排序字段（逗号分隔）")
    @TableField("query_order_by")
    private String queryOrderBy;

    // ==================== 查询参数配置 ====================

    /**
     * 查询参数配置JSON（参数名、类型、默认值、是否必填等）
     */
    @Schema(description = "查询参数配置JSON（参数名、类型、默认值、是否必填等）")
    @TableField("query_params")
    private String queryParams;

    /**
     * 查询超时时间(秒)
     */
    @Schema(description = "查询超时时间(秒)")
    @TableField("query_timeout")
    private Integer queryTimeout;

    // ==================== 缓存配置 ====================

    /**
     * 是否启用缓存
     */
    @Schema(description = "是否启用缓存")
    @TableField("cache_enabled")
    private Boolean cacheEnabled;

    /**
     * 缓存时长(秒)
     */
    @Schema(description = "缓存时长(秒)")
    @TableField("cache_duration")
    private Integer cacheDuration;

    // ==================== 展示配置 ====================

    /**
     * 展示配置JSON（列配置、图表配置、样式等）
     */
    @Schema(description = "展示配置JSON（列配置、图表配置、样式等）")
    @TableField("display_config")
    private String displayConfig;

    /**
     * 筛选配置JSON（筛选字段、默认值等）
     */
    @Schema(description = "筛选配置JSON（筛选字段、默认值等）")
    @TableField("filter_config")
    private String filterConfig;

    /**
     * 是否启用分页
     */
    @Schema(description = "是否启用分页")
    @TableField("pagination_enabled")
    private Boolean paginationEnabled;

    /**
     * 默认每页条数
     */
    @Schema(description = "默认每页条数")
    @TableField("page_size")
    private Integer pageSize;

    /**
     * 最大每页条数
     */
    @Schema(description = "最大每页条数")
    @TableField("max_page_size")
    private Integer maxPageSize;

    // ==================== 导出配置 ====================

    /**
     * 是否允许导出
     */
    @Schema(description = "是否允许导出")
    @TableField("export_enabled")
    private Boolean exportEnabled;

    /**
     * 支持的导出格式（逗号分隔）
     */
    @Schema(description = "支持的导出格式（逗号分隔）")
    @TableField("export_formats")
    private String exportFormats;

    /**
     * 最大导出行数
     */
    @Schema(description = "最大导出行数")
    @TableField("export_max_rows")
    private Integer exportMaxRows;

    // ==================== 统计信息（由查看流水聚合，非持久化列） ====================

    /**
     * 查看次数（由 sys_bi_query_history 聚合）
     */
    @Schema(description = "查看次数（流水聚合）")
    @TableField(exist = false)
    private Integer viewCount;

    /**
     * 最后查看时间（由 sys_bi_query_history 聚合）
     */
    @Schema(description = "最后查看时间（流水聚合）")
    @TableField(exist = false)
    private LocalDateTime lastViewTime;

    // ==================== 排序和状态 ====================

    /**
     * 排序号，数值越小越靠前
     */
    @Schema(description = "排序号，数值越小越靠前")
    @TableField("sort")
    private Integer sort;

    /**
     * 状态
     */
    @Schema(description = "状态: ENABLED-启用, DISABLED-禁用")
    @TableField("status")
    private Status status;

    // ==================== 便捷方法 ====================

    /**
     * 是否启用状态
     */
    public boolean isEnabled() {
        return status == Status.ENABLED;
    }

    /**
     * 是否启用缓存
     */
    public boolean hasCacheEnabled() {
        return cacheEnabled != null && cacheEnabled;
    }

    /**
     * 是否启用分页（默认启用）
     */
    public boolean hasPaginationEnabled() {
        return paginationEnabled == null || paginationEnabled;
    }

    /**
     * 是否允许导出
     */
    public boolean hasExportEnabled() {
        return exportEnabled == null || exportEnabled;
    }

    /**
     * 获取有效的每页条数
     */
    public int getValidPageSize(int requestPageSize) {
        var max = maxPageSize != null ? maxPageSize : 1000;
        var defaultSize = pageSize != null ? pageSize : 20;
        var size = requestPageSize > 0 ? requestPageSize : defaultSize;
        return Math.min(size, max);
    }

    /**
     * 获取查询超时时间
     */
    public int getQueryTimeoutSeconds() {
        return queryTimeout != null ? queryTimeout : 30;
    }

    public static String getTableField(Function<BiReport, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(BiReport.class, fieldGetter);
    }

    /**
     * 报表状态枚举
     */
    public enum Status implements IEnum<String> {
        ENABLED("ENABLED", "启用"),
        DISABLED("DISABLED", "禁用");
        
        private final String value;
        private final String desc;
        
        Status(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
        
        @Override
        @JsonValue
        public String getValue() { return value; }
        
        public String getDesc() { return desc; }
        
        public static Status getByValue(String value) {
            for (var s : values()) {
                if (s.value.equals(value)) return s;
            }
            return null;
        }
    }

    /**
     * 报表类型枚举
     */
    public enum ReportType implements IEnum<String> {
        TABLE("TABLE", "表格"),
        CHART("CHART", "图表"),
        CARD("CARD", "卡片"),
        MIXED("MIXED", "混合");
        
        private final String value;
        private final String desc;
        
        ReportType(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
        
        @Override
        @JsonValue
        public String getValue() { return value; }
        
        public String getDesc() { return desc; }
        
        public static ReportType getByValue(String value) {
            for (var r : values()) {
                if (r.value.equals(value)) return r;
            }
            return null;
        }
    }
}
