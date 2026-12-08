package com.thinkkit.sysModule.sysNotice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 公告管理入参（与 .NET NoticeManageDto 对齐）
 */
@Schema(description = "公告管理入参")
public class NoticeManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "保存公告请求")
    public static class SaveDto {

        private String code;
        private String title;
        private String content;
        private String noticeType;
        private String level;
        private Boolean isTop;
        private Integer sort;
        private Boolean status;
        private LocalDateTime publishTime;
        private LocalDateTime expireTime;
    }
}
