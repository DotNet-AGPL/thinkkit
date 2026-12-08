import { get } from '@/utils/request'
import type { DepartmentManageVo } from '@/types/sysModule/department'

/**
 * 根据部门编码查询岗位列表
 * @param deptCode 部门编码
 */
export function getPostsByDepartmentCode(deptCode: string): Promise<DepartmentManageVo.Post[]> {
  return get<DepartmentManageVo.Post[]>(`/post/department/${deptCode}`)
}
