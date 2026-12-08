package com.thinkkit.sysModule.sysFile.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.storage.FileStoragePathProvider;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysFile.domain.SysFile;
import com.thinkkit.sysModule.sysFile.domain.SysFileQuery;
import com.thinkkit.sysModule.sysFile.domain.SysFileRepository;
import com.thinkkit.sysModule.sysFile.vo.SysFileVo;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 系统文件应用服务：文件落盘 + 元数据编排
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysFileAppService {

    private final SysFileRepository sysFileRepository;

    private final FileStoragePathProvider storagePathProvider;

    private String getAbsoluteUploadPath() {
        return storagePathProvider.getAbsoluteUploadPath();
    }

    /**
     * 上传文件
     */
    @Transactional(rollbackFor = Exception.class)
    public SysFileVo uploadFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }

        try {
            var relativePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            var fullPath = getAbsoluteUploadPath() + "/" + relativePath;

            var path = Path.of(fullPath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }

            var originalName = file.getOriginalFilename();
            var extension = "";
            if (StringUtils.isNotBlank(originalName) && originalName.contains(".")) {
                extension = originalName.substring(originalName.lastIndexOf("."));
            }
            var storageName = UUID.randomUUID().toString().replace("-", "") + extension;

            var sysFile = new SysFile();
            var fileCode = sysFile.generateCode();

            var destFile = new File(path.toAbsolutePath().toString(), storageName);
            file.transferTo(destFile);

            sysFile.setCode(fileCode);
            sysFile.setFileName(storageName);
            sysFile.setOriginalFileName(originalName);
            sysFile.setFilePath(relativePath + "/" + storageName);
            sysFile.setFileSize(file.getSize());
            sysFile.setFileType(file.getContentType());
            sysFile.setFileExtension(extension.toLowerCase());
            sysFile.setStorageType("LOCAL");
            sysFile.setDownloadCount(0);
            sysFile.setCreateTime(LocalDateTime.now());
            sysFile.setUpdateTime(LocalDateTime.now());
            sysFile.setDeleted(Boolean.FALSE);

            sysFileRepository.insert(sysFile);

            return convertToVO(sysFile);
        } catch (Exception e) {
            log.error("文件上传失败", e);
            throw new BusinessException("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 分页查询文件列表
     */
    public Page<SysFileVo> queryFileList(Integer pageNum, Integer pageSize, String fileName, String fileType,
                                          java.time.LocalDate startDate, java.time.LocalDate endDate) {
        var pageNo = Math.max(pageNum != null ? pageNum : 1, 1);
        var size = Math.max(pageSize != null ? pageSize : 20, 1);

        var query = new SysFileQuery(fileName, fileType, startDate, endDate);
        var paged = sysFileRepository.page(query, pageNo, size);

        var voPage = new Page<SysFileVo>(pageNo, size, paged.total());
        voPage.setRecords(paged.records().stream().map(this::convertToVO).collect(Collectors.toList()));
        return voPage;
    }

    /**
     * 根据ID查询文件
     */
    public SysFileVo getFileById(Long id) {
        var sysFile = sysFileRepository.findById(id);
        if (sysFile == null) {
            throw new BusinessException("文件不存在");
        }
        return convertToVO(sysFile);
    }

    /**
     * 根据编码查询文件
     */
    public SysFileVo getFileByCode(String code) {
        var sysFile = sysFileRepository.findByCode(code);
        if (sysFile == null) {
            throw new BusinessException("文件不存在");
        }
        return convertToVO(sysFile);
    }

    /**
     * 按文件编码下载文件
     */
    public void downloadFileByCode(String code, HttpServletResponse response) {
        var sysFile = sysFileRepository.findByCode(code);
        if (sysFile == null) {
            throw new BusinessException("文件不存在");
        }
        doDownload(sysFile, response);
    }

    private void doDownload(SysFile sysFile, HttpServletResponse response) {
        var file = new File(getAbsoluteUploadPath() + "/" + sysFile.getFilePath());
        if (!file.exists()) {
            throw new BusinessException("文件已丢失");
        }

        try (var inputStream = new FileInputStream(file);
             var outputStream = response.getOutputStream()) {

            response.setContentType(sysFile.getFileType() != null ? sysFile.getFileType() : "application/octet-stream");
            response.setContentLengthLong(sysFile.getFileSize());

            var displayName = sysFile.getOriginalFileName() != null ? sysFile.getOriginalFileName() : sysFile.getFileName();
            var encodedFileName = URLEncoder.encode(displayName, StandardCharsets.UTF_8)
                    .replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment; filename=\"" + encodedFileName + "\"");

            var buffer = new byte[4096];
            var len = 0;
            while ((len = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, len);
            }
            outputStream.flush();
        } catch (IOException e) {
            log.error("文件下载失败", e);
            throw new BusinessException("文件下载失败: " + e.getMessage());
        }
    }

    /**
     * 按编码删除文件
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteFile(String code) {
        var sysFile = sysFileRepository.findByCode(code);
        if (sysFile == null) {
            throw new BusinessException("文件不存在");
        }
        // 对齐 .NET：仅逻辑删除当前行（SoftDelete 语义，不关旧、不产生新版本）
        sysFileRepository.delete(sysFile);
    }

    /**
     * 转换为VO
     */
    private SysFileVo convertToVO(SysFile sysFile) {
        var vo = SysFileVo.from(sysFile);
        vo.setName(sysFile.getOriginalFileName() != null ? sysFile.getOriginalFileName() : sysFile.getFileName());
        vo.setFileType(sysFile.getFileExtension());
        vo.setMimeType(sysFile.getFileType());
        vo.setUrl("/files/" + sysFile.getFilePath());
        vo.setSize(sysFile.getFileSize());
        vo.setFileSizeDisplay(formatFileSize(sysFile.getFileSize()));
        return vo;
    }

    private String formatFileSize(Long size) {
        if (size == null || size <= 0) {
            return "0 B";
        }
        var units = new String[]{"B", "KB", "MB", "GB", "TB"};
        var unitIndex = 0;
        var fileSize = size.doubleValue();
        while (fileSize >= 1024 && unitIndex < units.length - 1) {
            fileSize /= 1024;
            unitIndex++;
        }
        return String.format("%.2f %s", fileSize, units[unitIndex]);
    }
}
