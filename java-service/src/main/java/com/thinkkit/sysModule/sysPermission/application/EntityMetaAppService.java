package com.thinkkit.sysModule.sysPermission.application;

import com.thinkkit.sysModule.sysPermission.domain.EntityMeta;
import com.thinkkit.sysModule.sysPermission.domain.EntityMetaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 实体元数据应用服务。
 * <p>职责：元数据字典的查询与启动期同步写入；持久化细节由 {@link EntityMetaRepository} 承担。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EntityMetaAppService {

    private final EntityMetaRepository entityMetaRepository;

    /**
     * 全部元数据
     */
    public List<EntityMeta> list() {
        return entityMetaRepository.findAll();
    }

    /**
     * 表的列元数据
     */
    public List<EntityMeta> getTableColumns(String tableName) {
        return entityMetaRepository.findByTableName(tableName);
    }

    /**
     * 表的主键列元数据
     */
    public List<EntityMeta> getPrimaryKeyColumns(String tableName) {
        return entityMetaRepository.findPrimaryKeyColumns(tableName);
    }

    /**
     * 列名 -> 元数据映射
     */
    public Map<String, EntityMeta> getColumnMap(String tableName) {
        return entityMetaRepository.findByTableName(tableName).stream()
                .collect(Collectors.toMap(EntityMeta::getColumnName, c -> c));
    }

    /**
     * 启动同步：批量新增
     */
    public void saveBatch(List<EntityMeta> metas) {
        entityMetaRepository.insertAll(metas);
    }

    /**
     * 启动同步：批量原地更新元数据
     */
    public void updateBatch(List<EntityMeta> metas) {
        entityMetaRepository.updateMetadataBatch(metas);
    }

    /**
     * 启动同步：按主键批量删除
     */
    public void removeByIds(List<Long> ids) {
        entityMetaRepository.deleteByIds(ids);
    }

    /**
     * 从实体类全限定名提取模块名
     * 例：com.thinkkit.user.domain.User -> user
     */
    private String extractModuleName(String entityClass) {
        if (entityClass == null || entityClass.isEmpty()) {
            return "";
        }
        var parts = entityClass.split("\\.");
        if (parts.length >= 3) {
            return parts[2];
        }
        return "";
    }
}
