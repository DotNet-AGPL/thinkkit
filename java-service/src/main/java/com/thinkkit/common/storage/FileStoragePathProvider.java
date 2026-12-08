package com.thinkkit.common.storage;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * 文件存储路径解析（上传目录 / 静态映射共用）。
 * <p>配置项：{@code file.upload.path}，相对路径基于进程工作目录解析。</p>
 */
@Slf4j
@Component
public class FileStoragePathProvider {

    @Value("${file.upload.path:files}")
    private String uploadPath;

    /**
     * 解析后的绝对路径
     */
    @Getter
    private String absoluteUploadPath;

    @PostConstruct
    public void init() {
        var path = Path.of(uploadPath);
        if (!path.isAbsolute()) {
            path = Path.of(System.getProperty("user.dir"), uploadPath);
        }
        this.absoluteUploadPath = path.normalize().toString();
        log.info("文件上传路径解析完成: {} -> {}", uploadPath, absoluteUploadPath);
    }
}
