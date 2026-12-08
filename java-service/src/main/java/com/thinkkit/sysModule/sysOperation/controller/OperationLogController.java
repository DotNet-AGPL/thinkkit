package com.thinkkit.sysModule.sysOperation.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysOperation.domain.OperationLog;
import com.thinkkit.sysModule.sysOperation.application.OperationLogAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import com.thinkkit.sysModule.sysOperation.vo.OperationLogManageVo;

/**
 * 操作记录 Controller
 */
@Tag(name = "操作记录管理", description = "操作记录查询、统计、清理等接口")
@RestController
@RequestMapping("/operation-log")
@RequiredArgsConstructor
public class OperationLogController {

    private final OperationLogAppService operationLogAppService;

    /**
     * 分页查询操作记录
     */
    @Operation(summary = "分页查询操作记录", description = "支持按操作类型、模块、时间等条件查询")
    @GetMapping
    public Result<IPage<OperationLogManageVo.LogVo>> page(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) String targetTable,
            @RequestParam(required = false) String operatorCode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(required = false) String keyword) {
        var page = new Page<OperationLog>(current, size);
        var result = operationLogAppService.getOperationLogPage(
                page, operationType, targetTable, operatorCode, startTime, endTime, keyword);

        var voPage = new Page<OperationLogManageVo.LogVo>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(this::toLogVo).toList());
        return Result.success(voPage);
    }

    private OperationLogManageVo.LogVo toLogVo(OperationLog entity) {
        return OperationLogManageVo.LogVo.from(entity);
    }

    @Operation(summary = "操作记录详情（ID）", description = "根据操作记录ID获取日志与变更明细")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getDetail(
            @Parameter(description = "操作记录ID") @PathVariable Long id) {
        var operationLog = operationLogAppService.getById(id);
        if (operationLog == null) {
            return Result.error("操作记录不存在");
        }

        // 查询变更详情
        var details = operationLogAppService.getOperationLogDetailById(id);

        var result = new HashMap<String, Object>();
        result.put("operationLog", operationLog);
        result.put("changeDetails", details);

        return Result.success(result);
    }

    /**
     * 按编码获取操作记录详情
     */
    @Operation(summary = "按编码获取操作记录详情", description = "包含变更详情（如果是更新操作）")
    @GetMapping("/code/{code}")
    public Result<OperationLogManageVo.DetailResponseVo> getDetailByCode(
            @Parameter(description = "操作记录编码") @PathVariable String code) {
        var operationLog = operationLogAppService.getByCode(code);
        if (operationLog == null) {
            return Result.error("操作记录不存在");
        }

        var details = operationLogAppService.getOperationLogDetailById(operationLog.getId());

        var response = new OperationLogManageVo.DetailResponseVo();
        response.setOperationLog(toLogVo(operationLog));
        response.setChangeDetails(details.stream().map(OperationLogManageVo.DetailVo::from).toList());

        return Result.success(response);
    }

    /**
     * 获取操作类型列表
     */
    @Operation(summary = "获取操作类型列表", description = "用于下拉筛选")
    @GetMapping("/operation-types")
    public Result<List<OperationLogManageVo.TypeOptionVo>> getOperationTypes() {
        var types = operationLogAppService.getOperationTypes().stream().map(m -> new OperationLogManageVo.TypeOptionVo()
                .setValue(m.get("value"))
                .setLabel(m.get("label"))).toList();
        return Result.success(types);
    }
}
