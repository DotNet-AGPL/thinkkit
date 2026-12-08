package com.thinkkit.sysModule.sysBiReport.controller;

import com.thinkkit.common.scd2.Scd2Template;
import org.apache.commons.lang3.StringUtils;
import com.baomidou.mybatisplus.core.metadata.IPage;
import cn.hutool.json.JSONUtil;
import com.thinkkit.sysModule.sysBiReport.dto.BiReportManageDto;
import com.thinkkit.sysModule.sysBiReport.vo.BiReportViewVo;
import com.thinkkit.sysModule.sysBiReport.dto.BiReportViewDto;
import com.thinkkit.sysModule.sysBiReport.vo.BiReportHistoryVo;
import com.thinkkit.sysModule.sysBiReport.domain.BiReport.Status;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory.QueryResult;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory.ExportFormat;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory;
import com.thinkkit.sysModule.sysBiReport.domain.BiReport;
import com.thinkkit.sysModule.sysBiReport.vo.BiReportManageVo;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysBiReport.application.BiReportAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * BI报表 Controller
 * 提供报表管理、执行、导出等API接口
 **/
@Slf4j
@Tag(name = "BI报表管理", description = "BI报表配置、查询、导出等接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/bi-report")
@RequiredArgsConstructor
public class BiReportController {

    private final Scd2Template scd2;

    private final BiReportAppService biReportAppService;

    // ==================== 报表管理 ====================

