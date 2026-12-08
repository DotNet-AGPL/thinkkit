package com.thinkkit.sysModule.sysFile.domain;

import com.thinkkit.common.page.Paged;

/**
 * 系统文件仓储（领域接口）
 */
public interface SysFileRepository {

    /**
     * 按主键查询（未删除）
     */
    SysFile findById(Long id);

    /**
     * 按编码查询（未删除）
     */
    SysFile findByCode(String code);

    /**
     * 分页查询
     */
    Paged<SysFile> page(SysFileQuery query, int pageNo, int size);

    /**
     * 新增
     */
    void insert(SysFile file);

    /**
     * 更新（SCD2 关旧开新）
     */
    void update(SysFile old, SysFile next);

    /**
     * 逻辑删除
     */
    void delete(SysFile file);
}
