package com.thinkkit.sysModule.sysFile.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysFile.application.SysFileAppService;
import com.thinkkit.sysModule.sysFile.vo.SysFileVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

/**
 * 文件管理控制器
 */
@Tag(name = "文件管理", description = "文件上传、下载、预览相关接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/sysFile")
@RequiredArgsConstructor
public class SysFileController {

    private final SysFileAppService sysFileAppService;

    @Operation(summary = "上传文件", description = "上传文件到本地存储，文件大小限制50MB")
    @PostMapping("/upload")
    public Result<SysFileVo> uploadFile(
            @Parameter(description = "文件", required = true)
            @RequestParam("file") MultipartFile file) {
        var fileVO = sysFileAppService.uploadFile(file);
        return Result.success(fileVO);
    }

    @Operation(summary = "分页查询文件", description = "分页查询文件列表，支持按文件名搜索")
    @GetMapping("/page")
    public Result<Page<SysFileVo>> getFilePage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String fileName,
            @RequestParam(required = false) String fileType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        var filePage = sysFileAppService.queryFileList(pageNum, pageSize, fileName, fileType, startDate, endDate);
        return Result.success(filePage);
    }

    @Operation(summary = "按编码获取文件详情")
    @GetMapping("/code/{code}")
    public Result<SysFileVo> getFileDetailByCode(
            @Parameter(description = "文件编码") @PathVariable String code) {
        return Result.success(sysFileAppService.getFileByCode(code));
    }

    @Operation(summary = "按编码预览文件", description = "获取文件预览/下载地址")
    @GetMapping("/code/{code}/preview")
    public Result<String> previewFileByCode(
            @Parameter(description = "文件编码") @PathVariable String code) {
        var fileVO = sysFileAppService.getFileByCode(code);
        return Result.success("/sysFile/download/" + fileVO.getCode());
    }

    public Result<SysFileVo> getFileDetail(
            @Parameter(description = "文件ID", example = "1")
            @PathVariable Long fileId) {
        var fileVO = sysFileAppService.getFileById(fileId);
        return Result.success(fileVO);
    }

    @Operation(summary = "预览文件", description = "根据文件ID返回预览下载地址")
    @GetMapping("/preview/{fileId}")
    public Result<String> previewFile(
            @Parameter(description = "文件ID", example = "1")
            @PathVariable Long fileId) {
        var fileVO = sysFileAppService.getFileById(fileId);
        if (fileVO == null) {
            return Result.error("文件不存在");
        }
        return Result.success("/sysFile/download/" + fileVO.getCode());
    }

    @Operation(summary = "下载文件（按编码）")
    @GetMapping("/download/{code}")
    public void downloadFileByCode(
            @Parameter(description = "文件编码")
            @PathVariable String code,
            HttpServletResponse response) {
        sysFileAppService.downloadFileByCode(code, response);
    }

    @Operation(summary = "删除文件", description = "按编码逻辑删除")
    @DeleteMapping("/delete/{code}")
    public Result<Void> deleteFile(
            @Parameter(description = "文件编码")
            @PathVariable String code) {
        sysFileAppService.deleteFile(code);
        return Result.success();
    }

    @Operation(summary = "批量删除文件")
    @DeleteMapping("/batch")
    public Result<Void> batchDeleteFiles(
            @Parameter(description = "文件编码列表")
            @RequestBody List<String> codes) {
        for (var code : codes) {
            sysFileAppService.deleteFile(code);
        }
        return Result.success();
    }
}
