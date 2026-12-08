package com.thinkkit.sysModule.sysOperation.infrastructure.mapper;

import com.github.yulichang.base.MPJBaseMapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.sysModule.sysOperation.domain.OperationLogDetail;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 操作记录详情 Mapper 接口
 */
@Mapper
public interface OperationLogDetailMapper extends MPJBaseMapper<OperationLogDetail> {

    /**
     * 根据操作记录ID查询变更详情
     */
    default List<OperationLogDetail> selectByOperationLogId(Long operationLogId) {
        return selectList(new MPJLambdaWrapper<OperationLogDetail>()
                .eq(OperationLogDetail::getOperationLogId, operationLogId)
                .orderByAsc(OperationLogDetail::getId));
    }

    /**
     * 批量插入变更详情
     */
    default int batchInsert(List<OperationLogDetail> details) {
        if (details == null || details.isEmpty()) {
            return 0;
        }
        var count = 0;
        for (var detail : details) {
            insert(detail);
            count++;
        }
        return count;
    }

    /**
     * 查询指定记录的所有字段变更历史
     */
    default List<OperationLogDetail> selectRecordFieldHistory(String tableName, String recordId, String fieldName) {
        return selectList(new MPJLambdaWrapper<OperationLogDetail>()
                .eq(OperationLogDetail::getTableName, tableName)
                .eq(OperationLogDetail::getRecordId, recordId)
                .eq(OperationLogDetail::getFieldName, fieldName)
                .orderByDesc(OperationLogDetail::getId));
    }

    /**
     * 根据操作记录ID删除变更详情
     */
    default int deleteByOperationLogId(Long operationLogId) {
        return delete(new MPJLambdaWrapper<OperationLogDetail>()
                .eq(OperationLogDetail::getOperationLogId, operationLogId));
    }
}
