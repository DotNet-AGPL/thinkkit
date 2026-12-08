package com.thinkkit.sysModule.sysOperation.infrastructure.persistence;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysOperation.domain.OperationLogDetail;
import com.thinkkit.sysModule.sysOperation.domain.OperationLogDetailRepository;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.OperationLogDetailMapper;
import org.springframework.stereotype.Repository;
import java.util.Map;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/** OperationLogDetail 仓储实现 */
@Repository
public class OperationLogDetailRepositoryImpl extends BaseRepositoryImpl<OperationLogDetail, OperationLogDetailMapper> implements OperationLogDetailRepository {

    public OperationLogDetailRepositoryImpl(OperationLogDetailMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public List<OperationLogDetail> selectByOperationLogId(Long operationLogId) {
        return mapper.selectByOperationLogId(operationLogId);
    }

    @Override
    public int batchInsert(List<OperationLogDetail> details) {
        return mapper.batchInsert(details);
    }

    @Override
    public List<OperationLogDetail> selectRecordFieldHistory(String tableName, String recordId, String fieldName) {
        return mapper.selectRecordFieldHistory(tableName, recordId, fieldName);
    }

    @Override
    public int deleteByOperationLogId(Long operationLogId) {
        return mapper.deleteByOperationLogId(operationLogId);
    }
}