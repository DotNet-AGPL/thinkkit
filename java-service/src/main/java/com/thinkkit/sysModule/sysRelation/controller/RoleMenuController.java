package com.thinkkit.sysModule.sysRelation.controller;

import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysRelation.application.RoleMenuAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 角色-菜单关系管理控制器
 * 提供角色菜单权限的增删改查接口
 **/
@Slf4j
@RestController
@RequestMapping("/role-menu")
@RequiredArgsConstructor
@Tag(name = "角色-菜单关系管理", description = "角色菜单权限的增删改查")
public class RoleMenuController {

    private final RoleMenuAppService roleMenuAppService;

    @DeleteMapping("/{roleCode}/menu/{menuCode}")
    @Operation(summary = "移除角色的菜单权限", description = "删除菜单权限时一并移除所有子菜单权限")
    public Result<Integer> removeMenuFromRole(
            @Parameter(description = "角色编码") @PathVariable String roleCode,
            @Parameter(description = "菜单编码") @PathVariable String menuCode) {
        
        var deletedCount = roleMenuAppService.removeMenuFromRole(roleCode, menuCode);
        
        log.info("移除角色菜单权限: roleCode={}, menuCode={}, deletedCount={}", roleCode, menuCode, deletedCount);
        
        return Result.success("移除成功", deletedCount);
    }

    @Operation(summary = "批量移除角色的菜单权限", description = "批量删除多个菜单及其子菜单权限")
    @DeleteMapping("/{roleCode}/menus")
    public Result<Integer> removeMenusFromRole(
            @Parameter(description = "角色编码") @PathVariable String roleCode,
            @Parameter(description = "菜单编码列表") @RequestBody List<String> menuCodes) {
        
        var deletedCount = roleMenuAppService.removeMenusFromRole(roleCode, menuCodes);
        
        log.info("批量移除角色菜单权限: roleCode={}, menuCodes={}, deletedCount={}", roleCode, menuCodes, deletedCount);
        
        return Result.success("移除成功", deletedCount);
    }

    @Operation(summary = "获取菜单的所有子菜单编码", description = "查询菜单的所有后代菜单编码")
    @GetMapping("/menu/{menuCode}/children")
    public Result<List<String>> getMenuChildren(
            @Parameter(description = "菜单编码") @PathVariable String menuCode) {
        
        var childCodes = roleMenuAppService.getAllChildMenuCodes(menuCode);
        
        return Result.success(childCodes);
    }
}
