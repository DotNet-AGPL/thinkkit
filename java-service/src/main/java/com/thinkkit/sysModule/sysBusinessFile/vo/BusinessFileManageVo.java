package com.thinkkit.sysModule.sysBusinessFile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/** 业务文件视图对象（与 .NET BusinessFileManageVo 对齐） */
@Schema(description = "业务文件视图对象")
public class BusinessFileManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "业务文件")
    public static class PageVo {
        private Long id;
        private String code;
        private String fileData;
        private String remark;
        private LocalDateTime createTime;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "业务文件详情")
    public static class DetailVo {
        private Long id;
        private String code;
        private String fileData;
        private String remark;
        private LocalDateTime createTime;
    }
}
