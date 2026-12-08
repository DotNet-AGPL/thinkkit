package com.thinkkit.sysModule.sysOperation.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.repository.BaseRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** OperationLog 仓储（领域接口） */
public interface OperationLogRepository extends BaseRepository<OperationLog> {
    IPage<OperationLog> selectPageWithCondition(Page<OperationLog> page, String operationType, String targetTable, String operatorCode, LocalDateTime startTime, LocalDateTime endTime, String keyword);
    List<Map<String, Object>> selectOperationTypeStats(LocalDateTime startTime, LocalDateTime endTime);
    List<Map<String, Object>> selectUserOperationRanking(LocalDateTime startTime, LocalDateTime endTime);
    List<OperationLog> selectRecordHistory(String targetTable, String targetRecordId);
}