package com.thinkkit.sysModule.sysPersonalFile.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysPersonalFile.dto.PersonalFileManageDto;
import com.thinkkit.sysModule.sysPersonalFile.application.PersonalFileAppService;
import com.thinkkit.sysModule.sysPersonalFile.vo.PersonalFileManageVo;
import com.thinkkit.sysModule.sysUser.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * 个人文件管理控制器
 */
@Tag(name = "个人文件管理", description = "个人文件管理接口（按创建人隔离）")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/personal-file/manage")
@RequiredArgsConstructor
public class PersonalFileManageController {

    private final PersonalFileAppService personalFileAppService;

    /**
     * 分页查询
     */
    @Operation(summary = "分页查询个人文件")
    @GetMapping("/page")
    public Result<Page<PersonalFileManageVo.PageVo>> page(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "关键词") @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal User user) {
        var userCode = user != null ? user.getCode() : null;
        return Result.success(personalFileAppService.getPage(page, size, keyword, userCode));
    }

    /**
     * 按编码获取详情
     */
    @Operation(summary = "按编码获取个人文件详情")
    @GetMapping("/code/{code}")
    public Result<PersonalFileManageVo.PageVo> getByCode(
            @Parameter(description = "编码") @PathVariable String code,
            @AuthenticationPrincipal User user) {
        var userCode = user != null ? user.getCode() : null;
        return Result.success(personalFileAppService.getDetailByCode(code, userCode));
    }

    /**
     * 创建
     */
    @Operation(summary = "创建个人文件")
    @PostMapping
    public Result<PersonalFileManageVo.PageVo> create(
            @RequestBody PersonalFileManageDto.SaveDto dto,
            @AuthenticationPrincipal User user) {
        var userCode = user != null ? user.getCode() : null;
        return Result.success(personalFileAppService.create(dto, userCode));
    }

    /**
     * 更新
     */
    @Operation(summary = "更新个人文件")
    @PutMapping("/code/{code}")
    public Result<PersonalFileManageVo.PageVo> update(
            @Parameter(description = "编码") @PathVariable String code,
            @RequestBody PersonalFileManageDto.SaveDto dto,
            @AuthenticationPrincipal User user) {
        var userCode = user != null ? user.getCode() : null;
        return Result.success(personalFileAppService.update(code, dto, userCode));
    }

    /**
     * 删除（逻辑删除）
     */
    @Operation(summary = "删除个人文件")
    @DeleteMapping("/code/{code}")
    public Result<Void> delete(
            @Parameter(description = "编码") @PathVariable String code,
            @AuthenticationPrincipal User user) {
        var userCode = user != null ? user.getCode() : null;
        personalFileAppService.delete(code, userCode);
        return Result.success();
    }
}
