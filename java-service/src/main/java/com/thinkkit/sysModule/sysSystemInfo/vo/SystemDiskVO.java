package com.thinkkit.sysModule.sysSystemInfo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 磁盘信息
 */
@Data
@Accessors(chain = true)
@Schema(description = "磁盘信息")
public class SystemDiskVO {

    @Schema(description = "盘符")
    private String name;

    @Schema(description = "卷标")
    private String volumeLabel;

    @Schema(description = "文件系统")
    private String driveFormat;

    @Schema(description = "总容量（字节）")
    private Long totalBytes;

    @Schema(description = "可用空间（字节）")
    private Long freeBytes;

    @Schema(description = "已用空间（字节）")
    private Long usedBytes;

    @Schema(description = "使用率（%）")
    private Double usagePercent;
}
