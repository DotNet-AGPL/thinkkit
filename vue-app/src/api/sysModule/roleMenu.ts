import { del } from '@/utils/request'

/**
 * 角色-菜单关系管理 API
 */

/**
 * 移除角色的单个菜单权限（级联删除子菜单）
 * @param roleCode 角色编码
 * @param menuCode 菜单编码
 * @returns 删除的菜单数量
 */
export function removeMenuFromRole(roleCode: string, menuCode: string): Promise<number> {
  return del<number>(`/role-menu/${roleCode}/menu/${menuCode}`)
}
