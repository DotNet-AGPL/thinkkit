package com.thinkkit.sysModule.sysRelation.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysRole.dto.RoleManageDto;
import com.thinkkit.sysModule.sysRole.domain.Role;
import com.thinkkit.sysModule.sysRelation.application.RoleAppService;
import com.thinkkit.sysModule.sysRelation.application.RoleMemberAppService;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;
import com.thinkkit.sysModule.sysMenu.vo.MenuManageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 角色管理控制器
 * 提供角色管理、用户权限查询等接口
 **/
@Slf4j
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
@Tag(name = "角色管理", description = "角色管理")
public class RoleController {

    private final RoleAppService roleService;
    private final RoleMemberAppService roleMemberService;

    // ==================== 角色基础管理 ====================

    @PostMapping
    @Operation(summary = "创建角色", description = "创建新角色，可同时分配菜单权限")
    public Result<Role> createRole(@Valid @RequestBody RoleManageDto.CreateDto dto) {
        var role = roleService.createRole(dto);
        return Result.success("创建成功", role);
    }

    @PutMapping("/{code}")
    @Operation(summary = "更新角色", description = "更新角色信息及菜单权限")
    public Result<Role> updateRole(
            @Parameter(description = "角色编码") @PathVariable String code,
            @Valid @RequestBody RoleManageDto.CreateDto dto) {
        var role = roleService.updateRole(code, dto);
        return Result.success("更新成功", role);
    }

    @DeleteMapping("/{code}")
    @Operation(summary = "删除角色", description = "删除角色（系统角色不允许删除）")
    public Result<String> deleteRole(
            @Parameter(description = "角色编码") @PathVariable String code) {
        roleService.deleteRole(code);
        return Result.success("删除成功");
    }

    @Operation(summary = "获取角色详情", description = "根据编码获取角色详细信息")
    public Result<RoleManageVo.DetailVo> getRoleByCode(
            @Parameter(description = "角色编码") @PathVariable String code) {
        var role = roleService.getRoleByCode(code);
        if (role == null) {
            return Result.error("角色不存在");
        }
        var vo = convertToVO(role);
        vo.setMenuCodes(roleMemberService.getRoleMenuCodes(role.getCode()));
        return Result.success(vo);
    }

    @GetMapping("/list")
    @Operation(summary = "获取所有启用的角色", description = "获取所有启用的角色列表")
    public Result<List<RoleManageVo.DetailVo>> getAllEnabledRoles() {
        var roles = roleService.getAllEnabledRoles();
        return Result.success(roles);
    }

    @Operation(summary = "修改角色状态", description = "启用或禁用角色")
    public Result<String> updateRoleStatus(
            @Parameter(description = "角色编码") @PathVariable String code,
            @Parameter(description = "状态：true-启用，false-禁用") @PathVariable Boolean status) {
        roleService.updateRoleStatus(code, status);
        return Result.success("状态更新成功");
    }

    // ==================== 用户权限查询（核心功能） ====================

    @GetMapping("/user/{userCode}/menus")
    @Operation(summary = "获取用户的菜单列表", description = "获取用户所有有效角色对应的菜单")
    public Result<List<MenuManageVo.MenuVo>> getUserMenus(
            @Parameter(description = "用户编码") @PathVariable String userCode) {
        var menus = roleService.getUserMenusByCode(userCode);
        return Result.success(menus);
    }

    @GetMapping("/user/{userCode}/permissions")
    @Operation(summary = "获取用户的权限标识列表", description = "获取用户所有有效的权限标识")
    public Result<List<String>> getUserPermissions(
            @Parameter(description = "用户编码") @PathVariable String userCode) {
        var permissions = roleService.getUserPermissionsByCode(userCode);
        return Result.success(permissions);
    }

    @GetMapping("/user/{userCode}/check-permission")
    @Operation(summary = "检查用户是否有指定权限", description = "检查用户是否拥有指定权限标识")
    public Result<Boolean> hasPermission(
            @Parameter(description = "用户编码") @PathVariable String userCode,
            @Parameter(description = "权限标识") @RequestParam String permission) {
        var has = roleService.hasPermissionByCode(userCode, permission);
        return Result.success(has);
    }

    // ==================== 角色-主页菜单关联 ====================

    @PutMapping("/{code}/home-menu")
    @Operation(summary = "设置角色主页菜单", description = "为角色设置主页菜单，传入null清除主页菜单")
    public Result<String> setRoleHomeMenu(
            @Parameter(description = "角色编码") @PathVariable String code,
            @Parameter(description = "菜单编码") @RequestParam(required = false) String menuCode) {
        roleService.setRoleHomeMenu(code, menuCode);
        return Result.success("设置成功");
    }

    @GetMapping("/{code}/home-menu")
    @Operation(summary = "获取角色主页菜单编码", description = "获取角色的主页菜单编码")
    public Result<String> getRoleHomeMenuCode(
            @Parameter(description = "角色编码") @PathVariable String code) {
        var menuCode = roleService.getRoleHomeMenuCode(code);
        return Result.success(menuCode);
    }

    @GetMapping("/user/{userCode}/home-menu")
    @Operation(summary = "获取用户主页菜单", description = "获取用户的主页菜单（优先取第一个设置了主页菜单的角色）")
    public Result<MenuManageVo.MenuVo> getUserHomeMenu(
            @Parameter(description = "用户编码") @PathVariable String userCode) {
        var menu = roleService.getUserHomeMenuByCode(userCode);
        return Result.success(menu);
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 将 Role 实体转换为 RoleManageVo.DetailVo
     */
    private RoleManageVo.DetailVo convertToVO(Role role) {
        var vo = new RoleManageVo.DetailVo();
        vo.setId(role.getId());
        vo.setCode(role.getCode());
        vo.setName(role.getName());
        vo.setDescription(role.getDescription());
        vo.setStatus(role.getStatus());
        vo.setSort(role.getSort());
        vo.setCreateTime(role.getCreateTime());
        vo.setUpdateTime(role.getUpdateTime());

        if (role.getStatus() != null) {
            vo.setStatusName(Boolean.TRUE.equals(role.getStatus()) ? "启用" : "禁用");
        }

        return vo;
    }
}
