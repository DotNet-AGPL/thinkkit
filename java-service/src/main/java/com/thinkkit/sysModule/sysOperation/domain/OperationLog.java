package com.thinkkit.sysModule.sysOperation.domain;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.thinkkit.util.MybatisPlusUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.function.Function;

/**
 * 操作记录实体类
 * 记录所有操作行为
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "操作日志")
@TableName(value = "sys_operation_log", autoResultMap = true)
public class OperationLog extends BaseEntity implements Copyable<OperationLog> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public OperationLog copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        OperationLog copy(OperationLog source);
    }


    /**
     * 操作类型
     */
    @Schema(description = "操作类型")
    @TableField("operation_type")
    private String operationType;

    /**
     * 操作描述
     */
    @Schema(description = "操作描述")
    @TableField("operation_desc")
    private String operationDesc;

    /**
     * 目标表名
     */
    @Schema(description = "目标表名")
    @TableField("target_table")
    private String targetTable;

    /**
     * 目标记录ID
     */
    @Schema(description = "目标记录ID")
    @TableField("target_record_id")
    private String targetRecordId;

    /**
     * 目标记录名称
     */
    @Schema(description = "目标记录名称")
    @TableField("target_record_name")
    private String targetRecordName;

    /**
     * 请求方法
     */
    @Schema(description = "请求方法")
    @TableField("request_method")
    private String requestMethod;

    /**
     * 请求URL
     */
    @Schema(description = "请求URL")
    @TableField("request_url")
    private String requestUrl;

    /**
     * 请求参数
     */
    @Schema(description = "请求参数")
    @TableField("request_params")
    private String requestParams;

    /**
     * 请求体
     */
    @Schema(description = "请求体")
    @TableField("request_body")
    private String requestBody;

    /**
     * 响应状态码
     */
    @Schema(description = "响应状态码")
    @TableField("response_code")
    private Integer responseCode;

    /**
     * 响应消息
     */
    @Schema(description = "响应消息")
    @TableField("response_msg")
    private String responseMsg;

    /**
     * 执行时长
     */
    @Schema(description = "执行时长(毫秒)")
    @TableField("execution_time")
    private Integer executionTime;

    /**
     * IP地址
     */
    @Schema(description = "IP地址")
    @TableField("ip_address")
    private String ipAddress;

    /**
     * 操作地点
     */
    @Schema(description = "操作地点")
    @TableField("location")
    private String location;

    /**
     * User-Agent
     */
    @Schema(description = "User-Agent")
    @TableField("user_agent")
    private String userAgent;

    /**
     * 操作人编码
     */
    @Schema(description = "操作人编码")
    @TableField("operator_code")
    private String operatorCode;

    /**
     * 操作人姓名
     */
    @Schema(description = "操作人姓名")
    @TableField("operator_name")
    private String operatorName;

    /**
     * 操作人部门名称
     */
    @Schema(description = "操作人部门名称")
    @TableField("operator_dept_name")
    private String operatorDeptName;

    /**
     * 变更字段数量
     */
    @Schema(description = "变更字段数量")
    @TableField("change_count")
    private Integer changeCount;

    /**
     * 配置表名称
     */
    @Schema(description = "配置表名称")
    @TableField("config_table_name")
    private String configTableName;

    /**
     * SQL语句
     */
    @Schema(description = "SQL语句")
    @TableField("sql_statement")
    private String sqlStatement;

    /**
     * SQL类型
     */
    @Schema(description = "SQL类型")
    @TableField("sql_type")
    private String sqlType;

    /**
     * 操作类型枚举
     */
    public static final class OperationType {
        public static final String CREATE = "CREATE";
        public static final String UPDATE = "UPDATE";
        public static final String DELETE = "DELETE";
        public static final String QUERY = "QUERY";
        public static final String IMPORT = "IMPORT";
        public static final String EXPORT = "EXPORT";
        public static final String LOGIN = "LOGIN";
        public static final String LOGOUT = "LOGOUT";
        public static final String OTHER = "OTHER";
    }

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<OperationLog, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(OperationLog.class, fieldGetter);
    }
}
