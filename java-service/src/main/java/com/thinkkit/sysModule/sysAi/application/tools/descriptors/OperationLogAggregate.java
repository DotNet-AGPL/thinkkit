package com.thinkkit.sysModule.sysAi.application.tools.descriptors;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryBase;
import com.thinkkit.sysModule.sysAi.application.tools.ValueFilter;
import com.thinkkit.sysModule.sysOperation.domain.OperationLog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 操作日志聚合
 */
public class OperationLogAggregate extends AggregateQueryBase<OperationLog> {

    public OperationLogAggregate(MPJBaseMapper<OperationLog> mapper) {
        super(mapper);
    }

    @Override
    public String name() {
        return "operation_log";
    }

    @Override
    public String description() {
        return "查询操作日志。字段：code/operationType/operationDesc/targetTable/targetRecordName/operatorCode/operatorName/requestMethod/requestUrl/responseCode/executionTime/ipAddress/createTime。"
               + "过滤：operationType、targetTable、operatorCode、operatorName、requestUrl（文本），createTime（From/To 后缀），responseCode（整数）。";
    }

    @Override
    protected Map<String, Function<OperationLog, Object>> projectors() {
        var map = new LinkedHashMap<String, Function<OperationLog, Object>>();
        map.put("code", OperationLog::getCode);
        map.put("operationType", OperationLog::getOperationType);
        map.put("operationDesc", OperationLog::getOperationDesc);
        map.put("targetTable", OperationLog::getTargetTable);
        map.put("targetRecordName", OperationLog::getTargetRecordName);
        map.put("operatorCode", OperationLog::getOperatorCode);
        map.put("operatorName", OperationLog::getOperatorName);
        map.put("requestMethod", OperationLog::getRequestMethod);
        map.put("requestUrl", OperationLog::getRequestUrl);
        map.put("responseCode", OperationLog::getResponseCode);
        map.put("executionTime", OperationLog::getExecutionTime);
        map.put("ipAddress", OperationLog::getIpAddress);
        map.put("createTime", OperationLog::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<OperationLog, ?>> textFilters() {
        var map = new LinkedHashMap<String, SFunction<OperationLog, ?>>();
        map.put("operationType", OperationLog::getOperationType);
        map.put("targetTable", OperationLog::getTargetTable);
        map.put("operatorCode", OperationLog::getOperatorCode);
        map.put("operatorName", OperationLog::getOperatorName);
        map.put("requestUrl", OperationLog::getRequestUrl);
        return map;
    }

    @Override
    protected Map<String, SFunction<OperationLog, ?>> dateFilters() {
        var map = new LinkedHashMap<String, SFunction<OperationLog, ?>>();
        map.put("createTime", OperationLog::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<OperationLog, ?>> numberFilters() {
        var map = new LinkedHashMap<String, SFunction<OperationLog, ?>>();
        map.put("responseCode", OperationLog::getResponseCode);
        return map;
    }

    @Override
    protected Map<String, Function<OperationLog, ? extends Number>> metricFields() {
        var map = new LinkedHashMap<String, Function<OperationLog, ? extends Number>>();
        map.put("responseCode", OperationLog::getResponseCode);
        return map;
    }

    @Override
    protected Map<String, ValueFilter<OperationLog>> fieldFilters() {
        return new LinkedHashMap<>();
    }

    @Override
    protected List<String> defaultFields() {
        return List.of("operationType", "targetTable", "operatorName", "requestUrl", "responseCode", "createTime");
    }

    @Override
    protected Class<? extends BaseEntity> entityType() {
        return OperationLog.class;
    }
}
