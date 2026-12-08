package com.thinkkit.sysModule.sysBusinessFile.domain;

import com.thinkkit.common.page.Paged;

/**
 * 业务文件仓储（领域接口）
 */
public interface BusinessFileRepository {

    /**
     * 按编码查询当前版本（未删除）
     */
    BusinessFile findByCode(String code);

    /**
     * 分页查询（备注关键词）
     */
    Paged<BusinessFile> page(String keyword, int pageNo, int size);

    /**
     * 新增（写入首版）
     */
    void insert(BusinessFile file);

    /**
     * 更新（SCD2：关旧版本、开新版本）
     */
    void update(BusinessFile old, BusinessFile next);

    /**
     * 逻辑删除
     */
    void delete(BusinessFile file);
}
