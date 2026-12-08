package com.thinkkit.sysModule.sysNotice.domain;

import java.time.LocalDate;

/**
 * 公告查询条件（领域无关的查询入参）。
 *
 * @param keyword    标题关键词（可选）
 * @param noticeType 公告类型（可选）
 * @param status     状态（可选）
 * @param startDate  起始日期（仅门户分页使用，可选）
 * @param endDate    结束日期（仅门户分页使用，可选）
 */
public record NoticeQuery(String keyword,
                          Notice.NoticeType noticeType,
                          Boolean status,
                          LocalDate startDate,
                          LocalDate endDate) {

    /**
     * 管理端查询条件
     */
    public static NoticeQuery of(String keyword, Notice.NoticeType noticeType, Boolean status) {
        return new NoticeQuery(keyword, noticeType, status, null, null);
    }

    /**
     * 门户查询条件（带发布时间区间）
     */
    public static NoticeQuery ofPortal(String keyword, Notice.NoticeType noticeType, LocalDate startDate, LocalDate endDate) {
        return new NoticeQuery(keyword, noticeType, null, startDate, endDate);
    }
}
