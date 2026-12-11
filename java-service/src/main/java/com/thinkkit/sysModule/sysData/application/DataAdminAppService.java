package com.thinkkit.sysModule.sysData.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.page.Paged;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysData.domain.DataModels.SqlExecuteRequest;
import com.thinkkit.sysModule.sysData.domain.DataModels.SqlExecution;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableDetail;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableRows;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableRowsQuery;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableSummary;
import com.thinkkit.sysModule.sysData.domain.DataQueryLog;
import com.thinkkit.sysModule.sysData.domain.DataQueryLogRepository;
import com.thinkkit.sysModule.sysData.domain.SqlGuard;
import com.thinkkit.sysModule.sysData.domain.SqlStatementKind;
import com.thinkkit.sysModule.sysData.infrastructure.persistence.DataIntrospector;
import com.thinkkit.sysModule.sysData.infrastructure.persistence.SqlConsoleExecutor;
import com.thinkkit.sysModule.sysData.vo.DataAdminVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 数据管理（表浏览 + SQL 操作台）。
 * <p>权限码在控制器层校验（sys:data 浏览 / sys:data:write 写入），本层只做业务编排。</p>
 */
@Service
@RequiredArgsConstructor
public class DataAdminAppService {

    private final DataIntrospector introspector;

    private final SqlConsoleExecutor executor;

    private final DataQueryLogRepository logRepository;

    /**
     * 表列表。
     */
    public List<DataAdminVo.Table> getTables() {
        return introspector.getTables().stream().map(DataAdminAppService::toVo).toList();
    }

    /**
     * 表详情（列 / 索引 / DDL）。
     */
    public DataAdminVo.TableDetail getTable(String tableName) {
        return toVo(introspector.getTable(tableName));
    }

    /**
     * 分页读取表数据。
     */
    public DataAdminVo.Rows getRows(TableRowsQuery query) {
        return toVo(introspector.queryRows(query));
    }

    /**
     * 执行 SQL。写操作需二次确认文本：UPDATE 填目标表名，DELETE 填 DELETE。
     */
    public DataAdminVo.Execute execute(SqlExecuteRequest request, String confirm) {
        var analysis = SqlGuard.analyze(request.sql());

        if (analysis.isDml() && !request.allowDml()) {
            throw new BusinessException(403, "当前入口只允许查询，写操作请使用执行接口");
        }

        validateConfirm(analysis, confirm);

        return toVo(executor.execute(request));
    }

    /**
     * 执行历史（倒序分页）。
     */
    public Page<DataAdminVo.QueryLog> getHistory(int page, int size) {
        var safePage = Math.max(page, 1);
        var safeSize = Math.min(Math.max(size, 1), 100);

        Paged<DataQueryLog> paged = logRepository.findHistory(safePage, safeSize);

        var result = new Page<DataAdminVo.QueryLog>(safePage, safeSize, paged.total());
        result.setRecords(paged.records().stream().map(DataAdminAppService::toVo).toList());
        return result;
    }

    // ==================== 校验 ====================

    private static void validateConfirm(com.thinkkit.sysModule.sysData.domain.SqlAnalysis analysis, String confirm) {
        if (analysis.kind() != SqlStatementKind.DML) {
            return;
        }

        var expected = switch (analysis.primaryKeyword()) {
            case "UPDATE" -> analysis.tables().isEmpty() ? null : analysis.tables().getFirst();
            case "DELETE" -> "DELETE";
            default -> null;
        };

        if (expected == null) {
            return;
        }

        if (confirm == null || !confirm.strip().equalsIgnoreCase(expected)) {
            throw new BusinessException(400, "请输入确认文本「" + expected + "」后再执行");
        }
    }

    // ==================== 映射 ====================

    private static DataAdminVo.Table toVo(TableSummary model) {
        var vo = new DataAdminVo.Table();
        vo.setName(model.name());
        vo.setComment(model.comment());
        vo.setRowCount(model.rowCount());
        vo.setColumnCount(model.columnCount());
        vo.setIsScd2(model.isScd2());
        return vo;
    }

    private static DataAdminVo.Column toVo(com.thinkkit.sysModule.sysData.domain.DataModels.TableColumn model) {
        var vo = new DataAdminVo.Column();
        vo.setName(model.name());
        vo.setDataType(model.dataType());
        vo.setNotNull(model.notNull());
        vo.setIsPrimaryKey(model.primaryKey());
        vo.setDefaultValue(model.defaultValue());
        vo.setComment(model.comment());
        vo.setIsSensitive(model.sensitive());
        return vo;
    }

    private static DataAdminVo.Index toVo(com.thinkkit.sysModule.sysData.domain.DataModels.TableIndex model) {
        var vo = new DataAdminVo.Index();
        vo.setName(model.name());
        vo.setUnique(model.unique());
        vo.setColumns(model.columns());
        return vo;
    }

    private static DataAdminVo.TableDetail toVo(TableDetail model) {
        var vo = new DataAdminVo.TableDetail();
        vo.setName(model.name());
        vo.setComment(model.comment());
        vo.setDdl(model.ddl());
        vo.setIsScd2(model.isScd2());
        vo.setColumns(model.columnDetails().stream().map(DataAdminAppService::toVo).toList());
        vo.setIndexes(model.indexes().stream().map(DataAdminAppService::toVo).toList());
        return vo;
    }

    private static DataAdminVo.Rows toVo(TableRows model) {
        var vo = new DataAdminVo.Rows();
        vo.setTable(model.table());
        vo.setColumns(model.columns());
        vo.setRows(model.rows());
        vo.setTotal(model.total());
        vo.setPage(model.page());
        vo.setSize(model.size());
        vo.setDurationMs(model.durationMs());
        vo.setIncludeHistory(model.includeHistory());
        return vo;
    }

    private static DataAdminVo.Execute toVo(SqlExecution model) {
        var vo = new DataAdminVo.Execute();
        vo.setKind(model.kind() == SqlStatementKind.DML ? "DML" : "QUERY");
        vo.setKeyword(model.keyword());
        vo.setColumns(model.columns());
        vo.setRows(model.rows());
        vo.setAffectedRows(model.affectedRows());
        vo.setDurationMs(model.durationMs());
        vo.setTruncated(model.truncated());
        vo.setIsScd2Table(model.isScd2Table());
        vo.setBackupFile(model.backupFile());
        return vo;
    }

    private static DataAdminVo.QueryLog toVo(DataQueryLog model) {
        var vo = new DataAdminVo.QueryLog();
        vo.setId(model.getId());
        vo.setOperatorCode(model.getOperatorCode());
        vo.setOperatorName(model.getOperatorName());
        vo.setSqlText(model.getSqlText());
        vo.setStatementType(model.getStatementType());
        vo.setTargetTable(model.getTargetTable());
        vo.setAffectedRows(model.getAffectedRows());
        vo.setDurationMs(model.getDurationMs());
        vo.setSuccess(model.getSuccess());
        vo.setErrorMessage(model.getErrorMessage());
        vo.setIpAddress(model.getIpAddress());
        vo.setCreateTime(model.getCreateTime());
        return vo;
    }
}
