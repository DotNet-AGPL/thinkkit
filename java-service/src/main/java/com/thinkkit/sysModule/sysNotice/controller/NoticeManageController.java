package com.thinkkit.sysModule.sysNotice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysNotice.dto.NoticeManageDto;
import com.thinkkit.sysModule.sysNotice.application.NoticeAppService;
import com.thinkkit.sysModule.sysNotice.vo.NoticeManageVo;
import com.thinkkit.sysModule.sysUser.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * 系统公告管理控制器（管理员）
 */
@Tag(name = "系统公告管理", description = "系统公告管理接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/notice/manage")
@RequiredArgsConstructor
public class NoticeManageController {

    private final NoticeAppService noticeAppService;

    /**
     * 分页查询
     */
    @Operation(summary = "分页查询系统公告")
    @GetMapping("/page")
    public Result<Page<NoticeManageVo.PageVo>> page(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "公告类型") @RequestParam(required = false) String noticeType,
            @Parameter(description = "状态") @RequestParam(required = false) Boolean status,
            @AuthenticationPrincipal User user) {
        requireAdmin(user);
        return Result.success(noticeAppService.getPage(page, size, keyword, noticeType, status));
    }

    /**
     * 按编码获取详情
     */
    @Operation(summary = "按编码获取系统公告详情")
    @GetMapping("/code/{code}")
    public Result<NoticeManageVo.DetailVo> getByCode(
            @Parameter(description = "编码") @PathVariable String code,
            @AuthenticationPrincipal User user) {
        requireAdmin(user);
        return Result.success(noticeAppService.getDetailByCode(code));
    }

    /**
     * 创建
     */
    @Operation(summary = "创建系统公告")
    @PostMapping
    public Result<NoticeManageVo.DetailVo> create(
            @RequestBody NoticeManageDto.SaveDto dto,
            @AuthenticationPrincipal User user) {
        requireAdmin(user);
        return Result.success(noticeAppService.create(dto));
    }

    /**
     * 更新
     */
    @Operation(summary = "更新系统公告")
    @PutMapping("/code/{code}")
    public Result<NoticeManageVo.DetailVo> update(
            @Parameter(description = "编码") @PathVariable String code,
            @RequestBody NoticeManageDto.SaveDto dto,
            @AuthenticationPrincipal User user) {
        requireAdmin(user);
        return Result.success(noticeAppService.update(code, dto));
    }

    /**
     * 切换状态
     */
    @Operation(summary = "切换系统公告状态")
    @PutMapping("/code/{code}/status")
    public Result<Void> toggleStatus(
            @Parameter(description = "编码") @PathVariable String code,
            @Parameter(description = "状态") @RequestParam Boolean status,
            @AuthenticationPrincipal User user) {
        requireAdmin(user);
        noticeAppService.toggleStatus(code, status);
        return Result.success();
    }

    /**
     * 删除（逻辑删除）
     */
    @Operation(summary = "删除系统公告")
    @DeleteMapping("/code/{code}")
    public Result<Void> delete(
            @Parameter(description = "编码") @PathVariable String code,
            @AuthenticationPrincipal User user) {
        requireAdmin(user);
        noticeAppService.delete(code);
        return Result.success();
    }

    private void requireAdmin(User user) {
        if (user == null || !user.isAdmin()) {
            throw new BusinessException(403, "无权限访问");
        }
    }
}
