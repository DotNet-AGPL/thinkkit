package com.thinkkit.sysModule.sysPermission.domain;

import com.thinkkit.common.repository.BaseRepository;

import java.util.List;

/**
 * 实体元数据仓储（领域接口）。
 * <p>实体元数据是「纯列元数据字典」，由启动同步器从实体反射生成，
 * 因此除通用 CRUD 外只暴露表/列维度的查询与批量同步写入。</p>
 */
public interface EntityMetaRepository extends BaseRepository<EntityMeta> {

    /**
     * 按表名查询列元数据（按字段名升序）
     */
    List<EntityMeta> findByTableName(String tableName);

    /**
     * 按表名查询主键列
     */
    List<EntityMeta> findPrimaryKeyColumns(String tableName);

    /**
     * 按表名 + 列名查询单列元数据
     */
    EntityMeta findByTableNameAndColumnName(String tableName, String columnName);

    /**
     * 按表名删除（物理）
     */
    int deleteByTableName(String tableName);

    /**
     * 批量插入
     */
    void insertAll(List<EntityMeta> metas);

    /**
     * 批量原地更新（元数据字典同步，保留原版本行）
     */
    void updateMetadataBatch(List<EntityMeta> metas);

    /**
     * 按主键批量删除
     */
    void deleteByIds(List<Long> ids);
}
