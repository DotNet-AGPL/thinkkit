package com.thinkkit.util.sqlparse;

import com.thinkkit.sysModule.sysOperation.domain.OperationLogDetail;
import com.thinkkit.sysModule.sysPermission.domain.EntityMeta;
import com.thinkkit.sysModule.sysOperation.domain.OperationConfig;
import com.thinkkit.sysModule.sysOperation.domain.OperationLog;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysOperation.application.OperationConfigAppService;
import com.thinkkit.sysModule.sysOperation.application.OperationLogAppService;
import com.thinkkit.sysModule.sysRelation.application.UserDepartmentAppService;
import com.thinkkit.util.MemoryCacheUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.session.Configuration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.stream.Collectors;

/**
 * MyBatis SQL器
 * INSERT、UPDATE、DELETE语句，自动记录操作记录
 * 支持批量操作逐条记录
 */
@Slf4j
@Component
@Intercepts({
    @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class})
})
public class MyBatisSqlInterceptor implements Interceptor {

    private final JdbcTemplate jdbcTemplate;
    private final MyBatisSqlParser myBatisSqlParser;
    private final OperationConfigAppService operationConfigAppService;
    private final OperationLogAppService operationLogAppService;
    private UserDepartmentAppService userDepartmentService;

    @Autowired
    public MyBatisSqlInterceptor(JdbcTemplate jdbcTemplate,
                                 MyBatisSqlParser myBatisSqlParser,
                                 @Lazy OperationConfigAppService operationConfigAppService,
                                 @Lazy OperationLogAppService operationLogAppService) {
        this.jdbcTemplate = jdbcTemplate;
        this.myBatisSqlParser = myBatisSqlParser;
        this.operationConfigAppService = operationConfigAppService;
        this.operationLogAppService = operationLogAppService;
    }

    @Autowired
    public void setUserDepartmentAppService(@Lazy UserDepartmentAppService userDepartmentService) {
        this.userDepartmentService = userDepartmentService;
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        var args = invocation.getArgs();
        var mappedStatement = (MappedStatement) args[0];
        var parameter = args[1];

        // 获取SQL
        var boundSql = mappedStatement.getBoundSql(parameter);
        var originalSql = boundSql.getSql();

        // 判断是否需要记录
        if (!myBatisSqlParser.isLoggableSql(originalSql)) {
            return invocation.proceed();
        }

        // 解析SQL
        var parseResult = myBatisSqlParser.parse(originalSql);
        if (parseResult == null || !parseResult.isLoggable()) {
            return invocation.proceed();
        }

        // 检查表是否需要（使用缓存）
        var tableName = parseResult.getTableName();
        var sqlType = parseResult.getSqlType();
        var interceptConfig = getInterceptConfigFromCache(tableName);

        if (interceptConfig == null || !interceptConfig.isIntercept() || !interceptConfig.shouldIntercept(sqlType)) {
            return invocation.proceed();
        }

        // 获取字段配置映射
        var columnMap = EntityMeta.getColumnMap(tableName);

        // 获取SQL参数值（按顺序）
        var sqlParamValues = extractSqlParameterValues(boundSql, mappedStatement.getConfiguration());
        log.debug("SQL参数值列表: {}", sqlParamValues);

        // 在主线程获取操作人信息（必须在异步调用前获取）
        var operatorInfo = extractOperatorInfo();
        log.debug("操作人信息: {}", operatorInfo);

        // 用实际参数值填充解析结果（根据SQL类型按正确顺序）
        fillParseResultWithRealValues(parseResult, sqlParamValues);
        
        log.debug("解析结果 - 主键值: {}", parseResult.getAllOperations().get(0).getPrimaryKeyValue());
        log.debug("解析结果 - SET列: {}", parseResult.getAllOperations().get(0).getSetColumns());

        // 执行原方法前，先查询旧数据（UPDATE和DELETE需要）
        var oldDataMap = new HashMap<String, Map<String, Object>>();
        if (parseResult.needOldData()) {
            var pkValues = parseResult.getAllOperations().stream()
                    .map(SqlParseResult.SingleOperation::getPrimaryKeyValue)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            log.debug("主键值列表用于查询旧数据: {}", pkValues);

            if (!pkValues.isEmpty()) {
                var queryResult = this.queryByPrimaryKeys(
                        tableName, interceptConfig.getPkColumn(), pkValues);
                // 转换为字符串key以便匹配
                queryResult.forEach((k, v) -> {
                    oldDataMap.put(String.valueOf(k), v);
                    log.debug("旧数据 - key={}, data={}", k, v);
                });
            }
        }

        // 执行原方法
        var startTime = System.currentTimeMillis();
        var result = (Object)null;
        try {
            result = invocation.proceed();
        } catch (Exception e) {
            log.error("SQL执行失败: {}", originalSql, e);
            throw e;
        }
        var executionTime = System.currentTimeMillis() - startTime;

        // 同步记录操作记录（避免 @Async 的上下文问题）
        var affectedRows = result instanceof Number ? ((Number) result).intValue() : 1;
        recordOperationLogs(parseResult, interceptConfig, columnMap, oldDataMap, originalSql,
                (int) executionTime, affectedRows, operatorInfo);

        return result;
    }

