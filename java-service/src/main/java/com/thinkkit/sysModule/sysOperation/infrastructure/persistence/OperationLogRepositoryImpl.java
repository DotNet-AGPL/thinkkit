package com.thinkkit.sysModule.sysOperation.infrastructure.persistence;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysOperation.domain.OperationLog;
import com.thinkkit.sysModule.sysOperation.domain.OperationLogRepository;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.OperationLogMapper;
import org.springframework.stereotype.Repository;
import java.util.Map;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/** OperationLog 仓储实现 */
@Repository
public class OperationLogRepositoryImpl extends BaseRepositoryImpl<OperationLog, OperationLogMapper> implements OperationLogRepository {

    public OperationLogRepositoryImpl(OperationLogMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public IPage<OperationLog> selectPageWithCondition(Page<OperationLog> page, String operationType, String targetTable, String operatorCode, LocalDateTime startTime, LocalDateTime endTime, String keyword) {
        return mapper.selectPageWithCondition(page, operationType, targetTable, operatorCode, startTime, endTime, keyword);
    }

    @Override
    public List<Map<String, Object>> selectOperationTypeStats(LocalDateTime startTime, LocalDateTime endTime) {
        return mapper.selectOperationTypeStats(startTime, endTime);
    }

    @Override
    public List<Map<String, Object>> selectUserOperationRanking(LocalDateTime startTime, LocalDateTime endTime) {
        return mapper.selectUserOperationRanking(startTime, endTime);
    }

    @Override
    public List<OperationLog> selectRecordHistory(String targetTable, String targetRecordId) {
        return mapper.selectRecordHistory(targetTable, targetRecordId);
    }
}