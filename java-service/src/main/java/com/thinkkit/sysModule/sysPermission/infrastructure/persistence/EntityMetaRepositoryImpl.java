package com.thinkkit.sysModule.sysPermission.infrastructure.persistence;

import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysPermission.domain.EntityMeta;
import com.thinkkit.sysModule.sysPermission.domain.EntityMetaRepository;
import com.thinkkit.sysModule.sysPermission.infrastructure.mapper.EntityMetaDataMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 实体元数据仓储实现（MyBatis-Plus）。
 * <p>元数据字典的同步写入保持「原地更新」语义，不做 SCD2 版本化。</p>
 */
@Repository
public class EntityMetaRepositoryImpl extends BaseRepositoryImpl<EntityMeta, EntityMetaDataMapper>
        implements EntityMetaRepository {

    public EntityMetaRepositoryImpl(EntityMetaDataMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public List<EntityMeta> findByTableName(String tableName) {
        return mapper.selectByTableName(tableName);
    }

    @Override
    public List<EntityMeta> findPrimaryKeyColumns(String tableName) {
        return mapper.selectPrimaryKeyColumns(tableName);
    }

    @Override
    public EntityMeta findByTableNameAndColumnName(String tableName, String columnName) {
        return mapper.selectByTableNameAndColumnName(tableName, columnName);
    }

    @Override
    public int deleteByTableName(String tableName) {
        return mapper.deleteByTableName(tableName);
    }

    @Override
    public void insertAll(List<EntityMeta> metas) {
        mapper.batchInsert(metas);
    }

    @Override
    public void updateMetadataBatch(List<EntityMeta> metas) {
        if (metas == null || metas.isEmpty()) {
            return;
        }
        for (var meta : metas) {
            mapper.updateById(meta);
        }
    }

    @Override
    public void deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        mapper.deleteByIds(ids);
    }
}
