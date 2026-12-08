package com.thinkkit.sysModule.sysOperation.infrastructure.persistence;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysOperation.domain.OperationConfig;
import com.thinkkit.sysModule.sysOperation.domain.OperationConfigRepository;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.OperationConfigMapper;
import org.springframework.stereotype.Repository;
import java.util.Map;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/** OperationConfig 仓储实现 */
@Repository
public class OperationConfigRepositoryImpl extends BaseRepositoryImpl<OperationConfig, OperationConfigMapper> implements OperationConfigRepository {

    public OperationConfigRepositoryImpl(OperationConfigMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public OperationConfig selectByTableName(String tableName) {
        return mapper.selectByTableName(tableName);
    }

    @Override
    public IPage<OperationConfig> page(String tableName, int pageNo, int size) {
        var wrapper = new MPJLambdaWrapper<OperationConfig>()
                .like(tableName != null && !tableName.isBlank(), OperationConfig::getTableName, tableName)
                .orderByAsc(OperationConfig::getTableSort);
        return mapper.selectPage(new Page<>(pageNo, size), wrapper);
    }

    @Override
    public List<OperationConfig> selectAllInterceptEnabled() {
        return mapper.selectAllInterceptEnabled();
    }

    @Override
    public List<OperationConfig> selectByTableComment(String tableComment) {
        return mapper.selectByTableComment(tableComment);
    }

    @Override
    public int countByTableName(String tableName) {
        return mapper.countByTableName(tableName);
    }
}