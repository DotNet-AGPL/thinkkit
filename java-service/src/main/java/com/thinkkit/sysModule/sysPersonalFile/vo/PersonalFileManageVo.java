package com.thinkkit.sysModule.sysPersonalFile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/** 个人文件视图对象（与 .NET PersonalFileManageVo 对齐） */
@Schema(description = "个人文件视图对象")
public class PersonalFileManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "个人文件")
    public static class PageVo {
        private Long id;
        private String code;
        private String fileData;
        private String remark;
        private LocalDateTime createTime;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "个人文件详情")
    public static class DetailVo {
        private Long id;
        private String code;
        private String fileData;
        private String remark;
        private LocalDateTime createTime;
    }
}
