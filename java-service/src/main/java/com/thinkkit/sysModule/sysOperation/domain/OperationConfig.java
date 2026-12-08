package com.thinkkit.sysModule.sysOperation.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "操作配置")
@TableName("sys_operation_config")
public class OperationConfig extends BaseEntity implements Copyable<OperationConfig> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public OperationConfig copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        OperationConfig copy(OperationConfig source);
    }


    /**
     * 表名
     */
    @Schema(description = "表名")
    @TableField("table_name")
    private String tableName;

    /**
     * 表注释
     */
    @Schema(description = "表注释")
    @TableField("table_comment")
    private String tableComment;

    /**
     * 实体类
     */
    @Schema(description = "实体类")
    @TableField("entity_class")
    private String entityClass;

    /**
     * 拦截启用
     */
    @Schema(description = "拦截启用")
    @TableField("intercept_enabled")
    private Boolean interceptEnabled;

    /**
     * 拦截操作
     */
    @Schema(description = "拦截操作")
    @TableField("intercept_operations")
    private String interceptOperations;

    /**
     * 主键列
     */
    @Schema(description = "主键列")
    @TableField("pk_column")
    private String pkColumn;

    /**
     * 主键类型
     */
    @Schema(description = "主键类型")
    @TableField("pk_type")
    private String pkType;

    /**
     * 业务键列
     */
    @Schema(description = "业务键列")
    @TableField("biz_key_column")
    private String bizKeyColumn;

    /**
     * 业务键名称
     */
    @Schema(description = "业务键名称")
    @TableField("biz_key_name")
    private String bizKeyName;

    /**
     * 忽略列
     */
    @Schema(description = "忽略列")
    @TableField("ignore_columns")
    private String ignoreColumns;

    /**
     * 敏感列
     */
    @Schema(description = "敏感列")
    @TableField("sensitive_columns")
    private String sensitiveColumns;

    /**
     * 扩展配置
     */
    @Schema(description = "扩展配置")
    @TableField("ext_config")
    private String extConfig;

    /**
     * 表排序
     */
    @Schema(description = "表排序")
    @TableField("table_sort")
    private Integer tableSort;

    public boolean isIntercept() {
        return Boolean.TRUE.equals(interceptEnabled);
    }

    public boolean shouldIntercept(String operationType) {
        if (interceptOperations == null || operationType == null) {
            return false;
        }
        return interceptOperations.toUpperCase().contains(operationType.toUpperCase());
    }

    public List<String> getIgnoreColumnsList() {
        if (ignoreColumns == null || ignoreColumns.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.asList(ignoreColumns.split(","));
    }

    public static final class Status {
        public static final int DISABLED = 0;
        public static final int ENABLED = 1;
    }

    public static final class PkType {
        public static final String LONG = "LONG";
        public static final String STRING = "STRING";
        public static final String INT = "INT";
    }
}
