package com.thinkkit.sysModule.sysOperation.controller;

import com.thinkkit.sysModule.sysOperation.dto.OperationConfigManageDto;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysOperation.domain.OperationConfig;
import com.thinkkit.sysModule.sysOperation.application.OperationConfigAppService;
import com.thinkkit.sysModule.sysOperation.vo.OperationConfigManageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "操作记录配置", description = "表级操作记录策略管理")
@RestController
@RequestMapping("/operation-config")
@RequiredArgsConstructor
public class OperationConfigController {

    private final OperationConfigAppService operationConfigAppService;

    @Operation(summary = "获取可用实体列表")
    @GetMapping("/entities")
    public Result<List<OperationConfigManageVo.EntityInfoVo>> getEntities() {
        var entities = operationConfigAppService.getAvailableEntities();
        return Result.success(entities);
    }

    @Operation(summary = "获取表的字段列表")
    @GetMapping("/table/{tableName}/fields")
    public Result<List<OperationConfigManageVo.FieldInfoVo>> getTableFields(
            @Parameter(description = "表名") @PathVariable String tableName) {
        var fields = operationConfigAppService.getTableFields(tableName);
        return Result.success(fields);
    }

    @Operation(summary = "分页查询配置")
    @GetMapping("/page")
    public Result<IPage<OperationConfig>> page(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "表名") @RequestParam(required = false) String tableName) {
        return Result.success(operationConfigAppService.getPage(tableName, page, size));
    }

    public Result<OperationConfig> getById(
            @Parameter(description = "配置ID") @PathVariable Long id) {
        var config = operationConfigAppService.getById(id);
        if (config == null) {
            return Result.error("配置不存在");
        }
        return Result.success(config);
    }

    @Operation(summary = "按表名查询配置", description = "根据表名查询操作配置")
    @GetMapping("/table/{tableName}")
    public Result<OperationConfig> getByTableName(
            @Parameter(description = "表名") @PathVariable String tableName) {
        var config = operationConfigAppService.getByTableName(tableName);
        if (config == null) {
            return Result.error("配置不存在");
        }
        return Result.success(config);
    }

    @Operation(summary = "创建配置")
    @PostMapping
    public Result<String> create(@RequestBody OperationConfigManageDto.ConfigDto dto) {
        var config = dto.toEntity();
        var existConfig = operationConfigAppService.getByTableName(config.getTableName());
        if (existConfig != null) {
            return Result.error("该表已存在配置");
        }
        operationConfigAppService.save(config);
        return Result.success("创建成功");
    }

    @Operation(summary = "更新配置（ID）", description = "根据配置ID更新操作配置")
    @PutMapping("/{id}")
    public Result<String> update(
            @Parameter(description = "配置ID") @PathVariable Long id,
            @RequestBody OperationConfigManageDto.ConfigDto dto) {
        operationConfigAppService.update(id, dto);
        return Result.success("更新成功");
    }

    @Operation(summary = "删除配置（ID）", description = "根据配置ID删除操作配置")
    @DeleteMapping("/{id}")
    public Result<String> delete(
            @Parameter(description = "配置ID") @PathVariable Long id) {
        operationConfigAppService.removeById(id);
        return Result.success("删除成功");
    }

    @Operation(summary = "切换拦截状态（ID）", description = "根据配置ID开启或关闭数据拦截")
    @PutMapping("/{id}/toggle-intercept")
    public Result<String> toggleIntercept(
            @Parameter(description = "配置ID") @PathVariable Long id,
            @Parameter(description = "是否开启") @RequestParam Boolean enabled) {
        operationConfigAppService.toggleIntercept(id, enabled);
        return Result.success("状态更新成功");
    }

    @Operation(summary = "按编码更新配置")
    @PutMapping("/code/{code}")
    public Result<String> updateByCode(
            @Parameter(description = "配置编码") @PathVariable String code,
            @RequestBody OperationConfigManageDto.ConfigDto dto) {
        var exist = operationConfigAppService.getByCode(code);
        if (exist == null) {
            return Result.error("配置不存在");
        }
        operationConfigAppService.update(exist.getId(), dto);
        return Result.success("更新成功");
    }

    @Operation(summary = "按编码删除配置")
    @DeleteMapping("/code/{code}")
    public Result<String> deleteByCode(
            @Parameter(description = "配置编码") @PathVariable String code) {
        var exist = operationConfigAppService.getByCode(code);
        if (exist == null) {
            return Result.error("配置不存在");
        }
        operationConfigAppService.removeById(exist.getId());
        return Result.success("删除成功");
    }

    @Operation(summary = "按编码切换拦截状态")
    @PutMapping("/code/{code}/toggle-intercept")
    public Result<String> toggleInterceptByCode(
            @Parameter(description = "配置编码") @PathVariable String code,
            @Parameter(description = "是否开启") @RequestParam Boolean enabled) {
        var exist = operationConfigAppService.getByCode(code);
        if (exist == null) {
            return Result.error("配置不存在");
        }
        operationConfigAppService.toggleIntercept(exist.getId(), enabled);
        return Result.success("状态更新成功");
    }
}
