/**
 * 在线用户类型定义（按后端 OnlineUserManageVo / OnlineUserManageDto 对齐）
 */

/** 设备类型 */
export type DeviceType = 'PC' | 'MOBILE' | 'TABLET' | 'MINI_PROGRAM' | 'APP'

/** 在线用户管理页 - 视图对象 */
export namespace OnlineUserManageVo {
  /** 在线用户信息（对应后端 UserVo） */
  export interface User {
    id: number
    userCode: string
    username: string
    phone: string
    loginTime: string
    loginIp: string
    loginLocation: string
    browser: string
    browserVersion: string
    operatingSystem: string
    deviceType: DeviceType
    tokenId: string
    onlineDuration: number
    tokenExpireTime: string
    tenantId?: number
  }

  /** 在线用户统计信息（对应后端 StatisticsVo） */
  export interface Statistics {
    totalCount?: number
    userCount?: number
    sessionCount?: number
    pcCount?: number
    mobileCount?: number
    tabletCount?: number
    deviceTypeStatistics?: Record<string, number>
  }
}

/** 在线用户管理页 - 入参 DTO */
export namespace OnlineUserManageDto {
  /** 在线用户查询请求 */
  export interface Query {
    pageNum: number
    pageSize: number
    username?: string
    phone?: string
    deviceType?: string
  }
}
