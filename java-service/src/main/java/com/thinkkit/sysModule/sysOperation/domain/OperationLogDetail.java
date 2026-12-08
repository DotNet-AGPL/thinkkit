package com.thinkkit.sysModule.sysOperation.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import com.thinkkit.util.MybatisPlusUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.function.Function;

/**
 * 操作记录详情实体类
 * 记录数据变更前后的值（用于UPDATE操作）
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "操作日志详情")
@TableName(value = "sys_operation_log_detail", autoResultMap = true)
public class OperationLogDetail extends BaseEntity implements Copyable<OperationLogDetail> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public OperationLogDetail copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        OperationLogDetail copy(OperationLogDetail source);
    }


    /**
     * 操作日志ID
     */
    @Schema(description = "操作日志ID")
    @TableField("operation_log_id")
    private Long operationLogId;

    /**
     * 表名
     */
    @Schema(description = "表名")
    @TableField("table_name")
    private String tableName;

    /**
     * 记录ID
     */
    @Schema(description = "记录ID")
    @TableField("record_id")
    private String recordId;

    /**
     * 字段名
     */
    @Schema(description = "字段名")
    @TableField("field_name")
    private String fieldName;

    /**
     * 字段描述
     */
    @Schema(description = "字段描述")
    @TableField("field_desc")
    private String fieldDesc;

    /**
     * 旧值
     */
    @Schema(description = "旧值")
    @TableField("old_value")
    private String oldValue;

    /**
     * 新值
     */
    @Schema(description = "新值")
    @TableField("new_value")
    private String newValue;

    /**
     * 变更类型
     */
    @Schema(description = "变更类型")
    @TableField("change_type")
    private Integer changeType;

    /**
     * 列名
     */
    @Schema(description = "列名")
    @TableField("column_name")
    private String columnName;

    /**
     * 显示名称
     */
    @Schema(description = "显示名称")
    @TableField("display_name")
    private String displayName;

    /**
     * 旧值显示
     */
    @Schema(description = "旧值显示")
    @TableField("old_value_display")
    private String oldValueDisplay;

    /**
     * 新值显示
     */
    @Schema(description = "新值显示")
    @TableField("new_value_display")
    private String newValueDisplay;

    /**
     * 变更类型枚举
     */
    public static final class ChangeType {
        /**
         * 新增字段值
         */
        public static final int ADD = 1;
        /**
         * 修改字段值
         */
        public static final int MODIFY = 2;
        /**
         * 删除字段值
         */
        public static final int DELETE = 3;
    }

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<OperationLogDetail, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(OperationLogDetail.class, fieldGetter);
    }
}
