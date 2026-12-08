import { get } from '@/utils/request'

/**
 * 获取当前登录用户的权限标识列表
 * @param userCode 用户编码
 * @returns 权限标识列表（authId 字符串数组）
 */
export function getUserPermissions(userCode: string): Promise<string[]> {
  return get<string[]>(`/role/user/${userCode}/permissions`)
}

/**
 * 检查用户是否有指定权限
 * @param userCode 用户编码
 * @param permission 权限标识（authId）
 * @returns 是否有权限
 */
export function checkUserPermission(userCode: string, permission: string): Promise<boolean> {
  return get<boolean>(`/role/user/${userCode}/check-permission`, {
    params: { permission }
  })
}

/**
 * 检查当前用户是否有指定权限
 * @param permission 权限标识（authId）
 * @returns 是否有权限
 */
export function checkCurrentUserPermission(permission: string): Promise<boolean> {
  const userInfo = localStorage.getItem('userInfo')
  if (!userInfo) {
    return Promise.resolve(false)
  }
  try {
    const user = JSON.parse(userInfo)
    return checkUserPermission(user.userCode, permission)
  } catch {
    return Promise.resolve(false)
  }
}
