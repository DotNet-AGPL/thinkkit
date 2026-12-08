package com.thinkkit.sysModule.sysSystemInfo.application;

import com.thinkkit.common.storage.FileStoragePathProvider;
import com.thinkkit.config.DatabaseProperties;
import com.thinkkit.sysModule.sysSystemInfo.vo.SystemDiskVO;
import com.thinkkit.sysModule.sysSystemInfo.vo.SystemInfoVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.stream.Collectors;

/**
 * 系统信息服务类（返回 JVM 语义的系统信息）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemInfoAppService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Environment environment;
    private final FileStoragePathProvider storagePathProvider;
    private final DatabaseProperties databaseProperties;

    /** OSHI 实例（懒加载：首次取 RSS 时才初始化，避免拖慢启动） */
    private volatile oshi.SystemInfo oshiSystemInfo;

    /**
     * 获取系统信息
     */
    public SystemInfoVo getSystemInfo() {
        var runtimeBean = ManagementFactory.getRuntimeMXBean();
        var threadBean = ManagementFactory.getThreadMXBean();
        var memoryBean = ManagementFactory.getMemoryMXBean();

        long processUptimeSeconds = runtimeBean.getUptime() / 1000;
        long hostUptimeSeconds = processUptimeSeconds;
        var now = LocalDateTime.now();
        var processStartTime = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(runtimeBean.getStartTime()), ZoneId.systemDefault());
        var hostBootTime = now.minusSeconds(hostUptimeSeconds);

        var osBean = ManagementFactory.getOperatingSystemMXBean();

        return new SystemInfoVo()
                // 主机信息
                .setMachineName(safeHostName())
                .setOsVersion(systemProperty("os.name") + " " + systemProperty("os.version"))
                .setOsArchitecture(systemProperty("os.arch"))
                .setProcessorIdentifier(env("PROCESSOR_IDENTIFIER"))
                .setProcessorCount(Runtime.getRuntime().availableProcessors())
                .setTimeZone(safeTimeZone())
                .setHostBootTime(hostBootTime.format(DATE_TIME_FORMATTER))
                .setHostUptimeSeconds(hostUptimeSeconds)
                .setDisks(getDisks())
                // 应用信息
                .setAppVersion(appVersion())
                .setEnvironmentName(activeProfiles())
                .setRuntimeVersion(Runtime.version().toString())
                .setFrameworkDescription(systemProperty("java.vm.name") + " " + systemProperty("java.version"))
                .setProcessArchitecture(systemProperty("os.arch"))
                .setProcessStartTime(processStartTime.format(DATE_TIME_FORMATTER))
                .setProcessUptimeSeconds(processUptimeSeconds)
                .setThreadCount(threadBean.getThreadCount())
                .setWorkingSet(workingSet(osBean))
                .setPrivateMemory(getCommittedVirtualMemory(osBean))
                .setManagedMemory(memoryBean.getHeapMemoryUsage().getUsed())
                .setGcAvailableMemory(Runtime.getRuntime().maxMemory())
                .setDbProvider(databaseProperties.getProvider())
                .setBaseDirectory(System.getProperty("user.dir"))
                .setStoragePath(storagePathProvider.getAbsoluteUploadPath())
                // 运行参数（白名单环境变量；key 为原始变量名，value 可为 null）
                .setContainerEnv(buildContainerEnv());
    }

    /** 运行参数白名单环境变量（增删只需改此处；键为原始变量名） */
    private static final List<String> CONTAINER_ENV_WHITELIST = List.of(
            "JAVA_RUNNING_IN_CONTAINER",
            "KUBERNETES_SERVICE_HOST",
            "KUBERNETES_SERVICE_PORT",
            "POD_NAME",
            "POD_NAMESPACE",
            "NODE_NAME",
            "HOSTNAME",
            "TZ",
            "SPRING_PROFILES_ACTIVE");

    /** 构造运行参数（白名单环境变量；SPRING_PROFILES_ACTIVE 取激活的 profile） */
    private Map<String, String> buildContainerEnv() {
        var map = new LinkedHashMap<String, String>();
        for (var name : CONTAINER_ENV_WHITELIST) {
            map.put(name, "SPRING_PROFILES_ACTIVE".equals(name) ? activeProfiles() : env(name));
        }
        return map;
    }

    private String activeProfiles() {
        var profiles = environment.getActiveProfiles();
        if (profiles.length == 0) {
            profiles = environment.getDefaultProfiles();
        }
        return profiles.length == 0 ? "default" : Arrays.stream(profiles).collect(Collectors.joining(","));
    }

    private String appVersion() {
        var version = SystemInfoAppService.class.getPackage().getImplementationVersion();
        return version != null ? version : "1.0.0.0";
    }

    private String safeHostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return env("HOSTNAME");
        }
    }

    private String safeTimeZone() {
        try {
            return TimeZone.getDefault().getDisplayName();
        } catch (Exception e) {
            return "";
        }
    }

    private String systemProperty(String key) {
        var value = System.getProperty(key);
        return value != null ? value : "";
    }

    private String env(String name) {
        try {
            return System.getenv(name);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("restriction")
    /**
     * 工作集（RSS）：优先用 OSHI 取真实常驻内存，取不到时回退到"已提交虚拟内存"
     *
     * <p>对齐 .NET 端 {@code Environment.WorkingSet}（工作集）与
     * {@code Process.PrivateMemorySize64}（私有提交）两个不同指标；
     * JVM 的 {@code OperatingSystemMXBean} 不提供 RSS，故引入 OSHI。</p>
     */
    private Long workingSet(Object osBean) {
        var rss = getResidentSetSize();
        return rss != null ? rss : getCommittedVirtualMemory(osBean);
    }

    /** 常驻内存（resident set size），取不到返回 null */
    private Long getResidentSetSize() {
        try {
            var systemInfo = oshiSystemInfo;
            if (systemInfo == null) {
                synchronized (this) {
                    systemInfo = oshiSystemInfo;
                    if (systemInfo == null) {
                        systemInfo = new oshi.SystemInfo();
                        oshiSystemInfo = systemInfo;
                    }
                }
            }
            var os = systemInfo.getOperatingSystem();
            var process = os.getProcess(os.getProcessId());
            if (process != null && process.getResidentSetSize() > 0) {
                return process.getResidentSetSize();
            }
        } catch (Throwable e) {
            // OSHI 依赖 JNA 本地库，容器/受限环境下可能加载失败，静默回退
            log.debug("获取常驻内存(RSS)失败: {}", e.getMessage());
        }
        return null;
    }

    private Long getCommittedVirtualMemory(Object osBean) {
        try {
            if (osBean instanceof com.sun.management.OperatingSystemMXBean sunOsBean) {
                return sunOsBean.getCommittedVirtualMemorySize();
            }
        } catch (Exception e) {
            log.debug("获取已提交内存失败: {}", e.getMessage());
        }
        return 0L;
    }

    private List<SystemDiskVO> getDisks() {
        var list = new ArrayList<SystemDiskVO>();
        try {
            for (File root : File.listRoots()) {
                try {
                    long total = root.getTotalSpace();
                    if (total <= 0) {
                        continue;
                    }
                    long free = root.getFreeSpace();
                    long used = total - free;
                    list.add(new SystemDiskVO()
                            .setName(root.getAbsolutePath())
                            .setVolumeLabel("")
                            .setDriveFormat("")
                            .setTotalBytes(total)
                            .setFreeBytes(free)
                            .setUsedBytes(used)
                            .setUsagePercent(total > 0 ? Math.round((double) used / total * 1000) / 10.0 : 0.0));
                } catch (Exception ignored) {
                    // 单个磁盘读取失败时跳过
                }
            }
        } catch (Exception ignored) {
            // 忽略：不支持的环境
        }
        return list;
    }
}