    /**
     * 提取SQL参数值列表（按参数顺序）
     */
    private List<Object> extractSqlParameterValues(BoundSql boundSql, Configuration configuration) {
        var values = new ArrayList<>();
        var parameterMappings = boundSql.getParameterMappings();
        var parameterObject = boundSql.getParameterObject();

        if (parameterMappings == null || parameterObject == null) {
            return values;
        }

        var metaObject = configuration.newMetaObject(parameterObject);

        for (var mapping : parameterMappings) {
            var propertyName = mapping.getProperty();
            var value = (Object)null;

            // 处理 MyBatis 的特殊参数（如 __frch_ 开头的参数）
            if (propertyName.startsWith("__frch_")) {
                value = boundSql.getAdditionalParameters().get(propertyName);
            } else if (metaObject.hasGetter(propertyName)) {
                value = metaObject.getValue(propertyName);
            } else if (boundSql.hasAdditionalParameter(propertyName)) {
                value = boundSql.getAdditionalParameters().get(propertyName);
            }

            values.add(value);
        }

        return values;
    }

    /**
     * 用实际参数值填充解析结果
     * 
     * 重要：参数顺序必须按照SQL中占位符出现的顺序处理！
     * 对于 UPDATE: SET子句参数在前，WHERE子句参数在后
     * 对于 INSERT: VALUES子句参数按顺序出现
     * 对于 DELETE: WHERE子句参数
     * 
     * 注意：只有值是参数占位符（? 或 :xxx）时才替换，字面量值保持不变
     */
    private void fillParseResultWithRealValues(SqlParseResult parseResult, List<Object> sqlParamValues) {
        if (sqlParamValues == null || sqlParamValues.isEmpty()) {
            return;
        }

        log.debug("fillParseResultWithRealValues - sqlParamValues: {}", sqlParamValues);

        var paramIndex = 0;

        for (var operation : parseResult.getAllOperations()) {
            var sqlType = parseResult.getSqlType();
            log.debug("Processing operation - sqlType: {}, primaryKeyValue: {}, setColumns: {}", 
                    sqlType, operation.getPrimaryKeyValue(), operation.getSetColumns());
            
            // 对于UPDATE，参数顺序是：SET子句参数 -> WHERE子句参数
            if ("UPDATE".equals(sqlType)) {
                // 首先处理SET子句的参数
                if (operation.getSetColumns() != null && !operation.getSetColumns().isEmpty()) {
                    var resolvedSetColumns = new LinkedHashMap<String, Object>();
                    for (var entry : operation.getSetColumns().entrySet()) {
                        var originalValue = entry.getValue();
                        // 只有值是参数占位符时才替换，字面量值保持不变
                        if (isParameterPlaceholder(originalValue)) {
                            var realValue = paramIndex < sqlParamValues.size() ? sqlParamValues.get(paramIndex++) : null;
                            resolvedSetColumns.put(entry.getKey(), realValue);
                            log.debug("SET column: {} = {} (replaced placeholder)", entry.getKey(), realValue);
                        } else {
                            resolvedSetColumns.put(entry.getKey(), originalValue);
                            log.debug("SET column: {} = {} (literal, kept)", entry.getKey(), originalValue);
                        }
                    }
                    operation.setSetColumns(resolvedSetColumns);
                }

                // 然后处理WHERE子句的参数（主键值）
                if (paramIndex < sqlParamValues.size()) {
                    var pkValue = sqlParamValues.get(paramIndex++);
                    operation.setPrimaryKeyValue(pkValue);
                    log.debug("主键值 = {}", pkValue);
                }
            } else if ("INSERT".equals(sqlType)) {
                // INSERT 语句参数顺序：VALUES 子句按顺序
                if (operation.getValues() != null && !operation.getValues().isEmpty()) {
                    var resolvedValues = new ArrayList<>();
                    for (var i = 0; i < operation.getValues().size(); i++) {
                        var originalValue = operation.getValues().get(i);
                        // 只有值是参数占位符时才替换
                        if (isParameterPlaceholder(originalValue)) {
                            var realValue = paramIndex < sqlParamValues.size() ? sqlParamValues.get(paramIndex++) : null;
                            resolvedValues.add(realValue);
                        } else {
                            resolvedValues.add(originalValue);
                        }
                    }
                    operation.setValues(resolvedValues);
                }

                // 从列和值中提取主键
                if (operation.getColumns() != null && operation.getValues() != null) {
                    for (var i = 0; i < operation.getColumns().size(); i++) {
                        if ("id".equalsIgnoreCase(operation.getColumns().get(i)) && i < operation.getValues().size()) {
                            operation.setPrimaryKeyValue(operation.getValues().get(i));
                            break;
                        }
                    }
                }
            } else if ("DELETE".equals(sqlType)) {
                // DELETE 语句参数：WHERE 子句中的主键值
                if (paramIndex < sqlParamValues.size()) {
                    var pkValue = sqlParamValues.get(paramIndex++);
                    operation.setPrimaryKeyValue(pkValue);
                }
            }
        }
    }

