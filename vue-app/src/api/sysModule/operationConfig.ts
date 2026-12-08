import { get, post, put, del } from '@/utils/request'
import type { OperationConfigManageDto, OperationConfigQueryParams } from '@/types/sysModule/operationConfig'
import type { PageResult } from '@/types/sysModule/common'

export function getOperationConfigPage(params: OperationConfigQueryParams): Promise<PageResult<OperationConfigManageDto.Config>> {
  return get<PageResult<OperationConfigManageDto.Config>>('/operation-config/page', { params })
}

export function getAvailableEntities(): Promise<OperationConfigManageDto.EntityInfo[]> {
  return get<OperationConfigManageDto.EntityInfo[]>('/operation-config/entities')
}

export function getTableFields(tableName: string): Promise<OperationConfigManageDto.FieldInfo[]> {
  return get<OperationConfigManageDto.FieldInfo[]>(`/operation-config/table/${tableName}/fields`)
}

export function createOperationConfig(data: Partial<OperationConfigManageDto.Config>): Promise<void> {
  return post<void>('/operation-config', data)
}

export function updateOperationConfig(code: string, data: Partial<OperationConfigManageDto.Config>): Promise<void> {
  return put<void>(`/operation-config/code/${code}`, data)
}

export function deleteOperationConfig(code: string): Promise<void> {
  return del<void>(`/operation-config/code/${code}`)
}

export function toggleOperationConfig(code: string, enabled: boolean): Promise<void> {
  return put<void>(`/operation-config/code/${code}/toggle-intercept`, null, { params: { enabled } })
}
