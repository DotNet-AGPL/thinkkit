import { get, post } from '@/utils/request'
import type {
  DataTableVo,
  DataTableDetailVo,
  DataTableRowsVo,
  DataTableRowsQuery,
  DataExecuteVo,
  DataQueryLogVo
} from '@/types/sysModule/dataAdmin'
import type { PageResult } from '@/types/sysModule/common'

/** 表列表 */
export function getDataTables(): Promise<DataTableVo[]> {
  return get<DataTableVo[]>('/data/tables')
}

/** 表详情（列 / 索引 / DDL） */
export function getDataTable(tableName: string): Promise<DataTableDetailVo> {
  return get<DataTableDetailVo>(`/data/tables/${encodeURIComponent(tableName)}`)
}

/** 分页读取表数据 */
export function getDataTableRows(
  tableName: string,
  params: DataTableRowsQuery
): Promise<DataTableRowsVo> {
  return get<DataTableRowsVo>(`/data/tables/${encodeURIComponent(tableName)}/rows`, { params })
}

/** 执行查询（仅 SELECT / WITH） */
export function queryData(sql: string): Promise<DataExecuteVo> {
  return post<DataExecuteVo>('/data/query', { sql }, { timeout: 35000 })
}

/** 执行写操作（需 sys:data:write + 确认文本） */
export function executeData(sql: string, confirm: string): Promise<DataExecuteVo> {
  return post<DataExecuteVo>('/data/execute', { sql, confirm }, { timeout: 35000 })
}

/** 执行历史 */
export function getDataHistory(params: {
  page: number
  size: number
}): Promise<PageResult<DataQueryLogVo>> {
  return get<PageResult<DataQueryLogVo>>('/data/history', { params })
}
