package com.thinkkit.sysModule.sysBusinessFile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/** 业务文件入参（与 .NET BusinessFileManageDto 对齐） */
@Schema(description = "业务文件入参")
public class BusinessFileManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "保存业务文件")
    public static class SaveDto {
        private String code;
        private String fileData;
        private String remark;
    }
}
