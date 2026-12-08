package com.thinkkit.sysModule.sysOperation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 操作记录配置视图对象（与 .NET OperationConfigManageVo 对齐）
 */
@Schema(description = "操作记录配置视图对象")
public class OperationConfigManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "实体信息")
    public static class EntityInfoVo {

        private String tableName;
        private String entityClass;
        private String entityName;
        private String tableComment;
        private String moduleName;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "字段信息")
    public static class FieldInfoVo {

        private String columnName;
        private String fieldName;
        private String fieldType;
        private Boolean isPrimaryKey;
        private Boolean isLogicDelete;
        private String fillStrategy;
    }
}