    /**
     * 分页查询报表
     */
    @Operation(summary = "分页查询报表")
    @GetMapping
    public Result<IPage<BiReportManageVo.ReportVo>> page(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String reportName,
            @RequestParam(required = false) BiReport.ReportType reportType,
            @RequestParam(required = false) Status status) {
        var result = biReportAppService.pageReports(pageNum, pageSize, code, reportName, reportType, status);
        var voPage = new Page<BiReportManageVo.ReportVo>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(this::toReportVo).toList());
        return Result.success(voPage);
    }

    private BiReportManageVo.ReportVo toReportVo(BiReport report) {
        return BiReportManageVo.ReportVo.from(report);
    }

    /**
     * 根据报表编码获取报表
     */
    @Operation(summary = "根据报表编码获取报表")
    @GetMapping("/code/{reportCode}")
    public Result<BiReportManageVo.ReportVo> getByReportCode(
            @Parameter(description = "报表编码")             @PathVariable String reportCode) {
        var report = biReportAppService.getByReportCode(reportCode);
        if (report == null) {
            return Result.error("报表不存在");
        }
        return Result.success(toReportVo(report));
    }

    public Result<BiReport> getDetail(
            @Parameter(description = "报表ID") @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        var report = biReportAppService.getById(id);
        if (report == null) {
            return Result.error("报表不存在");
        }

        // 检查权限
        if (!biReportAppService.checkIsEnabled(id)) {
            return Result.error("无数据");
        }

        // 增加查看次数
        biReportAppService.incrementViewCount(id);

        return Result.success(report);
    }

    /**
     * 创建报表
     */
    @Operation(summary = "创建报表")
    @PostMapping
    public Result<Long> create(@RequestBody BiReportManageDto.SaveDto createDTO) {
        try {
            var id = biReportAppService.createReport(createDTO);
            return Result.success("创建成功", id);
        } catch (Exception e) {
            log.error("创建报表失败: {}", e.getMessage(), e);
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    @Operation(summary = "更新报表（ID）", description = "根据报表ID更新报表配置")
    @PutMapping("/{id}")
    public Result<String> update(
            @Parameter(description = "报表ID") @PathVariable Long id,
            @RequestBody BiReportManageDto.SaveDto updateDTO) {
        try {
            var success = biReportAppService.updateReport(id, updateDTO);
            return success ? Result.success("更新成功") : Result.error("更新失败");
        } catch (Exception e) {
            log.error("更新报表失败: {}", e.getMessage(), e);
            return Result.error("更新失败: " + e.getMessage());
        }
    }

    @Operation(summary = "删除报表（ID）", description = "根据报表ID逻辑删除报表")
    @DeleteMapping("/{id}")
    public Result<String> delete(
            @Parameter(description = "报表ID") @PathVariable Long id) {
        var success = biReportAppService.deleteReport(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    @Operation(summary = "复制报表（ID）", description = "根据报表ID复制一份新报表")
    @PostMapping("/{id}/copy")
    public Result<Long> copy(
            @Parameter(description = "报表ID") @PathVariable Long id,
            @Parameter(description = "新报表编码") @RequestParam String newReportCode,
            @Parameter(description = "新报表名称") @RequestParam String newReportName) {
        try {
            var newId = biReportAppService.copyReport(id, newReportCode, newReportName);
            return Result.success("复制成功", newId);
        } catch (Exception e) {
            log.error("复制报表失败: {}", e.getMessage(), e);
            return Result.error("复制失败: " + e.getMessage());
        }
    }

    @Operation(summary = "切换报表状态（ID）", description = "根据报表ID启用或禁用报表")
    @PutMapping("/{id}/status")
    public Result<String> toggleStatus(
            @Parameter(description = "报表ID") @PathVariable Long id,
            @Parameter(description = "状态: ENABLED-启用, DISABLED-禁用") @RequestParam Status status) {
        var success = biReportAppService.toggleStatus(id, status);
        return success ? Result.success("状态更新成功") : Result.error("状态更新失败");
    }

    // ==================== 按编码操作（前端 code 化路由）====================

    /**
     * 按编码更新报表
     */
    @Operation(summary = "按编码更新报表")
    @PutMapping("/code/{code}")
    public Result<String> updateByCode(
            @Parameter(description = "报表编码") @PathVariable String code,
            @RequestBody BiReportManageDto.SaveDto updateDTO) {
        try {
            var report = biReportAppService.getByReportCode(code);
            if (report == null) {
                return Result.error("报表不存在");
            }
            updateDTO.setCode(code);
            var success = biReportAppService.updateReport(report.getId(), updateDTO);
            return success ? Result.success("更新成功") : Result.error("更新失败");
        } catch (Exception e) {
            log.error("更新报表失败: {}", e.getMessage(), e);
            return Result.error("更新失败: " + e.getMessage());
        }
    }

    /**
     * 按编码删除报表
     */
    @Operation(summary = "按编码删除报表")
    @DeleteMapping("/code/{code}")
    public Result<String> deleteByCode(
            @Parameter(description = "报表编码") @PathVariable String code) {
        var report = biReportAppService.getByReportCode(code);
        if (report == null) {
            return Result.error("报表不存在");
        }
        var success = biReportAppService.deleteReport(report.getId());
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 按编码复制报表
     */
    @Operation(summary = "按编码复制报表")
    @PostMapping("/code/{code}/copy")
    public Result<String> copyByCode(
            @Parameter(description = "报表编码") @PathVariable String code,
            @Parameter(description = "新报表编码") @RequestParam String newReportCode,
            @Parameter(description = "新报表名称") @RequestParam String newReportName) {
        try {
            var report = biReportAppService.getByReportCode(code);
            if (report == null) {
                return Result.error("报表不存在");
            }
            biReportAppService.copyReport(report.getId(), newReportCode, newReportName);
            return Result.success("复制成功");
        } catch (Exception e) {
            log.error("复制报表失败: {}", e.getMessage(), e);
            return Result.error("复制失败: " + e.getMessage());
        }
    }

    /**
     * 按编码切换报表状态
     */
    @Operation(summary = "按编码切换报表状态")
    @PutMapping("/code/{code}/status")
    public Result<String> toggleStatusByCode(
            @Parameter(description = "报表编码") @PathVariable String code,
            @Parameter(description = "状态: ENABLED-启用, DISABLED-禁用") @RequestParam Status status) {
        var report = biReportAppService.getByReportCode(code);
        if (report == null) {
            return Result.error("报表不存在");
        }
        var success = biReportAppService.toggleStatus(report.getId(), status);
        return success ? Result.success("状态更新成功") : Result.error("状态更新失败");
    }

    /**
     * 按编码获取报表统计信息
     */
    @Operation(summary = "按编码获取报表统计信息")
    @GetMapping("/code/{code}/statistics")
    public Result<BiReportManageVo.StatisticsVo> getStatisticsByCode(
            @Parameter(description = "报表编码") @PathVariable String code) {
        return Result.success(biReportAppService.getStatistics(code));
    }

    /**
     * 记录报表导出历史
     */
    @Operation(summary = "记录报表导出历史")
    @PostMapping("/code/{code}/export-log")
    public Result<Void> recordExportLog(
            @Parameter(description = "报表编码") @PathVariable String code,
            @Parameter(description = "导出行数") @RequestParam(required = false) Integer rows,
            @Parameter(description = "导出格式") @RequestParam(required = false) String format,
            @AuthenticationPrincipal User user,
            HttpServletRequest request) {
        try {
            var report = biReportAppService.getByReportCode(code);
            if (report != null) {
                var history = new BiQueryHistory();
                history.setReportCode(report.getCode());
                history.setReportName(report.getReportName());
                history.setDataTableName(report.getDataTableName());
                history.setTableName(report.getTableName());
                history.setQueryUserCode(user != null ? user.getCode() : null);
                history.setQueryUserName(user != null ? user.getUsername() : null);
                history.setStartTime(LocalDateTime.now());
                history.setEndTime(LocalDateTime.now());
                history.setQueryResult(QueryResult.SUCCESS);
                history.setIsExport(true);
                history.setExportFormat(format != null ? ExportFormat.getByValue(format) : null);
                history.setExportRows(rows);
                history.setExportTime(LocalDateTime.now());
                history.setClientIp(getClientIp(request));
                history.setUserAgent(request.getHeader("User-Agent"));
                biReportAppService.saveQueryHistory(history);
            }
            return Result.success();
        } catch (Exception e) {
            log.error("记录导出历史失败: {}", e.getMessage(), e);
            return Result.error("记录导出历史失败: " + e.getMessage());
        }
    }

    /**
     * 报表查看记录（谁、何时、参数、IP）
     */
    @Operation(summary = "分页查询报表查看记录")
    @GetMapping("/code/{code}/history")
    public Result<BiReportHistoryVo.PageVo> getHistoryByCode(
            @Parameter(description = "报表编码") @PathVariable String code,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(required = false) Boolean isExport) {
        var startTime = StringUtils.isNotBlank(start) ? LocalDateTime.parse(start) : null;
        var endTime = StringUtils.isNotBlank(end) ? LocalDateTime.parse(end) : null;
        var page = biReportAppService.getHistory(code, pageNum, pageSize, startTime, endTime, isExport);

        var vo = new BiReportHistoryVo.PageVo();
        vo.setTotal(page.getTotal());
        vo.setSize((int) page.getSize());
        vo.setCurrent((int) page.getCurrent());
        vo.setRecords(page.getRecords().stream().map(BiReportHistoryVo.LogVo::from).toList());
        return Result.success(vo);
    }

    @Operation(summary = "按数据表查询报表", description = "查询引用指定数据表的报表列表")
    @GetMapping("/by-data-table/{dataTableName}")
    public Result<List<BiReport>> getByDataTableName(
            @Parameter(description = "数据表名") @PathVariable String dataTableName) {
        var reports = biReportAppService.getByDataTableName(dataTableName);
        return Result.success(reports);
    }

    // ==================== 数据源 ====================

    /**
     * 获取所有可用的数据源（去重后的实体列表）
     */
    @Operation(summary = "获取所有可用的数据源")
    @GetMapping("/data-sources")
    public Result<List<BiReportManageVo.DataSourceVo>> getDataSources() {
        var list = biReportAppService.getDataSources();
        return Result.success(list);
    }

    /**
     * 获取指定数据表的列元数据
     */
    @Operation(summary = "获取指定数据表的列元数据")
    @GetMapping("/data-sources/{tableName}/columns")
    public Result<List<BiReportManageVo.TableColumnVo>> getTableColumns(
            @Parameter(description = "表名") @PathVariable String tableName) {
        var columns = biReportAppService.getTableColumns(tableName);
        return Result.success(columns);
    }

    // ==================== 报表执行 ====================

    /**
     * 执行报表查询
     */
    @Operation(summary = "执行报表查询")
    @PostMapping("/execute")
    public Result<BiReportViewVo.ExecuteResultVo> execute(
            @RequestBody BiReportViewDto.ExecuteDto executeDTO,
            @AuthenticationPrincipal User user,
            HttpServletRequest request) {
        try {
            // 检查权限
            var report = executeDTO.getCode() != null ? biReportAppService.getByReportCode(executeDTO.getCode()) : null;

            if (report != null && !biReportAppService.checkIsEnabled(report.getId())) {
                return Result.error("无数据");
            }

            // 执行查询
            var result = biReportAppService.executeReport(executeDTO);

            // 保存查询历史
            var userCode = user != null ? user.getCode() : null;
            saveQueryHistory(executeDTO, result, userCode, request, true, null);

            return Result.success(result);
        } catch (Exception e) {
            log.error("执行报表查询失败: {}", e.getMessage(), e);

            // 保存失败历史
            saveQueryHistory(executeDTO, null, user != null ? user.getCode() : null, request, false, e.getMessage());

            return Result.error("查询失败: " + e.getMessage());
        }
    }

    @Operation(summary = "获取报表列配置（ID）", description = "根据报表ID获取列配置")
    @GetMapping("/{id}/columns")
    public Result<List<BiReportViewVo.ColumnVo>> getColumns(
            @Parameter(description = "报表ID") @PathVariable Long id) {
        var columns = biReportAppService.getReportColumns(id);
        return Result.success(columns);
    }

    @Operation(summary = "获取报表统计（编码）", description = "根据报表编码获取统计信息")
    @GetMapping("/statistics/{reportCode}")
    public Result<BiReportManageVo.StatisticsVo> getStatistics(
            @Parameter(description = "报表编码") @PathVariable String reportCode) {
        var statistics = biReportAppService.getStatistics(reportCode);
        return Result.success(statistics);
    }

    // ==================== 查询历史 ====================

    // ==================== 辅助方法 ====================

    /**
     * 保存查询历史
     */
    private void saveQueryHistory(BiReportViewDto.ExecuteDto executeDTO,
                                   BiReportViewVo.ExecuteResultVo result,
                                   String userCode,
                                   HttpServletRequest request,
                                   boolean success,
                                   String errorMessage) {
        try {
            var history = new BiQueryHistory();

            // 获取报表信息
            if (executeDTO.getCode() != null) {
                var report = biReportAppService.getByReportCode(executeDTO.getCode());
                if (report != null) {
                        history.setReportCode(report.getCode());
                    history.setReportName(report.getReportName());
                    history.setDataTableName(report.getDataTableName());
                    history.setTableName(report.getTableName());
                }
            }

            // 用户信息
            history.setQueryUserCode(userCode);

            // 查询参数
            if (executeDTO.getParams() != null) {
                history.setQueryParams(JSONUtil.toJsonStr(executeDTO.getParams()));
            }

            // 执行信息
            history.setStartTime(LocalDateTime.now());
            history.setEndTime(LocalDateTime.now());
            if (result != null) {
                history.setExecutionTime(result.getExecutionTime().intValue());
                history.setResultCount(result.getData() != null ? result.getData().size() : 0);
            }
            history.setQueryResult(success ? QueryResult.SUCCESS : QueryResult.FAILED);
            history.setErrorMessage(errorMessage);

            // 导出信息
            if (Boolean.TRUE.equals(executeDTO.getIsExport())) {
                history.setIsExport(true);
                history.setExportFormat(ExportFormat.getByValue(executeDTO.getExportFormat()));
                if (result != null) {
                    history.setExportRows(result.getData() != null ? result.getData().size() : 0);
                }
                history.setExportTime(LocalDateTime.now());
            } else {
                history.setIsExport(false);
            }

            // 客户端信息
            history.setClientIp(getClientIp(request));
            history.setUserAgent(request.getHeader("User-Agent"));

            biReportAppService.saveQueryHistory(history);
        } catch (Exception e) {
            log.error("保存查询历史失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 获取客户端IP
     */
    private String getClientIp(HttpServletRequest request) {
        var ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 处理多个IP的情况，取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
