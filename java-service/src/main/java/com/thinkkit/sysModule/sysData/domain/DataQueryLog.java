package com.thinkkit.sysModule.sysData.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 数据管理执行日志（只增不改）。
 * <p>记录每一次 SQL 操作台执行：谁、什么 SQL、语句类型、目标表、影响行数、耗时、成败。</p>
 * <p>写操作与日志在同一事务提交；执行失败时事务回滚后再补一条失败日志。</p>
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@TableName("sys_data_query_log")
@Schema(description = "数据管理执行日志")
public class DataQueryLog extends BaseEntity implements Copyable<DataQueryLog> {

    /**
     * 版本化：生成同型副本（MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public DataQueryLog copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)]）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        DataQueryLog copy(DataQueryLog source);
    }

    /** 操作人编码 */
    @Schema(description = "操作人编码")
    @TableField("operator_code")
    private String operatorCode;

    /** 操作人姓名 */
    @Schema(description = "操作人姓名")
    @TableField("operator_name")
    private String operatorName;

    /** SQL 语句（超长截断） */
    @Schema(description = "SQL 语句")
    @TableField("sql_text")
    private String sqlText;

    /** 语句类型：SELECT / WITH / INSERT / UPDATE / DELETE */
    @Schema(description = "语句类型")
    @TableField("statement_type")
    private String statementType;

    /** 目标表（首个识别到的表名） */
    @Schema(description = "目标表")
    @TableField("target_table")
    private String targetTable;

    /** 影响行数（查询为返回行数） */
    @Schema(description = "影响行数")
    @TableField("affected_rows")
    private Integer affectedRows;

    /** 耗时（毫秒） */
    @Schema(description = "耗时（毫秒）")
    @TableField("duration_ms")
    private Long durationMs;

    /** 是否成功 */
    @Schema(description = "是否成功")
    @TableField("success")
    private Boolean success;

    /** 失败原因 */
    @Schema(description = "失败原因")
    @TableField("error_message")
    private String errorMessage;

    /** 客户端 IP */
    @Schema(description = "客户端 IP")
    @TableField("ip_address")
    private String ipAddress;

    /** 是否命中拉链（SCD2）表 */
    @Schema(description = "是否命中拉链（SCD2）表")
    @TableField("is_scd2_table")
    private Boolean isScd2Table;
}
