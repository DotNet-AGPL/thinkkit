/**
 * 登录历史类型定义（按后端 LoginHistoryManageVo / LoginHistoryManageDto 对齐）
 */

/** 设备类型 */
export type DeviceType = 'PC' | 'MOBILE' | 'TABLET' | 'MINI_PROGRAM' | 'APP'

/** 登录状态 */
export type LoginStatus = 'SUCCESS' | 'FAILED'

/** 分页结果 */
export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

/** 登录历史管理页 - 视图对象 */
export namespace LoginHistoryManageVo {
  /** 用户登录历史 */
  export interface Log {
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
    loginStatus: LoginStatus
    failReason: string
    logoutTime: string
    onlineDuration: number
    tokenId: string
    userAgent: string
    createTime: string
  }

  /** 每日登录次数 */
  export interface DailyCount {
    date: string
    count: number
    successCount: number
    failedCount: number
  }

  /** 登录历史统计信息 */
  export interface Statistics {
    totalLoginCount: number
    successLoginCount: number
    failedLoginCount: number
    todayLoginCount: number
    weekLoginCount: number
    monthLoginCount: number
    activeUserCount: number
    uniqueIpCount: number
    dailyLoginCounts: DailyCount[]
    browserStatistics: Record<string, number>
    osStatistics: Record<string, number>
    deviceTypeStatistics: Record<string, number>
  }
}

/** 登录历史管理页 - 入参 DTO */
export namespace LoginHistoryManageDto {
  /** 登录历史查询请求 */
  export interface Query {
    userCode?: string
    username?: string
    phone?: string
    loginStatus?: LoginStatus
    loginIp?: string
    deviceType?: DeviceType
    startTime?: string
    endTime?: string
    pageNum: number
    pageSize: number
  }
}

/** 查询表单状态 */
export interface QueryFormState {
  username: string
  phone: string
  loginStatus: '' | LoginStatus
  deviceType: '' | DeviceType
  dateRange: [string, string] | null
}
