package com.thinkkit.sysModule.sysOperation.infrastructure.mapper;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.sysModule.sysOperation.domain.OperationLog;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 操作记录 Mapper 接口
 */
@Mapper
public interface OperationLogMapper extends MPJBaseMapper<OperationLog> {

    /**
     * 分页查询操作记录（带条件）
     */
    default IPage<OperationLog> selectPageWithCondition(Page<OperationLog> page,
                                                              String operationType,
                                                              String targetTable,
                                                              String operatorCode,
                                                              LocalDateTime startTime,
                                                              LocalDateTime endTime,
                                                              String keyword) {
        var wrapper = new MPJLambdaWrapper<OperationLog>()
                .eq(OperationLog::getDeleted, false);

        if (operationType != null && !operationType.isEmpty()) {
            wrapper.eq(OperationLog::getOperationType, operationType);
        }
        if (targetTable != null && !targetTable.isEmpty()) {
            wrapper.eq(OperationLog::getTargetTable, targetTable);
        }
        if (StringUtils.isNotBlank(operatorCode)) {
            wrapper.eq(OperationLog::getOperatorCode, operatorCode);
        }
        if (startTime != null) {
            wrapper.ge(OperationLog::getCreateTime, startTime);
        }
        if (endTime != null) {
            wrapper.le(OperationLog::getCreateTime, endTime);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(OperationLog::getTargetRecordId, keyword)
                    .or().like(OperationLog::getOperationDesc, keyword));
        }

        wrapper.orderByDesc(OperationLog::getCreateTime);
        return selectPage(page, wrapper);
    }

    /**
     * 查询操作记录统计
     */
    default List<Map<String, Object>> selectOperationTypeStats(LocalDateTime startTime, LocalDateTime endTime) {
        var operationTypeField = OperationLog.getTableField(m -> m.getOperationType());
        var createTimeField = OperationLog.getTableField(m -> m.getCreateTime());
        var deletedField = OperationLog.getTableField(m -> m.getDeleted());

        var queryWrapper = new MPJLambdaWrapper<OperationLog>()
                .select(operationTypeField + " AS operationType", "COUNT(1) AS count")
                .eq(deletedField, false);

        if (startTime != null) {
            queryWrapper.ge(createTimeField, startTime);
        }
        if (endTime != null) {
            queryWrapper.le(createTimeField, endTime);
        }

        queryWrapper.groupBy(operationTypeField);
        return selectMaps(queryWrapper);
    }

    /**
     * 查询用户操作排行
     */
    default List<Map<String, Object>> selectUserOperationRanking(LocalDateTime startTime, LocalDateTime endTime) {
        var operatorIdField = OperationLog.getTableField(m -> m.getOperatorCode());
        var operatorNameField = OperationLog.getTableField(m -> m.getOperatorName());
        var createTimeField = OperationLog.getTableField(m -> m.getCreateTime());
        var deletedField = OperationLog.getTableField(m -> m.getDeleted());

        var wrapper = new MPJLambdaWrapper<OperationLog>()
                .select(operatorIdField + " AS operatorCode")
                .select( operatorNameField + " AS operatorName")
                .select( "COUNT(1) AS count")
                .eq(OperationLog::getDeleted, false);

        if (startTime != null) {
            wrapper.ge(createTimeField, startTime);
        }
        if (endTime != null) {
            wrapper.le(createTimeField, endTime);
        }

        wrapper.groupBy(operatorIdField, operatorNameField)
                .orderByDesc("count");

        return selectMapsPage(new Page<>(1, 10, false), wrapper).getRecords();
    }

    /**
     * 查询指定记录的操作历史
     */
    default List<OperationLog> selectRecordHistory(String targetTable, String targetRecordId) {
        return selectList(new MPJLambdaWrapper<OperationLog>()
                .eq(OperationLog::getTargetTable, targetTable)
                .eq(OperationLog::getTargetRecordId, targetRecordId)
                .eq(OperationLog::getDeleted, false)
                .orderByDesc(OperationLog::getCreateTime));
    }
}
