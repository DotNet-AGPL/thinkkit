import { get, post, put, del } from '@/utils/request'
import type { DepartmentManageVo, DepartmentManageDto } from '@/types/sysModule/department'

/**
 * 创建部门
 * @param departmentDTO 部门数据
 */
export function createDepartment(departmentDTO: DepartmentManageDto.Save): Promise<DepartmentManageVo.List> {
  return post<DepartmentManageVo.List>('/department', departmentDTO)
}

/**
 * 更新部门
 * @param code 部门编码
 * @param departmentDTO 部门数据
 */
export function updateDepartment(code: string, departmentDTO: DepartmentManageDto.Save): Promise<DepartmentManageVo.List> {
  return put<DepartmentManageVo.List>(`/department/code/${code}`, departmentDTO)
}

/**
 * 删除部门
 * @param code 部门编码
 */
export function deleteDepartment(code: string): Promise<string> {
  return del<string>(`/department/code/${code}`)
}

/**
 * 根据编码查询部门详情
 * @param code 部门编码
 */
export function getDepartmentByCode(code: string): Promise<DepartmentManageVo.List> {
  return get<DepartmentManageVo.List>(`/department/code/${code}`)
}

/**
 * 获取部门树（仅启用状态）
 */
export function getDepartmentTree(): Promise<DepartmentManageVo.Detail[]> {
  return get<DepartmentManageVo.Detail[]>('/department/tree')
}

/**
 * 获取所有部门树（包含禁用状态，用于管理）
 */
export function getAllDepartmentTree(): Promise<DepartmentManageVo.Detail[]> {
  return get<DepartmentManageVo.Detail[]>('/department/tree/all')
}

/**
 * 获取简化版部门树（用于前端选择器）
 */
export function getSimpleDepartmentTree(): Promise<DepartmentManageVo.Tree[]> {
  return get<DepartmentManageVo.Tree[]>('/department/selector')
}

/**
 * 获取所有岗位分类（供部门管理页使用）
 */
export function getPostCategories(): Promise<string[]> {
  return get<string[]>('/department/post-categories')
}

/**
 * 获取所有岗位等级（供部门管理页使用）
 */
export function getPostLevels(): Promise<DepartmentManageVo.PostLevel[]> {
  return get<DepartmentManageVo.PostLevel[]>('/department/post-levels')
}

/**
 * 获取用户选项列表（供部门管理页选择负责人使用）
 */
export function getDepartmentUserOptions(): Promise<DepartmentManageVo.UserOption[]> {
  return get<DepartmentManageVo.UserOption[]>('/department/user-options')
}

/**
 * 更新部门状态
 * @param code 部门编码
 * @param status 状态：ENABLED-启用，DISABLED-禁用
 */
export function updateDepartmentStatus(code: string, status: string): Promise<string> {
  return put<string>(`/department/code/${code}/status/${status}`)
}

/**
 * 设置主组织
 * @param code 部门编码
 */
export function setMasterOrg(code: string): Promise<string> {
  return put<string>(`/department/code/${code}/master`)
}

/**
 * 取消主组织
 * @param code 部门编码
 */
export function unsetMasterOrg(code: string): Promise<string> {
  return put<string>(`/department/code/${code}/unmaster`)
}
