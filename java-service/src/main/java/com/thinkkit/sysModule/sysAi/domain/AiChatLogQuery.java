package com.thinkkit.sysModule.sysAi.domain;

import java.time.LocalDateTime;

/**
 * 对话记录查询条件（运维页 / 导出共用）
 */
public record AiChatLogQuery(String userCode,
                             String status,
                             String errorCode,
                             String keyword,
                             LocalDateTime from,
                             LocalDateTime to) {
}
