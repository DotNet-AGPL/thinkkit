package com.thinkkit.sysModule.sysPost.controller;

import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysPost.application.PostAppService;
import com.thinkkit.sysModule.sysDept.vo.DepartmentManageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 岗位管理控制器
 * 仅保留部门岗位查询接口，岗位CRUD由DepartmentService内部处理
 */
@Tag(name = "岗位管理", description = "岗位查询接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/post")
@RequiredArgsConstructor
public class PostController {

    private final PostAppService postAppService;

    /**
     * 根据部门编码查询岗位列表
     */
    @Operation(summary = "获取部门岗位", description = "根据部门编码获取该部门下的所有岗位")
    @GetMapping("/department/{deptCode}")
    public Result<List<DepartmentManageVo.PostVo>> getPostsByDepartmentCode(
            @Parameter(description = "部门编码") @PathVariable String deptCode) {
        var posts = postAppService.getPostsByDepartmentCode(deptCode);
        return Result.success(posts);
    }
}
