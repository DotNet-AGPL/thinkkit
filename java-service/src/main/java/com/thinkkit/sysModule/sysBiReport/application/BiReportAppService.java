package com.thinkkit.sysModule.sysBiReport.application;

import com.thinkkit.common.scd2.Scd2Template;
import cn.hutool.json.JSONUtil;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.sysModule.sysBiReport.domain.BiReport.Status;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory.QueryResult;
import com.thinkkit.sysModule.sysBiReport.dto.*;
import com.thinkkit.sysModule.sysBiReport.domain.BiReport;
import com.thinkkit.sysModule.sysBiReport.domain.BiReportQuery;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistoryRepository;
import com.thinkkit.sysModule.sysBiReport.domain.BiReportRepository;
import com.thinkkit.sysModule.sysBiReport.vo.*;
import com.thinkkit.sysModule.sysPermission.domain.EntityMeta;
import com.thinkkit.sysModule.sysPermission.domain.EntityMetaRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.*;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.thinkkit.sysModule.sysBiReport.vo.BiReportManageVo;
import com.thinkkit.sysModule.sysBiReport.vo.BiReportHistoryVo;
import com.thinkkit.sysModule.sysBiReport.dto.BiReportViewDto;
import com.thinkkit.sysModule.sysBiReport.dto.BiReportManageDto;
import com.thinkkit.sysModule.sysBiReport.vo.BiReportViewVo;

@Slf4j
@Service
@RequiredArgsConstructor
public class BiReportAppService {

    private final Scd2Template scd2;

    private final BiReportRepository biReportRepository;
    private final BiQueryHistoryRepository biQueryHistoryRepository;
    private final EntityMetaRepository entityMetaMapper;
    private final BiSqlExecutor biSqlExecutor;

    // ==================== 报表管理 ====================

    /**
     * SCD2：更新一律走「关旧开新」
     */
    public boolean toggleStatus(Long id, Status status) {
        var old = biReportRepository.findById(id);
        if (old == null) {
            return false;
        }
        var next = old.copy();
        next.setStatus(status);
        return scd2.update(old, next);
    }

    public BiReport getById(Long id) {
        return biReportRepository.findById(id);
    }

    public IPage<BiReport> pageReports(int pageNum, int pageSize, String code, String reportName,
                                       BiReport.ReportType reportType, BiReport.Status status) {
        var query = new BiReportQuery(code, reportName, reportType, null, null, status);
        var result = biReportRepository.page(query, Math.max(pageNum, 1), Math.max(pageSize, 1));
        fillViewStats(result.getRecords());
        return result;
    }

    public BiReport getByReportCode(String reportCode) {
        var report = biReportRepository.selectByReportCode(reportCode);
        fillViewStats(java.util.Collections.singletonList(report));
        return report;
    }

    /**
     * 报表查看记录（谁、何时、参数、IP）
     */
    public IPage<BiQueryHistory> getHistory(String reportCode, int pageNum, int pageSize,
                                            LocalDateTime start, LocalDateTime end, Boolean isExport) {
        return biQueryHistoryRepository.selectHistoryPage(reportCode, pageNum, pageSize, start, end, isExport);
    }

