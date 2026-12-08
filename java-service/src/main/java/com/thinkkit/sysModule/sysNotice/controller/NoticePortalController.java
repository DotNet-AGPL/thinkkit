package com.thinkkit.sysModule.sysNotice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysNotice.application.NoticeAppService;
import com.thinkkit.sysModule.sysNotice.vo.NoticePortalVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 门户公告控制器（登录即可访问）
 */
@Tag(name = "门户公告", description = "首页门户公告接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/notice")
@RequiredArgsConstructor
public class NoticePortalController {

    private final NoticeAppService noticeAppService;

    /**
     * 获取最新 N 条已发布公告
     */
    @Operation(summary = "获取最新公告")
    @GetMapping("/published")
    public Result<List<NoticePortalVo>> getPublished(
            @Parameter(description = "最大返回条数") @RequestParam(defaultValue = "8") Integer limit) {
        return Result.success(noticeAppService.getPublished(limit));
    }

    /**
     * 分页获取已发布公告
     */
    @Operation(summary = "分页获取已发布公告")
    @GetMapping("/published/page")
    public Result<Page<NoticePortalVo>> getPublishedPage(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "公告类型") @RequestParam(required = false) String noticeType,
            @Parameter(description = "开始日期") @RequestParam(required = false) String startDate,
            @Parameter(description = "结束日期") @RequestParam(required = false) String endDate) {
        return Result.success(noticeAppService.getPublishedPage(page, size, keyword, noticeType, startDate, endDate));
    }
}
