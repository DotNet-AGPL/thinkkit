package com.thinkkit.sysModule.sysNotice.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 门户公告视图对象
 */
@Data
@Accessors(chain = true)
@Schema(description = "门户公告视图对象")
public class NoticePortalVo {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "正文")
    private String content;

    @Schema(description = "公告类型")
    private String noticeType;

    @Schema(description = "公告级别")
    private String level;

    @Schema(description = "是否置顶")
    private Boolean isTop;

    @Schema(description = "发布时间")
    private LocalDateTime publishTime;
}