    /**
     * 用查看流水聚合 viewCount / lastViewTime（报表表不再维护计数列）
     */
    private void fillViewStats(java.util.List<BiReport> reports) {
        if (reports == null || reports.isEmpty()) {
            return;
        }
        var codes = reports.stream()
                .filter(java.util.Objects::nonNull)
                .map(BiReport::getCode)
                .filter(org.apache.commons.lang3.StringUtils::isNotBlank)
                .distinct()
                .toList();
        if (codes.isEmpty()) {
            return;
        }

        var statsByCode = new java.util.HashMap<String, java.util.Map<String, Object>>();
        for (var row : biQueryHistoryRepository.selectViewStats(codes)) {
            var code = org.apache.commons.collections4.MapUtils.getString(row, "reportCode");
            if (code != null) {
                statsByCode.put(code, row);
            }
        }

        for (var report : reports) {
            if (report == null) {
                continue;
            }
            var row = statsByCode.get(report.getCode());
            report.setViewCount(org.apache.commons.collections4.MapUtils.getInteger(row, "viewCount", 0));
            report.setLastViewTime(row == null ? null
                    : new cn.hutool.json.JSONObject(row).getLocalDateTime("lastViewTime", null));
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createReport(BiReportManageDto.SaveDto createDTO) {
        if (StringUtils.isNotBlank(createDTO.getCode()) && biReportRepository.existsByReportCode(createDTO.getCode(), null)) {
            throw new RuntimeException("报表编码已存在: " + createDTO.getCode());
        }

        if (StringUtils.isNotBlank(createDTO.getDataTableName()) && !StringUtils.isNotBlank(createDTO.getTableName())) {
            createDTO.setTableName(createDTO.getDataTableName());
        }

        var report = createDTO.toEntity();
        report.setCode(StringUtils.isNotBlank(createDTO.getCode()) ? createDTO.getCode() : report.generateCode());

        if (report.getStatus() == null) {
            report.setStatus(Status.ENABLED);
        }
        biReportRepository.insert(report);

        return report.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean updateReport(Long id, BiReportManageDto.SaveDto updateDTO) {
        var existReport = biReportRepository.findById(id);
        if (existReport == null) {
            throw new RuntimeException("报表不存在: " + id);
        }

        var report = existReport.copy();

        if (StringUtils.isNotBlank(updateDTO.getDataTableName()) && !StringUtils.isNotBlank(updateDTO.getTableName())) {
            updateDTO.setTableName(updateDTO.getDataTableName());
        }

        updateDTO.applyTo(report);

        return scd2.update(existReport, report);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean deleteReport(Long id) {
        var report = biReportRepository.findById(id);
        if (report == null) {
            return false;
        }
        biReportRepository.deleteById(report.getId());
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long copyReport(Long id, String newReportCode, String newReportName) {
        var source = biReportRepository.findById(id);
        if (source == null) {
            throw new RuntimeException("源报表不存在: " + id);
        }

        if (biReportRepository.existsByReportCode(newReportCode, null)) {
            throw new RuntimeException("报表编码已存在: " + newReportCode);
        }

        var newReport = source.copy();

        newReport.setId(null);
        newReport.setUid(null);
        newReport.setValidFrom(null);
        newReport.setValidTo(null);
        newReport.setDeleted(false);
        newReport.setCode(newReportCode);
        newReport.setReportName(newReportName);
        newReport.setCreateTime(null);
        newReport.setUpdateTime(null);
        newReport.setCreateByCode(null);
        newReport.setUpdateByCode(null);

        biReportRepository.insert(newReport);

        return newReport.getId();
    }

    // ==================== 报表查询 ====================

    public List<BiReport> getAllEnabled() {
        return biReportRepository.selectAllEnabled();
    }

    public List<BiReport> getUserAuthorizedReports(Long userId) {
        return biReportRepository.selectAllEnabled();
    }

    public List<BiReport> getByDataTableName(String dataTableName) {
        return biReportRepository.selectByDataTableName(dataTableName);
    }

    // ==================== 报表执行 ====================

    public BiReportViewVo.ExecuteResultVo executeReport(BiReportViewDto.ExecuteDto executeDTO) {
        if (StringUtils.isBlank(executeDTO.getCode())) {
            throw new RuntimeException("请指定报表编码");
        }
        var report = biReportRepository.selectByReportCode(executeDTO.getCode());

        if (report == null) {
            throw new RuntimeException("报表不存在");
        }

        if (!report.isEnabled()) {
            throw new RuntimeException("报表已禁用");
        }

        var params = executeDTO.getParams() != null ? executeDTO.getParams() : new HashMap<String, Object>();

        var sql = buildQuerySql(report, params, executeDTO.getFilterConfigs(), executeDTO.getSortConfigs());

        var pageNum = executeDTO.getPageNum();
        var pageSize = report.getValidPageSize(executeDTO.getPageSize() != null ? executeDTO.getPageSize() : 0);

        var queryResult = (BiSqlExecutor.BiQueryResult)null;
        if (report.hasPaginationEnabled()) {
           queryResult = biSqlExecutor.executeQuery(sql, params, pageNum != null ? pageNum : 1, pageSize);
        } else {
            queryResult = biSqlExecutor.executeQuery(sql, params);
        }

        var result = new BiReportViewVo.ExecuteResultVo();
        result.setCode(report.getCode());
        result.setReportName(report.getReportName());
        result.setData(queryResult.getData());
        result.setTotal(queryResult.getTotal());
        result.setPageNum(pageNum != null ? pageNum : 1);
        result.setPageSize(pageSize);
        result.setExecutionTime(queryResult.getExecutionTime());
        result.setFromCache(false);
        result.setColumns(getReportColumns(report.getId()));

        return result;
    }

    public String buildQuerySql(BiReport report, Map<String, Object> params) {
        return buildQuerySql(report, params, null, null);
    }

    private String buildQuerySql(BiReport report, Map<String, Object> params,
                                  List<BiReportViewDto.FilterConfig> dynamicFilters,
                                  List<BiReportViewDto.SortDto> dynamicSorts) {
        if (StringUtils.isNotBlank(report.getQuerySql())) {
            return report.getQuerySql();
        }

        var sql = new StringBuilder("SELECT ");

if (StringUtils.isNotBlank(report.getQueryFields())) {
var fields = parseJsonList(report.getQueryFields(),
                    BiReportJoinConfig.FieldConfig.class);

            if (fields != null && !fields.isEmpty()) {
                var selectFields = new ArrayList<String>();
                for (var field : fields) {
                    if (field.getIsDisplay() != null && field.getIsDisplay() == false) {
                        continue;
                    }

                    var fieldExpr = new StringBuilder();
                    var fieldExpression = field.getFieldExpression();

                    if (StringUtils.isNotBlank(field.getAggregateFunction()) &&
                            !"NONE".equalsIgnoreCase(field.getAggregateFunction())) {
                        fieldExpr.append(field.getAggregateFunction()).append("(")
                                .append(fieldExpression).append(")");
                    } else {
                        fieldExpr.append(fieldExpression);
                    }

                    var alias = field.getAlias();
                    if (!StringUtils.isNotBlank(alias)) {
                        alias = generateFieldAlias(field);
                    }
                    if (StringUtils.isNotBlank(alias)) {
                        fieldExpr.append(" AS ").append(alias);
                    }

                    selectFields.add(fieldExpr.toString());
                }

                if (!selectFields.isEmpty()) {
                    sql.append(String.join(", ", selectFields));
                } else {
                    sql.append("*");
                }
            } else {
                sql.append("*");
            }
        } else {
            sql.append("*");
        }

        sql.append(" FROM ").append(report.getTableName());

        var joinClause = buildJoinClause(report);
        if (StringUtils.isNotBlank(joinClause)) {
            sql.append(" ").append(joinClause);
        }

        var whereClause = buildWhereClause(report, params, dynamicFilters);
        if (StringUtils.isNotBlank(whereClause)) {
            sql.append(" WHERE ").append(whereClause);
        }

        if (StringUtils.isNotBlank(report.getQueryGroupBy())) {
            sql.append(" GROUP BY ").append(report.getQueryGroupBy());
        }

        if (StringUtils.isNotBlank(report.getQueryHaving())) {
            sql.append(" HAVING ").append(report.getQueryHaving());
        }

        var orderByClause = buildOrderByClause(report, dynamicSorts);
        if (StringUtils.isNotBlank(orderByClause)) {
            sql.append(" ORDER BY ").append(orderByClause);
        }

        return sql.toString();
    }

    private String buildJoinClause(BiReport report) {
        var queryJoins = report.getQueryJoins();
        if (!StringUtils.isNotBlank(queryJoins)) {
            return null;
        }

try {
            var joins = parseJsonList(queryJoins, BiReportJoinConfig.class);

            if (joins == null || joins.isEmpty()) {
                return null;
            }

            var joinClause = new StringBuilder();
            for (var join : joins) {
                var joinSql = join.buildJoinSql();
                if (StringUtils.isNotBlank(joinSql)) {
                    joinClause.append(" ").append(joinSql);
                }
            }

            return joinClause.toString().trim();
        } catch (Exception e) {
            log.error("解析queryJoins失败: {}", e.getMessage());
            return null;
        }
    }

    private String buildWhereClause(BiReport report, Map<String, Object> params,
                                     List<BiReportViewDto.FilterConfig> dynamicFilters) {
        var allConditions = new ArrayList<String>();

        var queryWhere = report.getQueryWhere();
        if (StringUtils.isNotBlank(queryWhere)) {
            if (queryWhere.trim().startsWith("[")) {
                try {
                    var filters = parseJsonList(queryWhere, BiReportViewDto.FilterConfig.class);

                    if (filters != null && !filters.isEmpty()) {
                        for (var filter : filters) {
                            var condition = buildFilterCondition(filter, params);
                            if (StringUtils.isNotBlank(condition)) {
                                allConditions.add(condition);
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("解析queryWhere JSON失败，将作为原始SQL处理: {}", e.getMessage());
                    allConditions.add(queryWhere);
                }
            } else {
                allConditions.add(queryWhere);
            }
        }

        if (allConditions.isEmpty() && StringUtils.isNotBlank(report.getQueryParams())) {
            var conditionFromParams = buildWhereFromQueryParams(report, params);
            if (StringUtils.isNotBlank(conditionFromParams)) {
                allConditions.add(conditionFromParams);
            }
        }

        if (dynamicFilters != null && !dynamicFilters.isEmpty()) {
            for (var filter : dynamicFilters) {
                var condition = buildFilterCondition(filter, params);
                if (StringUtils.isNotBlank(condition)) {
                    allConditions.add(condition);
                }
            }
        }

        return allConditions.isEmpty() ? null : String.join(" AND ", allConditions);
    }

    private String buildWhereFromQueryParams(BiReport report, Map<String, Object> params) {
        var queryParamsJson = report.getQueryParams();
        if (!StringUtils.isNotBlank(queryParamsJson)) {
            return null;
        }

        try {
            var paramConfigs = parseJsonList(queryParamsJson, BiReportParamConfig.class);

            if (paramConfigs == null || paramConfigs.isEmpty()) {
                return null;
            }

            var conditions = new ArrayList<String>();

            for (var paramConfig : paramConfigs) {
                var paramKey = paramConfig.getParamKey();
                if (!StringUtils.isNotBlank(paramKey)) {
                    continue;
                }

                if (params == null || !params.containsKey(paramKey)) {
                    continue;
                }

                var paramValue = params.get(paramKey);
                if (paramValue == null || "".equals(paramValue.toString().trim())) {
                    continue;
                }

                var tableName = paramConfig.getTableName();
                var columnName = paramConfig.getColumnNameOrFieldName();

                if (!StringUtils.isNotBlank(tableName) || !StringUtils.isNotBlank(columnName)) {
                    log.warn("queryParams配置缺少tableName或columnName: paramKey={}", paramKey);
                    continue;
                }

                var operator = paramConfig.getOperator();
                if (!StringUtils.isNotBlank(operator)) {
                    operator = "LIKE";
                }

                var expression = tableName + "." + columnName;
                var value = paramValue.toString();
                var condition = buildConditionFromParam(expression, operator, value, paramConfig.getParamType());
                
                if (StringUtils.isNotBlank(condition)) {
                    conditions.add(condition);
                }
            }

            return conditions.isEmpty() ? null : String.join(" AND ", conditions);
        } catch (Exception e) {
            log.error("解析queryParams失败: {}", e.getMessage());
            return null;
        }
    }

    private String buildConditionFromParam(String expression, String operator, String value, String paramType) {
        if (!StringUtils.isNotBlank(value)) {
            return null;
        }

        switch (operator.toUpperCase()) {
            case "LIKE":
                return expression + " LIKE '%" + escapeSqlValue(value) + "%'";
            case "NOT_LIKE":
                return expression + " NOT LIKE '%" + escapeSqlValue(value) + "%'";
            case "LEFT_LIKE":
                return expression + " LIKE '" + escapeSqlValue(value) + "%'";
            case "RIGHT_LIKE":
                return expression + " LIKE '%" + escapeSqlValue(value) + "'";
            case "IN":
                return expression + " IN (" + formatInValues(value) + ")";
            case "NOT_IN":
                return expression + " NOT IN (" + formatInValues(value) + ")";
            case "BETWEEN":
                var betweenValues = value.split(",");
                if (betweenValues.length == 2) {
                    return expression + " BETWEEN '" + escapeSqlValue(betweenValues[0].trim())
                            + "' AND '" + escapeSqlValue(betweenValues[1].trim()) + "'";
                }
                return null;
            case "IS_NULL":
                return expression + " IS NULL";
            case "IS_NOT_NULL":
                return expression + " IS NOT NULL";
            default:
                var formattedValue = formatParamValue(value, paramType);
                return expression + " " + operator + " " + formattedValue;
        }
    }

    private String formatParamValue(String value, String paramType) {
        if (value == null || value.isEmpty()) {
            return "NULL";
        }

        if ("NUMBER".equalsIgnoreCase(paramType)) {
            return value;
        }

        return "'" + escapeSqlValue(value) + "'";
    }

    private String buildOrderByClause(BiReport report, List<BiReportViewDto.SortDto> dynamicSorts) {
        if (dynamicSorts != null && !dynamicSorts.isEmpty()) {
            var sortedSorts = dynamicSorts.stream()
                    .sorted(Comparator.comparing(
                            s -> s.getPriority() != null ? s.getPriority() : Integer.MAX_VALUE,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .collect(Collectors.toList());

            var orderClauses = new ArrayList<String>();
            for (var sortConfig : sortedSorts) {
                var clause = sortConfig.toOrderByClause();
                if (StringUtils.isNotBlank(clause)) {
                    orderClauses.add(clause);
                }
            }

            if (!orderClauses.isEmpty()) {
                return String.join(", ", orderClauses);
            }
        }

        if (StringUtils.isNotBlank(report.getQueryOrderBy())) {
            return report.getQueryOrderBy();
        }

        if (StringUtils.isNotBlank(report.getQueryFields())) {
            var fields = parseJsonList(report.getQueryFields(), BiReportJoinConfig.FieldConfig.class);

            if (fields != null && !fields.isEmpty()) {
                var sortFields = fields.stream()
                        .filter(f -> Boolean.TRUE.equals(f.getIsOrderBy()))
                        .sorted(Comparator.comparing(
                                f -> f.getDisplayOrder() != null ? f.getDisplayOrder() : Integer.MAX_VALUE,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .collect(Collectors.toList());

                if (!sortFields.isEmpty()) {
var orderClauses = new ArrayList<String>();
                    for (var field : sortFields) {
                        var fieldName = StringUtils.isNotBlank(field.getAlias()) ?
                                field.getAlias() : field.getFieldExpression();
                        var direction = "DESC".equalsIgnoreCase(field.getOrderDirection()) ? "DESC" : "ASC";
                        orderClauses.add(fieldName + " " + direction);
                    }
                    if (!orderClauses.isEmpty()) {
                        return String.join(", ", orderClauses);
                    }
                }
            }
        }

        return null;
    }

    private String buildFilterCondition(BiReportViewDto.FilterConfig filter, Map<String, Object> params) {
        var expression = filter.getExpression();
        if (!StringUtils.isNotBlank(expression)) {
            expression = filter.getTableName() + "." + filter.getColumnName();
        }

        var operator = filter.getOperator();
        if (!StringUtils.isNotBlank(operator)) {
            operator = "=";
        }

        if ("IS_NULL".equalsIgnoreCase(operator)) {
            return expression + " IS NULL";
        }
        if ("IS_NOT_NULL".equalsIgnoreCase(operator)) {
            return expression + " IS NOT NULL";
        }

        var rawValue = (String)null;
        var paramType = filter.getParamType();
        
        if ("param".equals(filter.getValueType())) {
            var paramKey = filter.getParamKey();
            if (params != null && params.containsKey(paramKey)) {
                var paramValue = params.get(paramKey);
                if (paramValue == null) {
                    return null;
                }
                rawValue = paramValue.toString();
                if (rawValue.trim().isEmpty()) {
                    return null;
                }
            } else {
                return null;
            }
        } else {
            rawValue = filter.getValue();
            if (!StringUtils.isNotBlank(rawValue)) {
                return null;
            }
            paramType = "STRING";
        }

        switch (operator.toUpperCase()) {
            case "LIKE":
                return expression + " LIKE '%" + escapeSqlValue(rawValue) + "%'";
            case "NOT_LIKE":
                return expression + " NOT LIKE '%" + escapeSqlValue(rawValue) + "%'";
            case "LEFT_LIKE":
                return expression + " LIKE '" + escapeSqlValue(rawValue) + "%'";
            case "RIGHT_LIKE":
                return expression + " LIKE '%" + escapeSqlValue(rawValue) + "'";
            case "IN":
                return expression + " IN (" + formatInValues(rawValue) + ")";
            case "NOT_IN":
                return expression + " NOT IN (" + formatInValues(rawValue) + ")";
            case "BETWEEN":
                var betweenValues = rawValue.split(",");
                if (betweenValues.length == 2) {
                    return expression + " BETWEEN '" + escapeSqlValue(betweenValues[0].trim()) 
                            + "' AND '" + escapeSqlValue(betweenValues[1].trim()) + "'";
                }
                return null;
            default:
                var formattedValue = formatParamValue(rawValue, paramType);
                return expression + " " + operator + " " + formattedValue;
        }
    }

    private String formatConstantValue(String value) {
        if (value == null || value.isEmpty()) {
            return "NULL";
        }

        if ((value.startsWith("'") && value.endsWith("'")) ||
            (value.startsWith("\"") && value.endsWith("\""))) {
            return value;
        }

        if (value.matches("-?\\d+(\\.\\d+)?")) {
            return value;
        }

        if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
            return value;
        }

        if ("null".equalsIgnoreCase(value)) {
            return "NULL";
        }

        return "'" + escapeSqlValue(value) + "'";
    }

    private String formatValue(Object value, String paramType) {
        if (value == null) {
            return "NULL";
        }

        var strValue = value.toString();

        if ("NUMBER".equalsIgnoreCase(paramType)) {
            return strValue;
        }

        return "'" + escapeSqlValue(strValue) + "'";
    }

    private String formatInValues(String value) {
        var values = value.split(",");
        var sb = new StringBuilder();
        for (var i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("'").append(escapeSqlValue(values[i].trim())).append("'");
        }
        return sb.toString();
    }

    private String escapeSqlValue(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("'", "''");
    }

    public List<BiReportViewVo.ColumnVo> getReportColumns(Long reportId) {
        var report = biReportRepository.findById(reportId);
        if (report == null) {
            return Collections.emptyList();
        }

        if (StringUtils.isNotBlank(report.getQueryFields())) {
            var fields = parseJsonList(report.getQueryFields(), BiReportJoinConfig.FieldConfig.class);

            if (fields != null && !fields.isEmpty()) {
                return fields.stream()
                        .filter(f -> f.getIsDisplay() == null || f.getIsDisplay())
                        .map(f -> {
                            var info = new BiReportViewVo.ColumnVo();
                            var alias = f.getAlias();
                            if (!StringUtils.isNotBlank(alias)) {
                                alias = generateFieldAlias(f);
                            }
                            info.setColumnName(alias);
                            info.setDisplayName(StringUtils.isNotBlank(f.getDisplayName()) 
                                    ? f.getDisplayName() 
                                    : (StringUtils.isNotBlank(f.getColumnComment()) 
                                            ? f.getColumnComment() 
                                            : alias));
                            info.setDataType(f.getDataType());
                            info.setDisplayOrder(f.getDisplayOrder());
                            info.setIsDisplay(true);
                            info.setDictType(f.getDictType());
                            return info;
                        })
                        .sorted(Comparator.comparing(BiReportViewVo.ColumnVo::getDisplayOrder,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .collect(Collectors.toList());
            }
        }

        if (!StringUtils.isNotBlank(report.getDataTableName())) {
            return Collections.emptyList();
        }

        var columns = entityMetaMapper.findByTableName(report.getDataTableName());

        return columns.stream()
                .map(c -> {
                    var info = new BiReportViewVo.ColumnVo();
                    info.setColumnName(c.getColumnName());
                    info.setDisplayName(StringUtils.isNotBlank(c.getFieldName()) ? c.getFieldName() : c.getColumnName());
                    info.setDataType(c.getFieldType());
                    info.setDisplayOrder(0);
                    info.setIsDisplay(true);
                    info.setDictType(null);
                    return info;
                })
                .sorted(Comparator.comparing(BiReportViewVo.ColumnVo::getDisplayOrder,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    // ==================== 权限检查 ====================

    public boolean checkIsEnabled(Long reportId) {
        var report = biReportRepository.findById(reportId);
        if (report == null) {
            return false;
        }

        return report.isEnabled();
    }

    public boolean checkExportPermission(Long reportId, Long userId) {
        var report = biReportRepository.findById(reportId);
        if (report == null) {
            return false;
        }

        if (!report.hasExportEnabled()) {
            return false;
        }

        return report.isEnabled();
    }

    // ==================== 统计信息 ====================

    public void incrementViewCount(Long reportId) {
        // 查看次数改为按 sys_bi_query_history 流水聚合，不再写报表计数列
    }

    public BiReportManageVo.StatisticsVo getStatistics(String reportCode) {
        var todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        var todayEnd = todayStart.plusDays(1);
        var todayCount = biQueryHistoryRepository.countByReportCodeAndTimeRange(reportCode, todayStart, todayEnd);

        var weekStart = LocalDateTime.now().minusDays(7);
        var weekCount = biQueryHistoryRepository.countByReportCodeAndTimeRange(reportCode, weekStart, null);

        var reportStatisticsVO = biQueryHistoryRepository.statisticsByReportCode(reportCode, weekStart, null);

        reportStatisticsVO.setTodayCount(todayCount);
        reportStatisticsVO.setWeekCount(weekCount);

        return reportStatisticsVO;
    }

    // ==================== 查询历史 ====================


    public List<Map<String, Object>> getRecentReports(String userCode, Integer limit) {
        return biQueryHistoryRepository.selectRecentReportsByUser(userCode, limit != null ? limit : 10);
    }

    public boolean saveQueryHistory(BiQueryHistory history) {
        biQueryHistoryRepository.insert(history);
        return true;
    }

    // ==================== 辅助方法 ====================

    private <T> List<T> parseJsonList(String json, Class<T> elementType) {
        if (!StringUtils.isNotBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toList(json, elementType);
        } catch (Exception e) {
            log.error("解析JSON失败: {}", e.getMessage());
            return null;
        }
    }

    private <T> T parseJsonBean(String json, Class<T> beanType) {
        if (!StringUtils.isNotBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toBean(json, beanType);
        } catch (Exception e) {
            log.error("解析JSON失败: {}", e.getMessage());
            return null;
        }
    }

    private String generateFieldAlias(BiReportJoinConfig.FieldConfig field) {
        var tableName = field.getTableName();
        var columnName = field.getColumnName();

        if (StringUtils.isNotBlank(tableName) && StringUtils.isNotBlank(columnName)) {
            var cleanTableName = tableName.contains(".") 
                    ? tableName.substring(tableName.lastIndexOf(".") + 1) 
                    : tableName;
            return cleanTableName + "_" + columnName;
        }

        var expression = field.getFieldExpression();
        if (StringUtils.isNotBlank(expression) && expression.contains(".")) {
            var parts = expression.split("\\.");
            if (parts.length == 2) {
                var table = parts[0].trim();
                var column = parts[1].trim();
                var cleanTable = table.contains(".") 
                        ? table.substring(table.lastIndexOf(".") + 1) 
                        : table;
                return cleanTable + "_" + column;
            }
        }

        return null;
    }

    // ==================== 数据源 ====================

    public List<BiReportManageVo.TableColumnVo> getTableColumns(String tableName) {
        return entityMetaMapper.findByTableName(tableName).stream()
                .map(e -> BiReportManageVo.TableColumnVo.from(e))
                .toList();
    }

    public List<BiReportManageVo.DataSourceVo> getDataSources() {
        var allMetas = entityMetaMapper.findAll();
        return allMetas.stream()
                .collect(Collectors.groupingBy(
                        EntityMeta::getTableName,
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                metas -> {
                                    var first = metas.getFirst();
                                    return BiReportManageVo.DataSourceVo.from(first);
                                }
                        )
                ))
                .values()
                .stream()
                .toList();
    }
}
