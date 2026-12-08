package com.thinkkit.sysModule.sysDept.controller;

import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysDept.domain.Department.Status;
import com.thinkkit.sysModule.sysDept.dto.DepartmentManageDto;
import com.thinkkit.sysModule.sysDept.application.DepartmentAppService;
import com.thinkkit.sysModule.sysDept.vo.DepartmentManageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 部门管理控制器
 * 提供部门的CRUD及树形结构管理接口
 */
@Tag(name = "部门管理", description = "系统部门的增删改查及树形结构管理")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/department")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentAppService departmentAppService;

    /**
     * 创建部门
     */
    @Operation(summary = "创建部门", description = "创建新的部门")
    @PostMapping
    public Result<DepartmentManageVo.ListVo> createDepartment(@Valid @RequestBody DepartmentManageDto.SaveDto departmentDTO) {
        var departmentVO = departmentAppService.createDepartment(departmentDTO);
        return Result.success("部门创建成功", departmentVO);
    }

    /**
     * 更新部门（按 ID）
     */
    @Operation(summary = "更新部门（ID）", description = "根据部门ID更新部门信息")
    @PutMapping("/{departmentId}")
    public Result<DepartmentManageVo.ListVo> updateDepartment(
            @Parameter(description = "部门ID") @PathVariable Long departmentId,
            @Valid @RequestBody DepartmentManageDto.SaveDto departmentDTO) {
        departmentDTO.setId(departmentId);
        var departmentVO = departmentAppService.updateDepartment(departmentDTO);
        return Result.success("部门更新成功", departmentVO);
    }

    /**
     * 删除部门（按 ID）
     */
    @Operation(summary = "删除部门（ID）", description = "根据部门ID删除部门（需先删除子部门）")
    @DeleteMapping("/{departmentId}")
    public Result<String> deleteDepartment(
            @Parameter(description = "部门ID") @PathVariable Long departmentId) {
        departmentAppService.deleteDepartment(departmentId);
        return Result.success("部门删除成功");
    }

    /**
     * 根据部门 ID 查询部门
     */
    @Operation(summary = "根据ID获取部门", description = "根据部门ID获取部门信息")
    @GetMapping("/{departmentId}")
    public Result<DepartmentManageVo.ListVo> getDepartmentById(
            @Parameter(description = "部门ID") @PathVariable Long departmentId) {
        var departmentVO = departmentAppService.getDepartmentById(departmentId);
        return Result.success(departmentVO);
    }

    /**
     * 根据部门编码查询部门
     */
    @Operation(summary = "根据编码获取部门", description = "根据部门编码获取部门信息")
    @GetMapping("/code/{code}")
    public Result<DepartmentManageVo.ListVo> getDepartmentByCode(
            @Parameter(description = "部门编码")             @PathVariable String code) {
        var departmentVO = departmentAppService.getDepartmentByCode(code);
        return Result.success(departmentVO);
    }

    /**
     * 获取完整部门树
     */
    @Operation(summary = "获取部门树", description = "获取完整的部门树形结构（仅启用状态）")
    @GetMapping("/tree")
    public Result<List<DepartmentManageVo.DetailVo>> getDepartmentTree() {
        var departmentTree = departmentAppService.getDepartmentTree();
        return Result.success(departmentTree);
    }

    /**
     * 获取所有部门树（包含禁用，用于管理）
     */
    @Operation(summary = "获取所有部门树", description = "获取所有部门树形结构（包含禁用状态，用于管理后台）")
    @GetMapping("/tree/all")
    public Result<List<DepartmentManageVo.DetailVo>> getAllDepartmentTree() {
        var departmentTree = departmentAppService.getAllDepartmentTree();
        return Result.success(departmentTree);
    }

    /**
     * 获取简化版部门树（用于前端选择器）
     */
    @Operation(summary = "获取部门选择器", description = "获取简化版部门树用于前端选择器")
    @GetMapping("/selector")
    public Result<List<DepartmentManageVo.TreeVo>> getSimpleDepartmentTree() {
        var departmentTree = departmentAppService.getSimpleDepartmentTree();
        return Result.success(departmentTree);
    }

    @Operation(summary = "查询子部门", description = "根据父部门编码查询直接子部门（空字符串表示根部门）")
    @GetMapping("/children")
    public Result<List<DepartmentManageVo.ListVo>> getChildrenByParentCode(
            @Parameter(description = "父部门编码，空字符串表示根部门")
            @RequestParam(defaultValue = "") String parentCode) {
        var children = departmentAppService.getChildrenByParentCode(parentCode);
        return Result.success(children);
    }

    @Operation(summary = "按组织类型查询部门", description = "按组织类型查询部门列表")
    @GetMapping("/type/{orgType}")
    public Result<List<DepartmentManageVo.ListVo>> getDepartmentsByType(
            @Parameter(description = "组织类型：1-公司，2-部门，3-小组，4-其他") @PathVariable Integer orgType) {
        var departments = departmentAppService.getDepartmentsByType(orgType);
        return Result.success(departments);
    }

    @Operation(summary = "按组织编码获取部门树", description = "根据组织编码获取部门树形结构")
    @GetMapping("/tree/org/{orgCode}")
    public Result<List<DepartmentManageVo.DetailVo>> getDepartmentTreeByOrgCode(
            @Parameter(description = "组织编码") @PathVariable String orgCode) {
        var departmentTree = departmentAppService.getDepartmentTreeByOrgCode(orgCode);
        return Result.success(departmentTree);
    }

    @Operation(summary = "按负责人查询部门", description = "根据负责人编码查询所负责的部门")
    @GetMapping("/leader/{leaderCode}")
    public Result<List<DepartmentManageVo.ListVo>> getDepartmentsByLeaderCode(
            @Parameter(description = "负责人编码") @PathVariable String leaderCode) {
        var departments = departmentAppService.getDepartmentsByLeaderCode(leaderCode);
        return Result.success(departments);
    }

    @Operation(summary = "更新部门状态（ID）", description = "根据部门ID启用或禁用部门")
    @PutMapping("/{departmentId}/status/{status}")
    public Result<String> updateDepartmentStatus(
            @Parameter(description = "部门ID") @PathVariable Long departmentId,
            @Parameter(description = "状态：DISABLED-禁用，ENABLED-启用") @PathVariable Status status) {
        departmentAppService.updateDepartmentStatus(departmentId, status);
        return Result.success("状态更新成功");
    }

    @Operation(summary = "更新部门排序（ID）", description = "根据部门ID更新部门排序号")
    @PutMapping("/{departmentId}/sort/{sort}")
    public Result<String> updateDepartmentSort(
            @Parameter(description = "部门ID") @PathVariable Long departmentId,
            @Parameter(description = "排序号") @PathVariable Integer sort) {
        departmentAppService.updateDepartmentSort(departmentId, sort);
        return Result.success("排序更新成功");
    }

    @Operation(summary = "设置部门负责人（ID）", description = "根据部门ID设置负责人")
    @PutMapping("/{departmentId}/leader")
    public Result<String> setDepartmentLeader(
            @Parameter(description = "部门ID") @PathVariable Long departmentId,
            @Parameter(description = "负责人编码") @RequestParam String leaderCode,
            @Parameter(description = "负责人姓名") @RequestParam String leaderName) {
        departmentAppService.setDepartmentLeader(departmentId, leaderCode, leaderName);
        return Result.success("负责人设置成功");
    }

    @Operation(summary = "设置主组织（ID）", description = "将指定ID的部门设置为主组织")
    @PutMapping("/{departmentId}/master")
    public Result<String> setMasterOrg(
            @Parameter(description = "部门ID") @PathVariable Long departmentId) {
        departmentAppService.setMasterOrg(departmentId);
        return Result.success("主组织设置成功");
    }

    @Operation(summary = "取消主组织（ID）", description = "取消指定ID部门的主组织标识")
    @PutMapping("/{departmentId}/unmaster")
    public Result<String> unsetMasterOrg(
            @Parameter(description = "部门ID") @PathVariable Long departmentId) {
        departmentAppService.unsetMasterOrg(departmentId);
        return Result.success("主组织取消成功");
    }

    // ==================== 按编码操作（前端 code 化路由）====================

    /**
     * 按编码更新部门
     */
    @Operation(summary = "按编码更新部门", description = "根据部门编码更新部门信息")
    @PutMapping("/code/{code}")
    public Result<DepartmentManageVo.ListVo> updateDepartmentByCode(
            @Parameter(description = "部门编码") @PathVariable String code,
            @Valid @RequestBody DepartmentManageDto.SaveDto departmentDTO) {
        var existing = departmentAppService.getEntityByCode(code);
        departmentDTO.setId(existing.getId());
        var departmentVO = departmentAppService.updateDepartment(departmentDTO);
        return Result.success("部门更新成功", departmentVO);
    }

    /**
     * 按编码删除部门
     */
    @Operation(summary = "按编码删除部门", description = "根据部门编码删除部门（需先删除子部门）")
    @DeleteMapping("/code/{code}")
    public Result<String> deleteDepartmentByCode(
            @Parameter(description = "部门编码") @PathVariable String code) {
        var existing = departmentAppService.getEntityByCode(code);
        departmentAppService.deleteDepartment(existing.getId());
        return Result.success("部门删除成功");
    }

    /**
     * 按编码更新部门状态
     */
    @Operation(summary = "按编码更新部门状态", description = "根据部门编码启用或禁用部门")
    @PutMapping("/code/{code}/status/{status}")
    public Result<String> updateDepartmentStatusByCode(
            @Parameter(description = "部门编码") @PathVariable String code,
            @Parameter(description = "状态：DISABLED-禁用，ENABLED-启用") @PathVariable Status status) {
        var existing = departmentAppService.getEntityByCode(code);
        departmentAppService.updateDepartmentStatus(existing.getId(), status);
        return Result.success("状态更新成功");
    }

    /**
     * 按编码设置主组织
     */
    @Operation(summary = "按编码设置主组织", description = "将指定编码的部门设置为主组织")
    @PutMapping("/code/{code}/master")
    public Result<String> setMasterOrgByCode(
            @Parameter(description = "部门编码") @PathVariable String code) {
        var existing = departmentAppService.getEntityByCode(code);
        departmentAppService.setMasterOrg(existing.getId());
        return Result.success("主组织设置成功");
    }

    /**
     * 按编码取消主组织
     */
    @Operation(summary = "按编码取消主组织", description = "取消指定编码的部门主组织标识")
    @PutMapping("/code/{code}/unmaster")
    public Result<String> unsetMasterOrgByCode(
            @Parameter(description = "部门编码") @PathVariable String code) {
        var existing = departmentAppService.getEntityByCode(code);
        departmentAppService.unsetMasterOrg(existing.getId());
        return Result.success("主组织取消成功");
    }

    /**
     * 获取所有岗位分类（供部门管理页使用）
     */
    @Operation(summary = "获取岗位分类", description = "获取所有岗位分类列表（供部门管理页使用）")
    @GetMapping("/post-categories")
    public Result<List<String>> getPostCategories() {
        return Result.success(departmentAppService.getPostCategories());
    }

    /**
     * 获取所有岗位等级（供部门管理页使用）
     */
    @Operation(summary = "获取岗位等级", description = "获取所有岗位等级列表（供部门管理页使用）")
    @GetMapping("/post-levels")
    public Result<List<DepartmentManageVo.PostLevelVo>> getPostLevels() {
        return Result.success(departmentAppService.getPostLevels());
    }

    /**
     * 获取用户选项列表（供部门管理页选择负责人使用）
     */
    @Operation(summary = "获取用户选项", description = "获取所有启用用户的编码和姓名列表（供部门管理页选择负责人使用）")
    @GetMapping("/user-options")
    public Result<List<DepartmentManageVo.UserOptionVo>> getUserOptions() {
        return Result.success(departmentAppService.getUserOptions());
    }
}
