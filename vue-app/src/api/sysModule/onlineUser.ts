import request from '@/utils/request'
import type { OnlineUserManageVo, OnlineUserManageDto } from '@/types/sysModule/onlineUser'

/**
 * 分页查询在线用户
 */
export function queryOnlineUsers(params: OnlineUserManageDto.Query): Promise<{ records: OnlineUserManageVo.User[]; total: number }> {
  return request.post('/online-user/list', params)
}

/**
 * 获取在线用户统计信息（按设备类型分组）
 */
export function getOnlineUserStatistics(): Promise<OnlineUserManageVo.Statistics> {
  return request.get('/online-user/statistics')
}

/**
 * 强制下线指定会话
 */
export function forceLogout(tokenId: string): Promise<void> {
  return request.post(`/online-user/force-logout/${tokenId}`)
}
