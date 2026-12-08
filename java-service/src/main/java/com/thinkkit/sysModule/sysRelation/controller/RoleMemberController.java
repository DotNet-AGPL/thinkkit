package com.thinkkit.sysModule.sysRelation.controller;

import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysRole.dto.RoleManageDto;
import com.thinkkit.sysModule.sysRelation.application.RoleMemberAppService;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/role-member")
@RequiredArgsConstructor
@Tag(name = "角色成员管理", description = "角色成员/菜单分配与移除")
public class RoleMemberController {

    private final RoleMemberAppService roleMemberService;

    // ==================== 角色-用户关联 ====================

    @DeleteMapping("/{roleCode}/user/{userCode}")
    @Operation(summary = "移除角色的用户", description = "从角色中移除指定用户")
    public Result<String> removeUserFromRole(
            @Parameter(description = "角色编码") @PathVariable String roleCode,
            @Parameter(description = "用户编码") @PathVariable String userCode) {
        roleMemberService.removeUserFromRole(roleCode, userCode);
        return Result.success("移除成功");
    }

    @GetMapping("/{roleCode}/users")
    @Operation(summary = "获取角色关联的用户列表", description = "查询已分配该角色的所有用户")
    public Result<List<RoleManageVo.UserVo>> getRoleUsers(
            @Parameter(description = "角色编码") @PathVariable String roleCode) {
        var users = roleMemberService.getRoleUsers(roleCode);
        return Result.success(users);
    }

    // ==================== 角色-部门关联 ====================

    @DeleteMapping("/{roleCode}/department/{deptCode}")
    @Operation(summary = "移除角色的部门", description = "从角色中移除指定部门")
    public Result<String> removeDepartmentFromRole(
            @Parameter(description = "角色编码") @PathVariable String roleCode,
            @Parameter(description = "部门编码") @PathVariable String deptCode) {
        roleMemberService.removeDepartmentFromRole(roleCode, deptCode);
        return Result.success("移除成功");
    }

    @GetMapping("/{roleCode}/departments")
    @Operation(summary = "获取角色关联的部门列表", description = "查询已分配该角色的所有部门")
    public Result<List<RoleManageVo.DepartmentVo>> getRoleDepartments(
            @Parameter(description = "角色编码") @PathVariable String roleCode) {
        var departments = roleMemberService.getRoleDepartments(roleCode);
        return Result.success(departments);
    }

    // ==================== 角色-岗位关联 ====================

    @DeleteMapping("/{roleCode}/post/{postCode}")
    @Operation(summary = "移除角色的岗位", description = "从角色中移除指定岗位")
    public Result<String> removePostFromRole(
            @Parameter(description = "角色编码") @PathVariable String roleCode,
            @Parameter(description = "岗位编码") @PathVariable String postCode) {
        roleMemberService.removePostFromRole(roleCode, postCode);
        return Result.success("移除成功");
    }

    @GetMapping("/{roleCode}/posts")
    @Operation(summary = "获取角色关联的岗位列表", description = "查询已分配该角色的所有岗位")
    public Result<List<RoleManageVo.PostVo>> getRolePosts(
            @Parameter(description = "角色编码") @PathVariable String roleCode) {
        var posts = roleMemberService.getRolePosts(roleCode);
        return Result.success(posts);
    }

    // ==================== 成员同步 ====================

    @PostMapping("/assign-members")
    @Operation(summary = "同步角色成员", description = "一次性提交用户/部门/岗位的增量和减量")
    public Result<String> syncRoleMembers(@Valid @RequestBody RoleManageDto.SyncMembersDto dto) {
        roleMemberService.syncRoleMembers(dto);
        return Result.success("同步成功");
    }

    // ==================== 角色-菜单关联 ====================

    @PostMapping("/assign-menus")
    @Operation(summary = "为角色分配菜单", description = "设置角色的菜单权限")
    public Result<String> assignMenusToRole(@Valid @RequestBody RoleManageDto.AssignMenusDto dto) {
        roleMemberService.assignMenusToRole(dto);
        return Result.success("分配成功");
    }

    @GetMapping("/{roleCode}/menus")
    @Operation(summary = "获取角色关联的菜单列表", description = "查询角色的所有菜单权限")
    public Result<List<RoleManageVo.MenuVo>> getRoleMenus(
            @Parameter(description = "角色编码") @PathVariable String roleCode) {
        var menus = roleMemberService.getRoleMenus(roleCode);
        return Result.success(menus);
    }

    @Operation(summary = "获取角色关联的菜单编码列表", description = "查询角色的所有菜单编码")
    public Result<List<String>> getRoleMenuCodes(
            @Parameter(description = "角色编码") @PathVariable String roleCode) {
        var menuCodes = roleMemberService.getRoleMenuCodes(roleCode);
        return Result.success(menuCodes);
    }
}
