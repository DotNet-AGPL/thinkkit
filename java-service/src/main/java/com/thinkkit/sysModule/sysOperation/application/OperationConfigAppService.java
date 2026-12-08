package com.thinkkit.sysModule.sysOperation.application;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysOperation.domain.OperationConfig;
import com.thinkkit.sysModule.sysOperation.domain.OperationConfigRepository;
import com.thinkkit.sysModule.sysOperation.dto.OperationConfigManageDto;
import com.thinkkit.sysModule.sysOperation.vo.OperationConfigManageVo;
import com.thinkkit.sysModule.sysPermission.domain.EntityMeta;
import com.thinkkit.sysModule.sysPermission.domain.EntityMetaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OperationConfigAppService {

    private final Scd2Template scd2;
    private final OperationConfigRepository operationConfigRepository;
    private final EntityMetaRepository entityMetaDataMapper;

    /**
     * SCD2：更新一律走「关旧开新」（改副本）
     */
    public boolean update(Long id, OperationConfigManageDto.ConfigDto dto) {
        var old = operationConfigRepository.findById(id);
        if (old == null) {
            return false;
        }
        var next = old.copy();
        dto.applyTo(next);
        operationConfigRepository.update(old, next);
        return true;
    }

    /**
     * 切换拦截开关（SCD2：改副本）
     */
    public boolean toggleIntercept(Long id, Boolean enabled) {
        var old = operationConfigRepository.findById(id);
        if (old == null) {
            return false;
        }
        var next = old.copy();
        next.setInterceptEnabled(enabled);
        operationConfigRepository.update(old, next);
        return true;
    }

    /**
     * 按编码查询配置
     */
    public OperationConfig getByCode(String code) {
        return operationConfigRepository.findByCode(code);
    }

    public IPage<OperationConfig> getPage(String tableName, int page, int size) {
        return operationConfigRepository.page(tableName, Math.max(page, 1), Math.max(size, 1));
    }

    public OperationConfig getById(Long id) {
        return operationConfigRepository.findById(id);
    }

    public List<OperationConfig> list() {
        return operationConfigRepository.findAll();
    }

    public void save(OperationConfig config) {
        operationConfigRepository.insert(config);
    }

    public void removeById(Long id) {
        var config = operationConfigRepository.findById(id);
        if (config != null) {
            operationConfigRepository.deleteById(config.getId());
        }
    }

    public OperationConfig getByTableName(String tableName) {
        return operationConfigRepository.selectByTableName(tableName);
    }

    public List<OperationConfig> getAllInterceptEnabled() {
        return operationConfigRepository.selectAllInterceptEnabled();
    }

    public boolean shouldIntercept(String tableName, String operationType) {
        var config = getByTableName(tableName);
        if (config == null) {
            return false;
        }
        return config.isIntercept() && config.shouldIntercept(operationType);
    }

    public List<String> getIgnoreColumns(String tableName) {
        var config = getByTableName(tableName);
        if (config == null || !StringUtils.isNotBlank(config.getIgnoreColumns())) {
            return Collections.emptyList();
        }
        return config.getIgnoreColumnsList();
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean saveOrUpdateByTableName(OperationConfig config) {
        if (org.apache.commons.lang3.StringUtils.isBlank(config.getCode())) {
            config.setCode(config.generateCode());
        }
        var exist = getByTableName(config.getTableName());
        if (exist != null) {
            operationConfigRepository.update(exist, config);
            return true;
        }
        operationConfigRepository.insert(config);
        return true;
    }

    public List<OperationConfigManageVo.EntityInfoVo> getAvailableEntities() {
        var allMetas = entityMetaDataMapper.findAll();
        
        return allMetas.stream()
                .collect(Collectors.groupingBy(
                        EntityMeta::getTableName,
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                metas -> {
                                    var first = metas.get(0);
                                    var vo = new OperationConfigManageVo.EntityInfoVo();
                                    vo.setTableName(first.getTableName());
                                    vo.setEntityClass(first.getEntityClass());
                                    vo.setEntityName(first.getEntityName());
                                    vo.setTableComment(first.getEntityName());
                                    vo.setModuleName(extractModuleName(first.getEntityClass()));
                                    return vo;
                                }
                        )
                ))
                .values()
                .stream()
                .toList();
    }

    public List<OperationConfigManageVo.FieldInfoVo> getTableFields(String tableName) {
        var columns = entityMetaDataMapper.findByTableName(tableName);
        
        return columns.stream()
                .map(meta -> {
                    var vo = new OperationConfigManageVo.FieldInfoVo();
                    vo.setColumnName(meta.getColumnName());
                    vo.setFieldName(meta.getFieldName());
                    vo.setFieldType(meta.getFieldType());
                    vo.setIsPrimaryKey(meta.getIsPrimaryKey());
                    vo.setIsLogicDelete(meta.getIsLogicDelete());
                    vo.setFillStrategy(meta.getFillStrategy());
                    return vo;
                })
                .toList();
    }

    private String extractModuleName(String entityClass) {
        if (entityClass == null || entityClass.isEmpty()) {
            return "";
        }
        var parts = entityClass.split("\\.");
        if (parts.length >= 3) {
            return parts[2];
        }
        return "";
    }
}
