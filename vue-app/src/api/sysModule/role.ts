import { get, post, put, del } from '@/utils/request'
import type { RoleManageVo, RoleManageDto } from '@/types/sysModule/role'

/**
 * 创建角色
 * @param data 角色数据
 */
export function createRole(data: RoleManageDto.Create): Promise<RoleManageVo.Detail> {
  return post<RoleManageVo.Detail>('/role', data)
}

/**
 * 更新角色
 * @param roleCode 角色编码
 * @param data 角色数据
 */
export function updateRole(roleCode: string, data: RoleManageDto.Update): Promise<RoleManageVo.Detail> {
  return put<RoleManageVo.Detail>(`/role/${roleCode}`, data)
}

/**
 * 删除角色
 * @param roleCode 角色编码
 */
export function deleteRole(roleCode: string): Promise<string> {
  return del<string>(`/role/${roleCode}`)
}

/**
 * 获取所有启用的角色列表
 */
export function getAllEnabledRoles(): Promise<RoleManageVo.Detail[]> {
  return get<RoleManageVo.Detail[]>('/role/list')
}

/**
 * 获取角色关联的用户列表
 * @param roleCode 角色编码
 */
export function getRoleUsers(roleCode: string): Promise<RoleManageVo.User[]> {
  return get<RoleManageVo.User[]>(`/role-member/${roleCode}/users`)
}

/**
 * 获取角色关联的部门列表
 * @param roleCode 角色编码
 */
export function getRoleDepartments(roleCode: string): Promise<RoleManageVo.Department[]> {
  return get<RoleManageVo.Department[]>(`/role-member/${roleCode}/departments`)
}

/**
 * 从角色中移除用户
 * @param roleCode 角色编码
 * @param userCode 用户编码
 */
export function removeUserFromRole(roleCode: string, userCode: string): Promise<string> {
  return del<string>(`/role-member/${roleCode}/user/${userCode}`)
}

/**
 * 从角色中移除部门
 * @param roleCode 角色编码
 * @param deptCode 部门编码
 */
export function removeDepartmentFromRole(roleCode: string, deptCode: string): Promise<string> {
  return del<string>(`/role-member/${roleCode}/department/${deptCode}`)
}

/**
 * 获取角色关联的岗位列表
 * @param roleCode 角色编码
 */
export function getRolePosts(roleCode: string): Promise<RoleManageVo.Post[]> {
  return get<RoleManageVo.Post[]>(`/role-member/${roleCode}/posts`)
}

/**
 * 从角色中移除岗位
 * @param roleCode 角色编码
 * @param postCode 岗位编码
 */
export function removePostFromRole(roleCode: string, postCode: string): Promise<string> {
  return del<string>(`/role-member/${roleCode}/post/${postCode}`)
}

/**
 * 获取角色关联的菜单列表
 * @param roleCode 角色编码
 */
export function getRoleMenus(roleCode: string): Promise<RoleManageVo.Menu[]> {
  return get<RoleManageVo.Menu[]>(`/role-member/${roleCode}/menus`)
}

/**
 * 为角色分配菜单
 * @param data 分配请求
 */
export function assignMenusToRole(data: RoleManageDto.AssignMenus): Promise<string> {
  return post<string>('/role-member/assign-menus', data)
}

/**
 * 同步角色成员（增量+减量）
 * @param data 成员变更数据
 */
export function syncRoleMembers(data: RoleManageDto.SyncMembers): Promise<string> {
  return post<string>('/role-member/assign-members', data)
}

/**
 * 设置角色主页菜单
 * @param roleCode 角色编码
 * @param menuCode 菜单编码（传null清除主页菜单）
 */
export function setRoleHomeMenu(roleCode: string, menuCode: string | null): Promise<string> {
  const url = `/role/${roleCode}/home-menu?menuCode=${menuCode === null ? '' : menuCode}`
  return put<string>(url)
}

/**
 * 获取角色主页菜单编码
 * @param roleCode 角色编码
 */
export function getRoleHomeMenuCode(roleCode: string): Promise<string | null> {
  return get<string | null>(`/role/${roleCode}/home-menu`)
}

/**
 * 获取用户主页菜单
 * @param userCode 用户编码
 */
export function getUserHomeMenu(userCode: string): Promise<any> {
  return get(`/role/user/${userCode}/home-menu`)
}

/**
 * 获取用户可访问的菜单列表（用于路由权限校验）
 * @param userCode 用户编码
 */
export function getUserMenus(userCode: string): Promise<any[]> {
  return get<any[]>(`/role/user/${userCode}/menus`)
}
