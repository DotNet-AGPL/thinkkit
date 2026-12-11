package com.thinkkit.sysModule.sysData.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 数据管理 - 请求对象。
 */
public final class DataAdminDto {

    private DataAdminDto() {
    }

    /** SQL 查询 */
    @Data
    @Schema(description = "SQL 查询")
    public static class Query {

        /** SQL 语句 */
        private String sql;
    }

    /** SQL 写操作（INSERT / UPDATE / DELETE） */
    @Data
    @Schema(description = "SQL 写操作")
    public static class Execute {

        /** SQL 语句 */
        private String sql;

        /** 二次确认文本：UPDATE 填表名，DELETE 填 DELETE */
        private String confirm;
    }
}
