import request from '@/utils/request'
import type { EntityMetaVo } from '@/types/sysModule/entityMeta'

export function getAllEntityMeta() {
  return request.get<EntityMetaVo[]>('/entity-meta/all')
}

export function getTableColumns(tableName: string) {
  return request.get<EntityMetaVo[]>(`/entity-meta/table/${tableName}/columns`)
}

export function getPrimaryKeyColumns(tableName: string) {
  return request.get<EntityMetaVo[]>(`/entity-meta/table/${tableName}/primary-keys`)
}
