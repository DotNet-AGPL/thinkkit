package com.thinkkit.sysModule.sysOperation.application;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.sysModule.sysOperation.domain.OperationLog;
import com.thinkkit.sysModule.sysOperation.domain.OperationLogDetailRepository;
import com.thinkkit.sysModule.sysOperation.domain.OperationLogDetail;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.OperationLogDetailMapper;
import com.thinkkit.sysModule.sysOperation.domain.OperationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogAppService {

    private final OperationLogRepository operationLogRepository;
    private final OperationLogDetailRepository operationLogDetailRepository;

    public IPage<OperationLog> getOperationLogPage(Page<OperationLog> page,
                                                    String operationType,
                                                    String targetTable,
                                                    String operatorCode,
                                                    LocalDateTime startTime,
                                                    LocalDateTime endTime,
                                                    String keyword) {
        return operationLogRepository.selectPageWithCondition(page, operationType, targetTable,
                operatorCode, startTime, endTime, keyword);
    }

    @Transactional(rollbackFor = Exception.class)
    public void logOperation(OperationLog operationLog) {
        operationLogRepository.insert(operationLog);
    }

    @Transactional(rollbackFor = Exception.class)
    public void logOperationWithDetails(OperationLog operationLog, List<OperationLogDetail> details) {
        operationLogRepository.insert(operationLog);

        if (details != null && !details.isEmpty()) {
            for (var detail : details) {
                detail.setOperationLogId(operationLog.getId());
                detail.setCreateTime(LocalDateTime.now());
            }
            operationLogDetailRepository.batchInsert(details);
        }
    }

    public List<OperationLog> getRecordHistory(String targetTable, String targetRecordId) {
        return operationLogRepository.selectRecordHistory(targetTable, targetRecordId);
    }

    public OperationLog getById(Long id) {
        return operationLogRepository.findById(id);
    }

    public OperationLog getByCode(String code) {
        return operationLogRepository.findByCode(code);
    }

    public OperationLog getOperationLogDetail(Long id) {
        var operationLog = operationLogRepository.findById(id);
        if (operationLog != null) {
            var details = operationLogDetailRepository.selectByOperationLogId(id);
        }
        return operationLog;
    }

    public List<Map<String, String>> getOperationTypes() {
        var types = new ArrayList<Map<String, String>>();
        addType(types, "INSERT", "创建");
        addType(types, "UPDATE", "更新");
        addType(types, "DELETE", "删除");
        return types;
    }

    public List<OperationLogDetail> getOperationLogDetailById(Long id) {
        return operationLogDetailRepository.selectByOperationLogId(id);
    }

    private void addType(List<Map<String, String>> list, String value, String label) {
        var map = new HashMap<String, String>();
        map.put("value", value);
        map.put("label", label);
        list.add(map);
    }
}
