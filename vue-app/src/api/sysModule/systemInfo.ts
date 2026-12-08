import { get } from '@/utils/request'

/** 系统信息（对应服务端 Presentation.Models.SystemInfoVo） */
export interface SystemInfoVo {
  // ===== 主机信息 =====
  /** 机器名称 */
  machineName: string
  /** 操作系统版本 */
  osVersion: string
  /** 系统架构 */
  osArchitecture: string
  /** 处理器标识（部分平台可能为空） */
  processorIdentifier: string | null
  /** 处理器核心数 */
  processorCount: number
  /** 本地时区 */
  timeZone: string
  /** 主机启动时间 */
  hostBootTime: string
  /** 主机运行时长（秒） */
  hostUptimeSeconds: number
  /** 磁盘列表 */
  disks: SystemInfoVo.DiskVo[]

  // ===== 应用信息 =====
  /** 应用版本 */
  appVersion: string
  /** 运行环境 */
  environmentName: string
  /** 运行时版本 */
  runtimeVersion: string
  /** 运行时描述 */
  frameworkDescription: string
  /** 进程架构 */
  processArchitecture: string
  /** 进程启动时间（受限环境可能为空） */
  processStartTime: string | null
  /** 进程运行时长（秒） */
  processUptimeSeconds: number | null
  /** 线程数 */
  threadCount: number
  /** 工作集内存（字节） */
  workingSet: number
  /** 私有内存（字节） */
  privateMemory: number
  /** 托管内存（字节） */
  managedMemory: number
  /** GC 可用内存上限（字节） */
  gcAvailableMemory: number
  /** 数据库提供程序 */
  dbProvider: string | null
  /** 应用根目录 */
  baseDirectory: string
  /** 文件存储目录 */
  storagePath: string

  // ===== 运行参数 =====
  /** 运行参数（白名单环境变量；key 为原始变量名，value 可能为 null） */
  containerEnv: Record<string, string | null>
}

/** 系统信息内嵌类型（对应服务端 SystemInfoVo 的内嵌 DiskVo） */
export namespace SystemInfoVo {
  /** 磁盘信息 */
  export interface DiskVo {
    /** 盘符 */
    name: string
    /** 卷标 */
    volumeLabel: string
    /** 文件系统 */
    driveFormat: string
    /** 总容量（字节） */
    totalBytes: number
    /** 可用空间（字节） */
    freeBytes: number
    /** 已用空间（字节） */
    usedBytes: number
    /** 使用率（%） */
    usagePercent: number
  }
}

/**
 * 获取系统信息
 */
export function getSystemInfo(): Promise<SystemInfoVo> {
  return get<SystemInfoVo>('/system/info')
}
