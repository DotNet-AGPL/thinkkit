package com.thinkkit.sysModule.sysUser.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysUser.vo.OnlineUserManageVo;
import com.thinkkit.sysModule.sysUser.dto.OnlineUserManageDto;
import com.thinkkit.security.OnlineUserCacheService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 在线用户管理控制器
 *
 * <p>基于数据库的在线用户管理：</p>
 * <ul>
 *   <li>在线用户数据持久化在 sys_user_login_history 表</li>
 *   <li>在线条件：logout_time IS NULL AND token_expire_time > NOW()</li>
 *   <li>服务重启后数据不丢失</li>
 * </ul>
 **/
@Tag(name = "在线用户管理", description = "在线用户查询、强制下线等相关接口")
@RestController
@RequestMapping("/online-user")
@RequiredArgsConstructor
public class OnlineUserController {

    private final OnlineUserCacheService onlineUserCacheService;

    /**
     * 分页查询在线用户
     */
    @Operation(summary = "分页查询在线用户", description = "查询当前在线用户列表（基于数据库）")
    @PostMapping("/list")
    public Result<Page<OnlineUserManageVo.UserVo>> list(@RequestBody OnlineUserManageDto.QueryDto request) {
        var pageNum = request.getPageNum() != null ? request.getPageNum() : 1;
        var pageSize = request.getPageSize() != null ? request.getPageSize() : 10;

        var page = onlineUserCacheService.getOnlineUsers(
                pageNum,
                pageSize,
                request.getUsername(),
                request.getPhone(),
                request.getDeviceType()
        );

        return Result.success(page);
    }

    /**
     * 获取在线用户统计信息
     */
    @Operation(summary = "在线用户统计", description = "获取在线用户总数和按设备类型分组的统计")
    @GetMapping("/statistics")
    public Result<OnlineUserManageVo.StatisticsVo> getStatistics() {
        var statistics = onlineUserCacheService.getStatistics();
        return Result.success(statistics);
    }

    /**
     * 强制下线指定会话
     */
    @Operation(summary = "强制下线会话", description = "强制下线指定的登录会话")
    @PostMapping("/force-logout/{tokenId}")
    public Result<Void> forceLogout(
            @Parameter(description = "Token标识", required = true)
            @PathVariable String tokenId) {
        var success = onlineUserCacheService.forceLogout(tokenId);
        if (success) {
            return Result.success("强制下线成功", null);
        } else {
            return Result.error("会话不存在或已下线");
        }
    }

    @Operation(summary = "按用户编码强制下线", description = "管理员强制下线指定用户的所有在线会话")
    @PostMapping("/force-logout/user/{userCode}")
    public Result<Map<String, Object>> forceLogoutByUserId(
            @Parameter(description = "用户编码", required = true)
            @PathVariable String userCode) {
        var sessionCount = onlineUserCacheService.forceLogoutByUserCode(userCode);

        var result = new HashMap<String, Object>(2);
        result.put("userCode", userCode);
        result.put("killedSessions", sessionCount);

        return Result.success("强制下线成功，已下线 " + sessionCount + " 个会话", result);
    }

    @Operation(summary = "查询用户会话数", description = "按用户编码统计在线会话数量")
    @GetMapping("/user/{userCode}/session-count")
    public Result<Integer> getUserSessionCount(
            @Parameter(description = "用户编码", required = true)
            @PathVariable String userCode) {
        var count = onlineUserCacheService.getUserSessionCount(userCode);
        return Result.success(count);
    }
}
