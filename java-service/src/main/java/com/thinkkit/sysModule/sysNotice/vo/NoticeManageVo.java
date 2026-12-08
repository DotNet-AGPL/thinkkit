package com.thinkkit.sysModule.sysNotice.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 公告管理视图对象（与 .NET NoticeManageVo 对齐）
 */
@Schema(description = "公告管理视图对象")
public class NoticeManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "公告分页项")
    public static class PageVo {

        private Long id;
        private String code;
        private String title;
        private String noticeType;
        private String level;
        private Boolean isTop;
        private Integer sort;
        private Boolean status;
        private LocalDateTime publishTime;
        private LocalDateTime expireTime;
        private LocalDateTime createTime;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "公告详情")
    public static class DetailVo {

        private Long id;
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
        private LocalDateTime createTime;
    }
}