    /**
     * 批量查询旧数据
     *
     * @param tableName  表名
     * @param pkColumn   主键字段名
     * @param pkValues   主键值列表
     * @return 旧数据Map，key为主键值
     */
    public Map<Object, Map<String, Object>> queryByPrimaryKeys(String tableName, String pkColumn,
                                                               List<Object> pkValues) {
        var result = new HashMap<Object, Map<String, Object>>();

        if (pkValues == null || pkValues.isEmpty()) {
            return result;
        }

        try {
            // 构建 IN 条件的占位符
            var placeholders = new StringBuilder();
            for (var i = 0; i < pkValues.size(); i++) {
                if (i > 0) {
                    placeholders.append(",");
                }
                placeholders.append("?");
            }

            var sql = String.format("SELECT * FROM %s WHERE %s IN (%s)",
                    tableName, pkColumn, placeholders);

            log.debug("批量查询旧数据SQL: {}, 参数: {}", sql, pkValues);

            var results = jdbcTemplate.queryForList(sql, pkValues.toArray());

            if (results != null) {
                for (var row : results) {
                    var pk = row.get(pkColumn);
                    if (pk != null) {
                        result.put(pk, row);
                        log.debug("旧数据 - key={}, data={}", pk, row);
                    }
                }
            }
        } catch (Exception e) {
            log.error("批量查询旧数据失败: table={}, count={}", tableName, pkValues.size(), e);
        }

        return result;
    }

    /**
     * 操作人信息
     */
    private static class OperatorInfo {
        private final Long operatorId;
        private final String operatorCode;
        private final String operatorName;
        private final String operatorDeptId;
        private final String operatorDeptName;

        public OperatorInfo(Long operatorId, String operatorCode, String operatorName, String operatorDeptId, String operatorDeptName) {
            this.operatorId = operatorId;
            this.operatorCode = operatorCode;
            this.operatorName = operatorName;
            this.operatorDeptId = operatorDeptId;
            this.operatorDeptName = operatorDeptName;
        }

        public Long getOperatorId() { return operatorId; }
        public String getOperatorCode() { return operatorCode; }
        public String getOperatorName() { return operatorName; }
        public String getOperatorDeptId() { return operatorDeptId; }
        public String getOperatorDeptName() { return operatorDeptName; }

        @Override
        public String toString() {
            return "OperatorInfo{id=" + operatorId + ", name=" + operatorName + 
                   ", deptId=" + operatorDeptId + ", deptName=" + operatorDeptName + "}";
        }
    }

