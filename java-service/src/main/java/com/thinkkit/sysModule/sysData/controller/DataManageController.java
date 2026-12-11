package com.thinkkit.sysModule.sysData.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysData.application.DataAdminAppService;
import com.thinkkit.sysModule.sysData.application.DataPermissionGuard;
import com.thinkkit.sysModule.sysData.domain.DataModels.SqlExecuteRequest;
import com.thinkkit.sysModule.sysData.domain.DataModels.TableRowsQuery;
import com.thinkkit.sysModule.sysData.dto.DataAdminDto;
import com.thinkkit.sysModule.sysData.vo.DataAdminVo;
import com.thinkkit.sysModule.sysUser.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据管理接口（表浏览 + SQL 操作台）。
 * <p>浏览/查询：{@code sys:data}；写操作：{@code sys:data:write}。</p>
 */
@Tag(name = "数据管理", description = "表浏览 + SQL 操作台")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/data")
@RequiredArgsConstructor
public class DataManageController {

    private final DataAdminAppService dataAdminAppService;

    private final DataPermissionGuard guard;

    // ==================== 表浏览 ====================

    /**
     * 表列表（行数 / 列数 / 拉链标记 / 中文名）。
     */
    @Operation(summary = "表列表")
    @GetMapping("/tables")
    public Result<List<DataAdminVo.Table>> tables(@AuthenticationPrincipal User user) {
        guard.require(user, DataPermissionGuard.DATA);
        return Result.success(dataAdminAppService.getTables());
    }

    /**
     * 表详情（列 / 索引 / DDL）。
     */
    @Operation(summary = "表详情")
    @GetMapping("/tables/{tableName}")
    public Result<DataAdminVo.TableDetail> table(
            @Parameter(description = "表名") @PathVariable String tableName,
            @AuthenticationPrincipal User user) {
        guard.require(user, DataPermissionGuard.DATA);
        return Result.success(dataAdminAppService.getTable(tableName));
    }

    /**
     * 分页读取表数据。
     */
    @Operation(summary = "分页读取表数据")
    @GetMapping("/tables/{tableName}/rows")
    public Result<DataAdminVo.Rows> rows(
            @Parameter(description = "表名") @PathVariable String tableName,
            @Parameter(description = "页码") @RequestParam(required = false) Integer page,
            @Parameter(description = "每页大小") @RequestParam(required = false) Integer size,
            @Parameter(description = "排序列") @RequestParam(required = false) String orderBy,
            @Parameter(description = "是否倒序") @RequestParam(required = false) Boolean desc,
            @Parameter(description = "关键字") @RequestParam(required = false) String keyword,
            @Parameter(description = "是否包含历史版本") @RequestParam(required = false) Boolean history,
            @AuthenticationPrincipal User user) {
        guard.require(user, DataPermissionGuard.DATA);

        var query = new TableRowsQuery(tableName, page, size, orderBy, desc, keyword, history);
        return Result.success(dataAdminAppService.getRows(query));
    }

    // ==================== SQL 操作台 ====================

    /**
     * 执行查询（仅 SELECT / WITH）。
     */
    @Operation(summary = "执行查询")
    @PostMapping("/query")
    public Result<DataAdminVo.Execute> query(
            @RequestBody DataAdminDto.Query dto,
            HttpServletRequest request,
            @AuthenticationPrincipal User user) {
        guard.require(user, DataPermissionGuard.DATA);

        var executeRequest = buildRequest(dto.getSql(), false, user, request);
        return Result.success(dataAdminAppService.execute(executeRequest, null));
    }

    /**
     * 执行增删改（需 sys:data:write + 确认文本）。
     */
    @Operation(summary = "执行写操作")
    @PostMapping("/execute")
    public Result<DataAdminVo.Execute> execute(
            @RequestBody DataAdminDto.Execute dto,
            HttpServletRequest request,
            @AuthenticationPrincipal User user) {
        guard.require(user, DataPermissionGuard.DATA_WRITE);

        var executeRequest = buildRequest(dto.getSql(), true, user, request);
        return Result.success(dataAdminAppService.execute(executeRequest, dto.getConfirm()));
    }

    /**
     * 执行历史。
     */
    @Operation(summary = "执行历史")
    @GetMapping("/history")
    public Result<Page<DataAdminVo.QueryLog>> history(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User user) {
        guard.require(user, DataPermissionGuard.DATA);
        return Result.success(dataAdminAppService.getHistory(page, size));
    }

    private static SqlExecuteRequest buildRequest(String sql, boolean allowDml, User user, HttpServletRequest request) {
        var operatorName = user.getNickname() != null && !user.getNickname().isBlank()
                ? user.getNickname()
                : user.getUsername();

        return new SqlExecuteRequest(sql, user.getCode(), operatorName, request.getRemoteAddr(), allowDml);
    }
}
