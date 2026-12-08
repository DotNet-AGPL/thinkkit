import { get } from '@/utils/request'
import type {
  OperationLogManageVo,
  OperationLogQueryDTO,
  PageResult
} from '@/types/sysModule/operationLog'

/**
 * 分页查询操作记录
 * @param params 查询参数
 */
export function getOperationLogPage(params: OperationLogQueryDTO): Promise<PageResult<OperationLogManageVo.Log>> {
  return get<PageResult<OperationLogManageVo.Log>>('/operation-log', { params })
}

/**
 * 获取操作记录详情
 * @param code 操作记录编码（稳定标识）
 */
export function getOperationLogDetail(code: string): Promise<OperationLogManageVo.DetailResponse> {
  return get<OperationLogManageVo.DetailResponse>(`/operation-log/code/${code}`)
}

/**
 * 获取操作类型列表
 */
export function getOperationTypes(): Promise<OperationLogManageVo.TypeOption[]> {
  return get<OperationLogManageVo.TypeOption[]>('/operation-log/operation-types')
}
