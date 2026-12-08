package com.thinkkit.sysModule.sysPersonalFile.domain;

import com.thinkkit.common.page.Paged;

/**
 * 个人文件仓储（领域接口，按创建人隔离）
 */
public interface PersonalFileRepository {

    /**
     * 按编码查询当前版本（未删除）
     */
    PersonalFile findByCode(String code);

    /**
     * 分页查询（仅指定创建人）
     */
    Paged<PersonalFile> page(String keyword, String userCode, int pageNo, int size);

    /**
     * 新增（写入首版）
     */
    void insert(PersonalFile file);

    /**
     * 更新（SCD2：关旧版本、开新版本）
     */
    void update(PersonalFile old, PersonalFile next);

    /**
     * 逻辑删除
     */
    void delete(PersonalFile file);
}
