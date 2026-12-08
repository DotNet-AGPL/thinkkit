package com.thinkkit.sysModule.sysPermission.infrastructure.mapper;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysPermission.domain.EntityMeta;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Mapper
public interface EntityMetaDataMapper extends MPJBaseMapper<EntityMeta> {

    default List<EntityMeta> selectByTableName(String tableName) {
        return selectList(new MPJLambdaWrapper<EntityMeta>()
                .eq(EntityMeta::getTableName, tableName)
                .orderByAsc(EntityMeta::getFieldName));
    }

    default List<EntityMeta> selectPrimaryKeyColumns(String tableName) {
        return selectList(new MPJLambdaWrapper<EntityMeta>()
                .eq(EntityMeta::getTableName, tableName)
                .eq(EntityMeta::getIsPrimaryKey, true));
    }

    default EntityMeta selectByTableNameAndColumnName(String tableName, String columnName) {
        return selectOne(new MPJLambdaWrapper<EntityMeta>()
                .eq(EntityMeta::getTableName, tableName)
                .eq(EntityMeta::getColumnName, columnName));
    }

    default Map<String, EntityMeta> selectColumnMap(String tableName) {
        var columns = selectByTableName(tableName);
        return columns.stream()
                .collect(Collectors.toMap(EntityMeta::getColumnName, c -> c));
    }

    default int deleteByTableName(String tableName) {
        return delete(new MPJLambdaWrapper<EntityMeta>()
                .eq(EntityMeta::getTableName, tableName));
    }

    default int batchInsert(List<EntityMeta> metas) {
        if (metas == null || metas.isEmpty()) {
            return 0;
        }
        var count = 0;
        for (var meta : metas) {
            insert(meta);
            count++;
        }
        return count;
    }
}
