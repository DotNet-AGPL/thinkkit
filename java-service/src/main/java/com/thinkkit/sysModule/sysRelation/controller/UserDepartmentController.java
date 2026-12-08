package com.thinkkit.sysModule.sysRelation.controller;

import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysUser.dto.UserManageDto;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import com.thinkkit.sysModule.sysRelation.application.UserDepartmentAppService;
import com.thinkkit.sysModule.sysUser.vo.UserManageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户部门关系管理控制器
 * 提供用户与部门关联关系的CRUD操作
 **/
@Tag(name = "用户部门关系管理", description = "用户与部门的关联关系管理接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/user-department")
@RequiredArgsConstructor
public class UserDepartmentController {

    private final UserDepartmentAppService userDepartmentService;

    @Operation(summary = "删除用户部门关系", description = "根据关系ID删除用户与部门的关联关系")
    @DeleteMapping("/{id}")
    public Result<Boolean> deleteUserDepartment(
            @Parameter(description = "关系ID", example = "1001")
            @PathVariable Long id) {
        var result = userDepartmentService.deleteUserDepartment(id);
        return Result.success(result);
    }

    /**
     * 设置用户主部门
     */
    @Operation(summary = "设置用户主部门", description = "将指定部门设为该用户的主部门（会先清除其他主部门标记）")
    @PutMapping("/user/{userId}/main/{departmentId}")
    public Result<Boolean> setMainDepartment(
            @Parameter(description = "用户ID", example = "10001")
            @PathVariable Long userId,
            @Parameter(description = "部门ID", example = "3")
            @PathVariable Long departmentId) {
        var result = userDepartmentService.setMainDepartment(userId, departmentId);
        return Result.success(result);
    }

    @Operation(summary = "查询用户的部门列表", description = "根据用户ID查询其所有部门关系")
    @GetMapping("/user/{userId}")
    public Result<List<UserManageVo.DepartmentVo>> getUserDepartments(
            @Parameter(description = "用户ID", example = "10001")
            @PathVariable Long userId) {
        var departments = userDepartmentService.getUserDepartments(userId);
        return Result.success(departments);
    }

    @Operation(summary = "查询用户主部门", description = "根据用户ID查询其主部门")
    @GetMapping("/user/{userId}/main")
    public Result<UserManageVo.DepartmentVo> getUserMainDepartment(
            @Parameter(description = "用户ID", example = "10001")
            @PathVariable Long userId) {
        var department = userDepartmentService.getUserMainDepartment(userId);
        return Result.success(department);
    }

    @Operation(summary = "查询用户及部门详情", description = "根据用户ID查询用户详情（含部门列表）")
    @GetMapping("/user/{userId}/detail")
    public Result<UserManageVo.DetailVo> getUserWithDepartments(
            @Parameter(description = "用户ID", example = "10001")
            @PathVariable Long userId) {
        var userDetail = userDepartmentService.getUserWithDepartments(userId);
        return Result.success(userDetail);
    }

    @Operation(summary = "查询部门的用户列表", description = "根据部门ID查询该部门下的用户关系")
    @GetMapping("/department/{departmentId}")
    public Result<List<UserManageVo.DepartmentVo>> getDepartmentUsers(
            @Parameter(description = "部门ID", example = "3")
            @PathVariable Long departmentId) {
        var users = userDepartmentService.getDepartmentUsers(departmentId);
        return Result.success(users);
    }

    @Operation(summary = "统计用户的部门数", description = "根据用户ID统计其关联部门数量")
    @GetMapping("/user/{userId}/count")
    public Result<Integer> getUserDepartmentCount(
            @Parameter(description = "用户ID", example = "10001")
            @PathVariable Long userId) {
        var count = userDepartmentService.getUserDepartmentCount(userId);
        return Result.success(count);
    }

    @Operation(summary = "统计部门的用户数", description = "根据部门ID统计其关联用户数量")
    @GetMapping("/department/{departmentId}/count")
    public Result<Integer> getDepartmentUserCount(
            @Parameter(description = "部门ID", example = "3")
            @PathVariable Long departmentId) {
        var count = userDepartmentService.getDepartmentUserCount(departmentId);
        return Result.success(count);
    }

    @Operation(summary = "移除用户的全部部门关系", description = "删除指定用户的所有部门关联关系")
    @DeleteMapping("/user/{userId}")
    public Result<Integer> removeAllUserDepartments(
            @Parameter(description = "用户ID", example = "10001")
            @PathVariable Long userId) {
        var count = userDepartmentService.removeAllUserDepartments(userId);
        return Result.success(count);
    }
}
