import { get, post, put, del } from '@/utils/request'
import type { UserManageVo, UserManageDto, UserQueryParams } from '@/types/sysModule/sysUser'

/** 分页查询 */
export function getUserPage(params: UserQueryParams) {
  return get<{ records: UserManageVo.Page[]; total: number }>('/user/page', { params })
}

/** 获取详情（包含部门数据） */
export function getUserDetail(code: string) {
  return get<UserManageVo.Detail>(`/user/${code}`)
}

/** 创建用户 */
export function createUser(data: UserManageDto.Create) {
  return post<{ code: string }>('/user', data)
}

/** 更新用户 */
export function updateUser(data: UserManageDto.Update) {
  return put('/user', data)
}

/** 删除用户 */
export function deleteUser(code: string) {
  return del(`/user/${code}`)
}

/** 重置密码 */
export function resetPassword(userCode: string, newPassword?: string) {
  return put(`/user/${userCode}/reset-password`, null, {
    params: newPassword ? { newPassword } : undefined
  })
}
