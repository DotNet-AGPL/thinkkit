package com.thinkkit.sysModule.sysPermission.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 实体元数据视图对象（与 .NET EntityMetaVo 对齐）
 */
@Data
@Accessors(chain = true)
@Schema(description = "实体元数据")
public class EntityMetaVo {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "实体类全路径")
    private String entityClass;

    @Schema(description = "实体类名")
    private String entityName;

    @Schema(description = "实体描述")
    private String entityDesc;

    @Schema(description = "数据库表名")
    private String tableName;

    @Schema(description = "数据库列名")
    private String columnName;

    @Schema(description = "列注释")
    private String columnComment;

    @Schema(description = "字段名")
    private String fieldName;

    @Schema(description = "字段类型")
    private String fieldType;

    @Schema(description = "是否主键")
    private Boolean isPrimaryKey;

    @Schema(description = "是否逻辑删除")
    private Boolean isLogicDelete;

    @Schema(description = "填充策略")
    private String fillStrategy;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

    @Schema(description = "创建人编码")
    private String createByCode;

    @Schema(description = "更新人编码")
    private String updateByCode;
}
