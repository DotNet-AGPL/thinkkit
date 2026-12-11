/** 数据管理（表浏览 + SQL 操作台）类型定义 */

/** 表概览 */
export interface DataTableVo {
  name: string
  comment?: string
  rowCount: number
  columnCount: number
  isScd2: boolean
}

/** 列信息 */
export interface DataColumnVo {
  name: string
  dataType: string
  notNull: boolean
  isPrimaryKey: boolean
  defaultValue?: string
  comment?: string
  isSensitive: boolean
}

/** 索引信息 */
export interface DataIndexVo {
  name: string
  unique: boolean
  columns: string[]
}

/** 表详情 */
export interface DataTableDetailVo {
  name: string
  comment?: string
  ddl?: string
  isScd2: boolean
  columns: DataColumnVo[]
  indexes: DataIndexVo[]
}

/** 行数据（值已转为展示字符串，敏感列已脱敏） */
export type DataRow = Record<string, string | null>

/** 表数据分页结果 */
export interface DataTableRowsVo {
  table: string
  columns: string[]
  rows: DataRow[]
  total: number
  page: number
  size: number
  durationMs: number
  includeHistory: boolean
}

/** 表数据查询参数 */
export interface DataTableRowsQuery {
  page: number
  size: number
  orderBy?: string
  desc?: boolean
  keyword?: string
  history?: boolean
}

/** SQL 执行结果 */
export interface DataExecuteVo {
  kind: string
  keyword: string
  columns: string[]
  rows: DataRow[]
  affectedRows: number
  durationMs: number
  truncated: boolean
  isScd2Table: boolean
  backupFile?: string
}

/** 执行历史 */
export interface DataQueryLogVo {
  id: number
  operatorCode?: string
  operatorName?: string
  sqlText?: string
  statementType?: string
  targetTable?: string
  affectedRows: number
  durationMs: number
  success: boolean
  errorMessage?: string
  ipAddress?: string
  createTime: string
}
