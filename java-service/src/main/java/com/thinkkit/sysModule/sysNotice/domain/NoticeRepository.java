package com.thinkkit.sysModule.sysNotice.domain;

import com.thinkkit.common.page.Paged;

import java.util.List;

/**
 * 公告仓储（领域接口）。
 * <p>只声明「业务需要的持久化能力」，查询条件与分页类型均为领域/通用类型，
 * 不出现 MyBatis-Plus 的 Wrapper 或 Page。</p>
 */
public interface NoticeRepository {

    /**
     * 按编码查询当前版本（未删除）
     */
    Notice findByCode(String code);

    /**
     * 管理端分页查询
     */
    Paged<Notice> findPage(NoticeQuery query, int pageNo, int size);

    /**
     * 门户：最新 N 条已发布公告
     */
    List<Notice> findPublished(int limit);

    /**
     * 门户：已发布公告分页
     */
    Paged<Notice> findPublishedPage(NoticeQuery query, int pageNo, int size);

    /**
     * 新增（写入首版）
     */
    void insert(Notice notice);

    /**
     * 更新（SCD2：关旧版本、开新版本）
     */
    void update(Notice old, Notice next);

    /**
     * 逻辑删除
     */
    void delete(Notice notice);
}