    /**
     * 提取操作人信息（在主线程调用）
     * 如果无法获取用户信息，返回一个系统默认的操作人
     */
    private OperatorInfo extractOperatorInfo() {
        try {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            
            if (authentication == null) {
                log.warn("SecurityContextHolder.getContext().getAuthentication() 返回 null，可能是未认证的请求或系统操作");
                // 返回系统默认操作人
                return new OperatorInfo(null, null, "SYSTEM", null, null);
            }

            var principal = authentication.getPrincipal();

            if (principal instanceof User user) {
                log.debug("获取到 User 对象: id={}, username={}", user.getId(), user.getUsername());
                
                var deptCode = (String)null;
                var deptName = (String)null;
                if (userDepartmentService != null) {
                    var mainDept = userDepartmentService.getMainDepartmentByUserId(user.getId());
                    if (mainDept != null) {
                        deptCode = mainDept.getDeptCode();
                        deptName = mainDept.getDeptName();
                    }
                }
                
                return new OperatorInfo(user.getId(), user.getCode(), user.getUsername(), deptCode, deptName);
            } else if (principal instanceof org.springframework.security.core.userdetails.User userDetails) {
                log.debug("获取到 Spring Security User 对象: username={}", userDetails.getUsername());
                return new OperatorInfo(null, null, userDetails.getUsername(), null, null);
            } else if (principal != null && !"anonymousUser".equals(principal.toString())) {
                log.debug("获取到其他 Principal: {}", principal);
                return new OperatorInfo(null, null, principal.toString(), null, null);
            } else {
                log.warn("无法识别的 Principal 类型: {}, 返回系统默认操作人", 
                    principal != null ? principal.getClass().getName() : "null");
                // 返回系统默认操作人
                return new OperatorInfo(null, null, "SYSTEM", null, null);
            }
        } catch (Exception e) {
            log.error("获取操作人信息失败", e);
            // 返回系统默认操作人
            return new OperatorInfo(null, null, "SYSTEM", null, null);
        }
    }

