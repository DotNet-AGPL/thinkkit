package com.thinkkit.sysModule.sysUser.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysUser.domain.User.Status;
import com.thinkkit.sysModule.sysUser.dto.UserManageDto;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysUser.application.UserAppService;
import com.thinkkit.sysModule.sysUser.vo.UserManageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户管理控制器
 * 提供用户信息的CRUD操作
 **/
@Tag(name = "用户管理", description = "用户信息相关接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserAppService userAppService;

    @Operation(summary = "获取当前用户信息", description = "获取当前登录用户的详细信息")
    @GetMapping("/me")
    public Result<UserManageVo.DetailVo> getCurrentUser(@AuthenticationPrincipal User user) {
        if (user == null) {
            return Result.error(401, "unauthorized");
        }
        var currentUser = userAppService.getCurrentUser(user.getCode());
        return Result.success(currentUser);
    }

    @Operation(summary = "更新当前用户资料", description = "更新当前登录用户的个人资料（备注）")
    @PutMapping("/me")
    public Result<Void> updateCurrentUser(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UserManageDto.UpdateProfileDto request) {
        if (user == null) {
            return Result.error(401, "unauthorized");
        }
        userAppService.updateCurrentUserProfile(user.getId(), request.getRemarks());
        return Result.success();
    }

    // ==================== 用户管理功能（支持多部门）====================

    /**
     * 创建用户（支持同时设置多个部门）
     */
    @Operation(summary = "创建用户", description = "创建新用户，支持同时设置多个部门并指定主部门")
    @PostMapping
    public Result<User> createUser(@Valid @RequestBody UserManageDto.CreateDto request) {
        var user = userAppService.createUser(request);
        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 更新用户（支持同时更新部门关系）
     */
    @Operation(summary = "更新用户", description = "更新用户信息，支持同时更新部门关系（完整替换）")
    @PutMapping
    public Result<User> updateUser(@Valid @RequestBody UserManageDto.UpdateDto request) {
        var user = userAppService.updateUser(request);
        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 删除用户
     */
    @Operation(summary = "删除用户", description = "删除指定用户（逻辑删除），同时删除其所有部门关系")
    @DeleteMapping("/{code}")
    public Result<Void> deleteUser(
            @Parameter(description = "用户编码", example = "ADMIN001")
            @PathVariable String code) {
        userAppService.deleteUserByCode(code);
        return Result.success();
    }

    /**
     * 获取用户详情（包含部门信息）
     */
    @Operation(summary = "获取用户详情", description = "获取用户详细信息及其所有部门关联")
    @GetMapping("/{code}")
    public Result<UserManageVo.DetailVo> getUserDetail(
            @Parameter(description = "用户编码", example = "ADMIN001")
            @PathVariable String code) {
        var userDetail = userAppService.getUserDetailByCode(code);
        return Result.success(userDetail);
    }

    /**
     * 分页查询用户列表
     */
    @Operation(summary = "分页查询用户", description = "分页查询用户列表，支持关键词搜索和部门筛选（包含子部门）")
    @GetMapping("/page")
    public Result<Page<UserManageVo.PageVo>> getUserPage(
            @Parameter(description = "页码", example = "1")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小", example = "10")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "关键词（搜索用户名、昵称、账号、手机号）")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "部门编码筛选（包含该部门及其所有子部门下的用户）")
            @RequestParam(required = false) String deptCode,
            @Parameter(description = "状态筛选")
            @RequestParam(required = false) Status status) {
        var userPageVO = userAppService.getUserPageVo(page, size, keyword, deptCode, status);
        return Result.success(userPageVO);
    }

    /**
     * 重置用户密码
     */
    @Operation(summary = "重置密码", description = "重置指定用户的密码")
    @PutMapping("/{code}/reset-password")
    public Result<Void> resetPassword(
            @Parameter(description = "用户编码", example = "ADMIN001")
            @PathVariable String code,
            @Parameter(description = "新密码，缺省 123456", example = "123456")
            @RequestParam(required = false) String newPassword) {
        userAppService.resetPasswordByCode(code, newPassword != null ? newPassword : "123456");
        return Result.success();
    }

    /**
     * 修改当前用户密码
     */
    @Operation(summary = "修改密码", description = "当前登录用户修改自己的密码")
    @PutMapping("/me/password")
    public Result<Void> changePassword(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UserManageDto.ChangePasswordDto request) {
        if (user == null) {
            return Result.error(401, "unauthorized");
        }
        userAppService.changePassword(user.getId(), request);
        return Result.success();
    }
}
