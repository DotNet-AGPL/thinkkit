import { get, post } from '@/utils/request'
import type { LoginHistoryManageVo, LoginHistoryManageDto, PageResult } from '@/types/sysModule/loginHistory'

/**
 * 分页查询登录历史（管理员权限）
 * @param request 查询请求参数
 */
export function queryLoginHistoryPage(
  request: LoginHistoryManageDto.Query
): Promise<PageResult<LoginHistoryManageVo.Log>> {
  return post<PageResult<LoginHistoryManageVo.Log>>('/login-history/list', request)
}

/**
 * 获取当前会话（通过 tokenId，获取登录时长）
 */
export function getMyActiveSession(): Promise<LoginHistoryManageVo.Log | null> {
  return get<LoginHistoryManageVo.Log | null>('/login-history/my/active-sessions')
}

/**
 * 强制下线用户会话（管理员权限）
 * @param historyId 登录历史记录ID
 */
export function forceLogout(historyId: number): Promise<void> {
  return post<void>(`/login-history/force-logout/${historyId}`)
}

/**
 * 获取今日登录统计（管理员权限）
 */
export function getTodayStatistics(): Promise<LoginHistoryManageVo.Statistics> {
  return get<LoginHistoryManageVo.Statistics>('/login-history/statistics/today')
}

/**
 * 清理历史登录记录（管理员权限）
 * @param beforeDate 清理此日期之前的记录
 */
export function cleanupOldRecords(beforeDate: string): Promise<number> {
  return post<number>('/login-history/cleanup', null, {
    params: { beforeDate }
  })
}

/**
 * 获取用户名搜索建议（管理员权限）
 * @param keyword 搜索关键词
 */
export function getUsernameSuggestions(keyword: string): Promise<string[]> {
  return get<string[]>('/login-history/suggestions/username', {
    params: { keyword }
  })
}
