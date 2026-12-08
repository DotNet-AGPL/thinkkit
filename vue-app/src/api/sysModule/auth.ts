import { post, get, put } from '@/utils/request'
import type { LoginRequest, JwtResponse, ChangePasswordRequest, UpdateProfileRequest } from '@/types/sysModule/auth'
import type { UserManageVo } from '@/types/sysModule/sysUser'

/**
 * 用户登录
 * @param data 登录参数
 * @returns JWT Token 信息
 */
export function login(data: LoginRequest): Promise<JwtResponse> {
  return post<JwtResponse>('/auth/login', data)
}

/**
 * 获取当前登录用户信息
 * @returns 用户详细信息
 */
export function getCurrentUser(): Promise<UserManageVo.Detail> {
  return get<UserManageVo.Detail>('/user/me')
}

/**
 * 更新当前用户资料
 * @param data 个人资料参数
 * @returns void
 */
export function updateCurrentUser(data: UpdateProfileRequest): Promise<void> {
  return put<void>('/user/me', data)
}

/**
 * 修改当前用户密码
 * @param data 修改密码参数
 * @returns void
 */
export function changePassword(data: ChangePasswordRequest): Promise<void> {
  return put<void>('/user/me/password', data)
}
