package com.thinkkit.sysModule.sysOperation.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysOperation.vo.LoginHistoryManageVo;
import com.thinkkit.sysModule.sysOperation.dto.LoginHistoryManageDto;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysOperation.application.UserLoginHistoryAppService;
import com.thinkkit.sysModule.sysUser.application.UserAppService;
import com.thinkkit.security.JwtTokenProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户登录历史控制器
 **/
@Tag(name = "登录历史管理", description = "用户登录历史记录查询、统计等相关接口")
@RestController
@RequestMapping("/login-history")
@RequiredArgsConstructor
public class UserLoginHistoryController {

    private final UserLoginHistoryAppService userLoginHistoryAppService;
    private final UserAppService userAppService;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * 分页查询登录历史（管理员权限）
     */
    @Operation(summary = "分页查询登录历史", description = "管理员查询所有用户的登录历史记录")
    @PostMapping("/list")
    public Result<IPage<LoginHistoryManageVo.LogVo>> list(@RequestBody LoginHistoryManageDto.QueryDto request) {
        var page = userLoginHistoryAppService.queryLoginHistoryPage(request);
        return Result.success(page);
    }

    /**
     * 获取当前会话（通过 tokenId）
     */
    @Operation(summary = "获取当前会话", description = "通过 tokenId 获取当前用户的活跃会话（用于登录时长）")
    @GetMapping("/my/active-sessions")
    public Result<LoginHistoryManageVo.LogVo> getMyActiveSessions(HttpServletRequest request) {
        var token = getTokenFromRequest(request);
        if (token == null) {
            return Result.success(null);
        }
        var tokenId = jwtTokenProvider.getTokenIdFromToken(token);
        if (tokenId == null || tokenId.isEmpty()) {
            return Result.success(null);
        }
        var dto = userLoginHistoryAppService.getActiveSessionByTokenId(tokenId);
        return Result.success(dto);
    }

    @Operation(summary = "查询用户登录历史", description = "按用户编码分页查询登录历史")
    @GetMapping("/user/{userCode}")
    public Result<IPage<LoginHistoryManageVo.LogVo>> getUserLoginHistory(
            @Parameter(description = "用户编码", required = true)
            @PathVariable String userCode,
            @Parameter(description = "页码", example = "1")
            @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数", example = "10")
            @RequestParam(defaultValue = "10") Integer pageSize) {
        var page = userLoginHistoryAppService.getMyLoginHistory(userCode, pageNum, pageSize);
        return Result.success(page);
    }

    /**
     * 强制下线用户会话（管理员权限）
     */
    @Operation(summary = "强制下线", description = "管理员强制下线指定会话")
    @PostMapping("/force-logout/{historyId}")
    public Result<Void> forceLogout(
            @Parameter(description = "登录历史记录ID", required = true)
            @PathVariable Long historyId) {
        var operatorCode = getCurrentUserCode();
        userLoginHistoryAppService.forceLogout(historyId, operatorCode);
        return Result.success("强制下线成功", null);
    }

    /**
     * 获取今日登录统计（管理员权限）
     */
    @Operation(summary = "今日登录统计", description = "获取今日登录统计信息")
    @GetMapping("/statistics/today")
    public Result<LoginHistoryManageVo.StatisticsVo> getTodayStatistics() {
        var todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        var todayEnd = LocalDateTime.now();
        var statistics = userLoginHistoryAppService.getLoginStatistics(todayStart, todayEnd);
        return Result.success(statistics);
    }

    /**
     * 清理历史登录记录（管理员权限）
     */
    @Operation(summary = "清理历史记录", description = "清理指定日期之前的登录历史记录")
    @PostMapping("/cleanup")
    public Result<Integer> cleanupOldRecords(
            @Parameter(description = "清理此日期之前的记录", example = "2024-01-01 00:00:00")
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime beforeDate) {
        var count = userLoginHistoryAppService.cleanupOldRecords(beforeDate);
        return Result.success("清理成功，共清理 " + count + " 条记录", count);
    }

    /**
     * 获取用户名搜索建议（管理员权限）
     */
    @Operation(summary = "用户名搜索建议", description = "根据关键词获取用户名搜索建议")
    @GetMapping("/suggestions/username")
    public Result<List<String>> getUsernameSuggestions(
            @Parameter(description = "搜索关键词", example = "赵")
            @RequestParam String keyword,
            @Parameter Long limit) {
        var suggestions = userLoginHistoryAppService.getUsernameSuggestions(keyword, limit);
        return Result.success(suggestions);
    }

    /**
     * 获取当前用户ID
     */
    private String getCurrentUserCode() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof User user) {
            return user.getCode();
        }
        return authentication != null ? authentication.getName() : null;
    }

    /**
     * 从请求中获取 JWT Token
     */
    private String getTokenFromRequest(HttpServletRequest request) {
        var bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
