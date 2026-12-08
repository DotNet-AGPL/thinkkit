package com.thinkkit.sysModule.sysBusinessFile.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysBusinessFile.dto.BusinessFileManageDto;
import com.thinkkit.sysModule.sysBusinessFile.application.BusinessFileAppService;
import com.thinkkit.sysModule.sysBusinessFile.vo.BusinessFileManageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 业务文件管理控制器
 */
@Tag(name = "业务文件管理", description = "业务文件管理接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/business-file/manage")
@RequiredArgsConstructor
public class BusinessFileManageController {

    private final BusinessFileAppService businessFileAppService;

    /**
     * 分页查询
     */
    @Operation(summary = "分页查询业务文件")
    @GetMapping("/page")
    public Result<Page<BusinessFileManageVo.PageVo>> page(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "关键词") @RequestParam(required = false) String keyword) {
        return Result.success(businessFileAppService.getPage(page, size, keyword));
    }

    /**
     * 按编码获取详情
     */
    @Operation(summary = "按编码获取业务文件详情")
    @GetMapping("/code/{code}")
    public Result<BusinessFileManageVo.PageVo> getByCode(
            @Parameter(description = "编码") @PathVariable String code) {
        return Result.success(businessFileAppService.getDetailByCode(code));
    }

    /**
     * 创建
     */
    @Operation(summary = "创建业务文件")
    @PostMapping
    public Result<BusinessFileManageVo.PageVo> create(@RequestBody BusinessFileManageDto.SaveDto dto) {
        return Result.success(businessFileAppService.create(dto));
    }

    /**
     * 更新
     */
    @Operation(summary = "更新业务文件")
    @PutMapping("/code/{code}")
    public Result<BusinessFileManageVo.PageVo> update(
            @Parameter(description = "编码") @PathVariable String code,
            @RequestBody BusinessFileManageDto.SaveDto dto) {
        return Result.success(businessFileAppService.update(code, dto));
    }

    /**
     * 删除（逻辑删除）
     */
    @Operation(summary = "删除业务文件")
    @DeleteMapping("/code/{code}")
    public Result<Void> delete(
            @Parameter(description = "编码") @PathVariable String code) {
        businessFileAppService.delete(code);
        return Result.success();
    }
}
