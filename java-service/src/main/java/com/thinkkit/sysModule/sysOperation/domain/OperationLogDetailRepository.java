package com.thinkkit.sysModule.sysOperation.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.repository.BaseRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** OperationLogDetail 仓储（领域接口） */
public interface OperationLogDetailRepository extends BaseRepository<OperationLogDetail> {
    List<OperationLogDetail> selectByOperationLogId(Long operationLogId);
    int batchInsert(List<OperationLogDetail> details);
    List<OperationLogDetail> selectRecordFieldHistory(String tableName, String recordId, String fieldName);
    int deleteByOperationLogId(Long operationLogId);
}