    /**
     * 记录操作记录（同步方式，确保数据一致性）
     */
    private void recordOperationLogs(SqlParseResult parseResult, OperationConfig interceptConfig,
                                        Map<String, EntityMeta> columnMap,
                                        Map<String, Map<String, Object>> oldDataMap,
                                        String originalSql, int executionTime, int affectedRows,
                                        OperatorInfo operatorInfo) {
        try {
            var operationCount = parseResult.getAllOperations().size();
            var avgExecutionTime = operationCount > 0 ? executionTime / operationCount : executionTime;

            for (var operation : parseResult.getAllOperations()) {
                try {
                    var pkValueStr = operation.getPrimaryKeyValue() != null ?
                            String.valueOf(operation.getPrimaryKeyValue()) : null;
                    var oldData = pkValueStr != null ? oldDataMap.get(pkValueStr) : null;
                    
                    log.debug("记录操作记录 - pkValue={}, oldData={}", pkValueStr, oldData);
                    
                    recordSingleOperationLog(operation, parseResult, interceptConfig, columnMap,
                            oldData, originalSql, avgExecutionTime, operatorInfo);
                } catch (Exception e) {
                    log.error("记录单条操作记录失败: table={}, pk={}",
                            interceptConfig.getTableName(), operation.getPrimaryKeyValue(), e);
                }
            }

            log.info("操作记录记录完成: table={}, type={}, count={}, operator={}",
                    interceptConfig.getTableName(), parseResult.getSqlType(), operationCount,
                    operatorInfo.getOperatorName());

        } catch (Exception e) {
            log.error("记录操作记录失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 记录单条操作记录
     */
    private void recordSingleOperationLog(SqlParseResult.SingleOperation operation, SqlParseResult parseResult,
                                              OperationConfig interceptConfig, Map<String, EntityMeta> columnMap,
                                             Map<String, Object> oldData, String originalSql, int executionTime,
                                             OperatorInfo operatorInfo) {
        // 检查是否是软删除操作（UPDATE 将 deleted 设置为 1）
        var isSoftDelete = false;
        var actualOperationType = parseResult.getSqlType();
        
        if ("UPDATE".equals(parseResult.getSqlType()) && operation.getSetColumns() != null) {
            var deletedNewValue = operation.getSetColumns().get("deleted");
            var deletedOldValue = oldData != null ? getValueFromMapIgnoreCase(oldData, "deleted") : null;
            
            // 判断 deleted 新值是否为 1
            var deletedIsOne = deletedNewValue != null &&
                (deletedNewValue.equals(1) || deletedNewValue.equals(1L) || "1".equals(String.valueOf(deletedNewValue)));
            
            // 判断旧值是否为 0 或不存在（旧数据不存在时保守判断）
            var deletedWasZero = deletedOldValue == null ||
                deletedOldValue.equals(0) || deletedOldValue.equals(0L) || "0".equals(String.valueOf(deletedOldValue));
            
            // 如果 deleted 被设置为 1，且之前是 0 或未知，则视为删除操作
            if (deletedIsOne && deletedWasZero) {
                isSoftDelete = true;
                actualOperationType = "DELETE";
                log.debug("检测到软删除操作: table={}, pk={}, deleted: {} -> {}", 
                        interceptConfig.getTableName(), operation.getPrimaryKeyValue(), deletedOldValue, deletedNewValue);
            }
        }
        
        // 创建操作记录
        var operationLog = new OperationLog();
        operationLog.setCode(operationLog.generateCode());
        operationLog.setOperationType(actualOperationType);
        operationLog.setOperationDesc(buildOperationDesc(actualOperationType, interceptConfig, parseResult.isBatchOperation()));
        operationLog.setTargetTable(parseResult.getTableName());
        operationLog.setTargetRecordId(operation.getPrimaryKeyValue() != null ?
                String.valueOf(operation.getPrimaryKeyValue()) : null);
        operationLog.setTargetRecordName(getBizKeyValue(oldData, operation, interceptConfig));
        operationLog.setConfigTableName(interceptConfig.getTableName());
        operationLog.setSqlType(parseResult.getSqlType());
        operationLog.setSqlStatement(originalSql);
        operationLog.setExecutionTime(executionTime);
        operationLog.setCreateTime(LocalDateTime.now());

        // 设置操作人信息
        operationLog.setOperatorCode(operatorInfo.getOperatorCode());
        operationLog.setOperatorName(operatorInfo.getOperatorName());
        operationLog.setOperatorDeptName(operatorInfo.getOperatorDeptName());
        log.debug("设置操作人: code={}, name={}", operatorInfo.getOperatorCode(), operatorInfo.getOperatorName());

        // 生成变更详情（对于软删除，传递实际的 DELETE 类型）
        var modifiedParseResult = isSoftDelete ? 
                createModifiedParseResult(parseResult, "DELETE") : parseResult;
        var details = generateChangeDetails(operation, modifiedParseResult, columnMap, oldData);
        operationLog.setChangeCount(details.size());

        // 保存操作记录
        operationLogAppService.logOperationWithDetails(operationLog, details);

        log.debug("操作记录记录成功: table={}, pk={}, type={}, details={}",
                interceptConfig.getTableName(), operation.getPrimaryKeyValue(), actualOperationType, details.size());
    }
    
    /**
     * 创建修改后的解析结果（用于软删除场景）
     */
    private SqlParseResult createModifiedParseResult(SqlParseResult original, String newSqlType) {
        return SqlParseResult.builder()
                .sqlType(newSqlType)
                .tableName(original.getTableName())
                .batchOperation(original.isBatchOperation())
                .batchSize(original.getBatchSize())
                .batchOperations(original.getAllOperations())
                .originalSql(original.getOriginalSql())
                .build();
    }

    /**
     * 构建操作描述
     */
    private String buildOperationDesc(String operationType, OperationConfig interceptConfig, boolean isBatchOperation) {
        var operationDesc = switch (operationType) {
            case "INSERT" -> "创建";
            case "UPDATE" -> "更新";
            case "DELETE" -> "删除";
            default -> "操作";
        };

        if (isBatchOperation) {
            return "批量" + operationDesc + interceptConfig.getTableComment();
        }
        return operationDesc + interceptConfig.getTableComment();
    }

    /**
     * 获取业务标识值
     */
    private String getBizKeyValue(Map<String, Object> oldData, SqlParseResult.SingleOperation operation,
                                    OperationConfig interceptConfig) {
        var bizKeyColumn = interceptConfig.getBizKeyColumn();
        if (bizKeyColumn == null || bizKeyColumn.isEmpty()) {
            bizKeyColumn = "update_by";
        }

        // 先从旧数据中获取
        if (oldData != null) {
            var value = getValueFromMapIgnoreCase(oldData, bizKeyColumn);
            if (value != null) {
                return value.toString();
            }
        }

        // 从SET子句中获取（UPDATE操作）
        if (operation.getSetColumns() != null) {
            for (var entry : operation.getSetColumns().entrySet()) {
                if (entry.getKey().equalsIgnoreCase(bizKeyColumn)) {
                    var value = entry.getValue();
                    return value != null ? value.toString() : null;
                }
            }
        }

        // 对于INSERT操作，从新数据中获取
        if (operation.getColumns() != null && operation.getValues() != null) {
            for (var i = 0; i < operation.getColumns().size(); i++) {
                if (operation.getColumns().get(i).equalsIgnoreCase(bizKeyColumn) && i < operation.getValues().size()) {
                    var value = operation.getValues().get(i);
                    return value != null ? value.toString() : null;
                }
            }
        }

        return null;
    }

    /**
     * 生成变更详情
     */
    private List<OperationLogDetail> generateChangeDetails(SqlParseResult.SingleOperation operation,
                                                               SqlParseResult parseResult,
                                                               Map<String, EntityMeta> columnMap,
                                                               Map<String, Object> oldData) {
        var details = new ArrayList<OperationLogDetail>();

        var tableName = parseResult.getTableName();
        var recordId = operation.getPrimaryKeyValue() != null ?
                String.valueOf(operation.getPrimaryKeyValue()) : "";

        log.debug("生成变更详情 - recordId={}, oldData={}", recordId, oldData);

        switch (parseResult.getSqlType()) {
            case "INSERT":
                if (operation.getColumns() != null) {
                    for (var i = 0; i < operation.getColumns().size(); i++) {
                        var columnName = operation.getColumns().get(i);
                        var newValue = i < operation.getValues().size() ? operation.getValues().get(i) : null;

                        if (!shouldRecordColumn(columnMap, columnName)) {
                            continue;
                        }

                        var detail = createChangeDetail(tableName, recordId, columnName,
                                columnMap, null, newValue, OperationLogDetail.ChangeType.ADD);
                        details.add(detail);
                    }
                }
                break;

            case "UPDATE":
                if (operation.getSetColumns() != null) {
                    for (var entry : operation.getSetColumns().entrySet()) {
                        var columnName = entry.getKey();
                        var newValue = entry.getValue();

                        if (!shouldRecordColumn(columnMap, columnName)) {
                            continue;
                        }

                        var oldValue = getValueFromMapIgnoreCase(oldData, columnName);
                        
                        log.debug("UPDATE字段: {} -> oldValue={}, newValue={}", columnName, oldValue, newValue);

                        // 比较前先格式化，避免类型差异导致误判（如 Enum vs String）
                        var oldFormatted = formatValue(oldValue);
                        var newFormatted = formatValue(newValue);
                        if (Objects.equals(oldFormatted, newFormatted)) {
                            continue;
                        }

                        var detail = createChangeDetail(tableName, recordId, columnName,
                                columnMap, oldValue, newValue, OperationLogDetail.ChangeType.MODIFY);
                        details.add(detail);
                    }
                }
                break;

            case "DELETE":
                if (oldData != null) {
                    for (var entry : oldData.entrySet()) {
                        var columnName = entry.getKey();
                        var oldValue = entry.getValue();

                        if (!shouldRecordColumn(columnMap, columnName)) {
                            continue;
                        }

                        var detail = createChangeDetail(tableName, recordId, columnName,
                                columnMap, oldValue, null, OperationLogDetail.ChangeType.DELETE);
                        details.add(detail);
                    }
                }
                break;
        }

        return details;
    }

    /**
     * 从 Map 中获取值（忽略大小写）
     */
    private Object getValueFromMapIgnoreCase(Map<String, Object> map, String key) {
        if (map == null || key == null) {
            return null;
        }
        var value = map.get(key);
        if (value != null) {
            return value;
        }
        for (var entry : map.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 格式化值（处理 LocalDateTime 等类型）
     */
    private String formatValue(Object value) {
        if (value == null) {
            return null;
        }
        // 处理 Enum 类型，使用 name() 方法
        if (value instanceof Enum<?>) {
            return ((Enum<?>) value).name();
        }
        // 处理 LocalDateTime 类型，转换为友好格式
        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        // 处理 LocalDate 类型
        if (value instanceof java.time.LocalDate) {
            return ((java.time.LocalDate) value).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        }
        // 处理 java.sql.Timestamp 类型
        if (value instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) value).toLocalDateTime()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        // 处理 java.util.Date 类型
        if (value instanceof java.util.Date) {
            return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((java.util.Date) value);
        }
        // 其他类型直接 toString
        return value.toString();
    }

    /**
     * 是否需要记录该字段
     */
    private boolean shouldRecordColumn(Map<String, EntityMeta> columnMap, String columnName) {
        if (columnMap == null || columnMap.isEmpty()) {
            return true;
        }

        var columnConfig = findColumnConfig(columnMap, columnName);
        if (columnConfig == null) {
            return true;
        }

        // EntityMeta doesn't have isRecorded - default to true for all columns
        return true;
    }

    /**
     * 创建变更详情对象
     */
    private OperationLogDetail createChangeDetail(String tableName, String recordId, String columnName,
                                                    Map<String, EntityMeta> columnMap,
                                                    Object oldValue, Object newValue, int changeType) {
        var detail = new OperationLogDetail();
        detail.setTableName(tableName);
        detail.setRecordId(recordId);
        detail.setFieldName(columnName);
        detail.setColumnName(columnName);
        detail.setOldValue(formatValue(oldValue));
        detail.setNewValue(formatValue(newValue));
        detail.setChangeType(changeType);
        detail.setCreateTime(LocalDateTime.now());

        var columnConfig = findColumnConfig(columnMap, columnName);
        if (columnConfig != null) {
            var displayName = columnConfig.getFieldName();
            if (displayName == null || displayName.isEmpty()) {
                displayName = columnName;
            }
            detail.setDisplayName(displayName);
            detail.setFieldDesc(columnConfig.getFieldType());
            detail.setOldValueDisplay(detail.getOldValue());
            detail.setNewValueDisplay(detail.getNewValue());
        } else {
            detail.setDisplayName(columnName);
            detail.setOldValueDisplay(detail.getOldValue());
            detail.setNewValueDisplay(detail.getNewValue());
        }

        return detail;
    }

    /**
     * 查找字段配置（支持大小写不敏感匹配）
     */
    private EntityMeta findColumnConfig(Map<String, EntityMeta> columnMap, String columnName) {
        if (columnMap == null || columnName == null) {
            return null;
        }
        var config = columnMap.get(columnName);
        if (config != null) {
            return config;
        }
        for (var entry : columnMap.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(columnName)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 脱敏处理敏感值
     */
    private String maskSensitiveValue(String value) {
        if (value == null || value.length() <= 4) {
            return "****";
        }
        return value.substring(0, 2) + "****" + value.substring(value.length() - 2);
    }

    /**
     * 判断值是否是参数占位符
     * 参数占位符形式：? 或 :paramName
     * 字面量值（如数字、字符串）不是占位符
     */
    private boolean isParameterPlaceholder(Object value) {
        if (value == null) {
            return false;
        }
        // 如果是字符串类型，检查是否是占位符格式
        if (value instanceof String strValue) {
            var trimmed = strValue.trim();
            // ? 是最常见的占位符
            if ("?".equals(trimmed)) {
                return true;
            }
            // :xxx 形式的命名参数
            if (trimmed.startsWith(":") && trimmed.length() > 1) {
                return true;
            }
            return false;
        }
        // 数字、Boolean 等类型是字面量，不是占位符
        return false;
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
    }

    /**
     * 从缓存获取表操作配置（60秒过期）
     * 参照数据行权限模块缓存策略
     */
    private OperationConfig getInterceptConfigFromCache(String tableName) {
        var clazz = this.getClass();
        var method = "getInterceptConfig";
        var params = new LinkedHashMap<String, Object>();
        params.put("tableName", tableName);

        var cacheValue = MemoryCacheUtil.GetCache(clazz, method, params);

        if ((cacheValue != null && cacheValue.getValue() != null)) {
            return (OperationConfig) cacheValue.getValue();
        }

        var config = operationConfigAppService.getByTableName(tableName);

        MemoryCacheUtil.SetCache(clazz, method, params, config, 60);

        return config;
    }
}
