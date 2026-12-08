package com.thinkkit.sysModule.sysOperation.infrastructure.mapper;

import com.github.yulichang.base.MPJBaseMapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.sysModule.sysOperation.domain.OperationConfig;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface OperationConfigMapper extends MPJBaseMapper<OperationConfig> {

    default OperationConfig selectByTableName(String tableName) {
        return selectOne(new MPJLambdaWrapper<OperationConfig>()
                .eq(OperationConfig::getTableName, tableName)
                .eq(OperationConfig::getDeleted, false));
    }

    default List<OperationConfig> selectAllInterceptEnabled() {
        return selectList(new MPJLambdaWrapper<OperationConfig>()
                .eq(OperationConfig::getInterceptEnabled, true)
                .eq(OperationConfig::getDeleted, false)
                .orderByAsc(OperationConfig::getTableSort));
    }

    default List<OperationConfig> selectByTableComment(String tableComment) {
        return selectList(new MPJLambdaWrapper<OperationConfig>()
                .eq(OperationConfig::getTableComment, tableComment)
                .eq(OperationConfig::getDeleted, false));
    }

    default int countByTableName(String tableName) {
        return Math.toIntExact(selectCount(new MPJLambdaWrapper<OperationConfig>()
                .eq(OperationConfig::getTableName, tableName)));
    }
}
