package com.thinkkit.sysModule.sysPersonalFile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/** 个人文件入参（与 .NET PersonalFileManageDto 对齐） */
@Schema(description = "个人文件入参")
public class PersonalFileManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "保存个人文件")
    public static class SaveDto {
        private String code;
        private String fileData;
        private String remark;
    }
}
