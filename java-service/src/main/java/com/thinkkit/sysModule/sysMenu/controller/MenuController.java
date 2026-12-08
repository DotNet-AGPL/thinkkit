package com.thinkkit.sysModule.sysMenu.controller;

import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysMenu.dto.MenuManageDto;
import com.thinkkit.sysModule.sysMenu.domain.Menu.MenuTypeEnum;
import com.thinkkit.sysModule.sysMenu.application.MenuAppService;
import com.thinkkit.sysModule.sysMenu.vo.MenuManageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 菜单管理控制器
 * 提供菜单的CRUD及树形结构管理接口
 */
@Tag(name = "菜单管理", description = "系统菜单的增删改查及树形结构管理")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/menu")
@RequiredArgsConstructor
public class MenuController {

    private final MenuAppService menuService;

    /**
     * 创建菜单
     */
    @Operation(summary = "创建菜单", description = "创建新的菜单项")
    @PostMapping
    public Result<MenuManageVo.ListVo> createMenu(@Valid @RequestBody MenuManageDto.SaveDto menuDTO) {
        var menuVO = menuService.createMenu(menuDTO);
        return Result.success("菜单创建成功", menuVO);
    }

    /**
     * 更新菜单
     */
    @Operation(summary = "更新菜单", description = "更新指定菜单信息")
    @PutMapping("/code/{code}")
    public Result<MenuManageVo.ListVo> updateMenu(
            @Parameter(description = "菜单编码") @PathVariable String code,
            @Valid @RequestBody MenuManageDto.SaveDto menuDTO) {
        menuDTO.setCode(code);
        var menuVO = menuService.updateMenu(menuDTO);
        return Result.success("菜单更新成功", menuVO);
    }

    /**
     * 删除菜单
     */
    @Operation(summary = "删除菜单", description = "删除指定菜单（需先删除子菜单）")
    @DeleteMapping("/code/{code}")
    public Result<String> deleteMenu(
            @Parameter(description = "菜单编码") @PathVariable String code) {
        menuService.deleteMenu(code);
        return Result.success("菜单删除成功");
    }

    public Result<MenuManageVo.ListVo> getMenuByCode(
            @Parameter(description = "菜单编码") @PathVariable String code) {
        var menuVO = menuService.getMenuByCode(code);
        return Result.success(menuVO);
    }

    /**
     * 获取完整菜单树
     */
    @Operation(summary = "获取菜单树", description = "获取完整的菜单树形结构（仅启用状态）")
    @GetMapping("/tree")
    public Result<List<MenuManageVo.MenuVo>> getMenuTree() {
        var menuTree = menuService.getMenuTree();
        return Result.success(menuTree);
    }

    /**
     * 获取所有菜单树（包含禁用，用于管理）
     */
    @Operation(summary = "获取所有菜单树", description = "获取所有菜单树形结构（包含禁用状态，用于管理后台）")
    @GetMapping("/tree/all")
    public Result<List<MenuManageVo.MenuVo>> getAllMenuTree() {
        var menuTree = menuService.getAllMenuTree();
        return Result.success(menuTree);
    }

    /**
     * 获取当前用户的导航菜单树（用于前端导航，基于权限）
     */
    @Operation(summary = "获取导航菜单", description = "获取当前登录用户的简化版菜单树用于前端导航展示（基于权限）")
    @GetMapping("/nav")
    public Result<List<MenuManageVo.NavVo>> getCurrentUserNavMenuTree() {
        var menuTree = menuService.getCurrentUserSimpleMenuTree();
        return Result.success(menuTree);
    }

    public Result<List<MenuManageVo.ListVo>> getMenusByType(
            @Parameter(description = "菜单类型：DIRECTORY/MENU/BUTTON") @PathVariable MenuTypeEnum menuType) {
        var menus = menuService.getMenusByType(menuType);
        return Result.success(menus);
    }

    /**
     * 更新菜单状态
     */
    @Operation(summary = "更新菜单状态", description = "启用或禁用菜单")
    @PutMapping("/code/{code}/status/{status}")
    public Result<String> updateMenuStatus(
            @Parameter(description = "菜单编码") @PathVariable String code,
            @Parameter(description = "状态：false-禁用，true-启用") @PathVariable Boolean status) {
        menuService.updateMenuStatus(code, status);
        return Result.success("状态更新成功");
    }

    public Result<String> updateMenuSort(
            @Parameter(description = "菜单编码") @PathVariable String code,
            @Parameter(description = "排序号") @PathVariable Integer sort) {
        menuService.updateMenuSort(code, sort);
        return Result.success("排序更新成功");
    }
}
