package com.thinkkit.sysModule.sysSystemInfo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;
import java.util.Map;

/**
 * 系统信息
 */
@Data
@Accessors(chain = true)
@Schema(description = "系统信息")
public class SystemInfoVo {

    // ===== 主机信息 =====

    @Schema(description = "机器名称")
    private String machineName;

    @Schema(description = "操作系统版本")
    private String osVersion;

    @Schema(description = "系统架构")
    private String osArchitecture;

    @Schema(description = "处理器标识")
    private String processorIdentifier;

    @Schema(description = "处理器核心数")
    private Integer processorCount;

    @Schema(description = "本地时区")
    private String timeZone;

    @Schema(description = "主机启动时间")
    private String hostBootTime;

    @Schema(description = "主机运行时长（秒）")
    private Long hostUptimeSeconds;

    @Schema(description = "磁盘列表")
    private List<SystemDiskVO> disks;

    // ===== 应用信息 =====

    @Schema(description = "应用版本")
    private String appVersion;

    @Schema(description = "运行环境")
    private String environmentName;

    @Schema(description = "运行时版本")
    private String runtimeVersion;

    @Schema(description = "运行时描述")
    private String frameworkDescription;

    @Schema(description = "进程架构")
    private String processArchitecture;

    @Schema(description = "进程启动时间")
    private String processStartTime;

    @Schema(description = "进程运行时长（秒）")
    private Long processUptimeSeconds;

    @Schema(description = "线程数")
    private Integer threadCount;

    @Schema(description = "工作集内存（字节）")
    private Long workingSet;

    @Schema(description = "私有内存（字节）")
    private Long privateMemory;

    @Schema(description = "托管内存（字节）")
    private Long managedMemory;

    @Schema(description = "GC 可用内存上限（字节）")
    private Long gcAvailableMemory;

    @Schema(description = "数据库 Provider")
    private String dbProvider;

    @Schema(description = "应用根目录")
    private String baseDirectory;

    @Schema(description = "文件存储目录")
    private String storagePath;

    // ===== 运行参数 =====

    @Schema(description = "运行参数（白名单环境变量；key 为原始变量名，value 可为 null）")
    private Map<String, String> containerEnv;
}
