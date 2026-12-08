import { get, post, put, del } from '@/utils/request'
import type { MenuManageVo, MenuManageDto } from '@/types/sysModule/menu'

/**
 * 获取导航菜单树
 * @returns 菜单树形结构
 */
export function getNavMenus(): Promise<MenuManageVo.Nav[]> {
  return get<MenuManageVo.Nav[]>('/menu/nav')
}

/**
 * 创建菜单
 * @param menuDTO 菜单数据
 */
export function createMenu(menuDTO: MenuManageDto.Save): Promise<MenuManageVo.List> {
  return post<MenuManageVo.List>('/menu', menuDTO)
}

/**
 * 更新菜单
 * @param code 菜单编码
 * @param menuDTO 菜单数据
 */
export function updateMenu(code: string, menuDTO: MenuManageDto.Save): Promise<MenuManageVo.List> {
  return put<MenuManageVo.List>(`/menu/code/${code}`, menuDTO)
}

/**
 * 删除菜单
 * @param code 菜单编码
 */
export function deleteMenu(code: string): Promise<string> {
  return del<string>(`/menu/code/${code}`)
}

/**
 * 获取菜单树（仅启用状态）
 */
export function getMenuTree(): Promise<MenuManageVo.Menu[]> {
  return get<MenuManageVo.Menu[]>('/menu/tree')
}

/**
 * 获取所有菜单树（包含禁用状态，用于管理）
 */
export function getAllMenuTree(): Promise<MenuManageVo.Menu[]> {
  return get<MenuManageVo.Menu[]>('/menu/tree/all')
}

/**
 * 更新菜单状态
 * @param code 菜单编码
 * @param status 状态：false-禁用，true-启用
 */
export function updateMenuStatus(code: string, status: boolean): Promise<string> {
  return put<string>(`/menu/code/${code}/status/${status}`)
}
