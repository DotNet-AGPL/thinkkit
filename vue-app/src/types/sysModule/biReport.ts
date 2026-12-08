/**
 * BI报表类型定义
 */

/** BI报表状态枚举 */
export type BiReportStatus = 'ENABLED' | 'DISABLED'

/** BI报表状态映射 */
export const BiReportStatusMap: Record<BiReportStatus, string> = {
  ENABLED: '启用',
  DISABLED: '禁用'
}

/** 报表类型枚举 */
export type ReportType = 'TABLE' | 'CHART' | 'CARD' | 'MIXED'

/** 筛选操作符 */
export type FilterOperator =
  | '='
  | '!='
  | '>'
  | '<'
  | '>='
  | '<='
  | 'LIKE'
  | 'NOT_LIKE'
  | 'IN'
  | 'NOT_IN'
  | 'IS_NULL'
  | 'IS_NOT_NULL'
  | 'BETWEEN'

/** 分页结果 */
export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

/** 报表查询参数 */
export interface BiReportQueryParams {
  pageNum?: number
  pageSize?: number
  code?: string
  reportName?: string
  reportType?: string
  status?: BiReportStatus
}

/** 报表类型选项 */
export const REPORT_TYPE_OPTIONS = [
  { label: '表格', value: 'TABLE' },
  { label: '图表', value: 'CHART' },
  { label: '卡片', value: 'CARD' },
  { label: '混合', value: 'MIXED' }
]

/** 连接类型选项 */
export const JOIN_TYPE_OPTIONS = [
  { label: 'LEFT JOIN (左连接)', value: 'LEFT_JOIN' },
  { label: 'RIGHT JOIN (右连接)', value: 'RIGHT_JOIN' },
  { label: 'INNER JOIN (内连接)', value: 'INNER_JOIN' },
  { label: 'FULL JOIN (全连接)', value: 'FULL_JOIN' },
  { label: 'UNION ALL (联合)', value: 'UNION_ALL' }
]

/** 筛选操作符选项 */
export const FILTER_OPERATOR_OPTIONS = [
  { label: '等于 (=)', value: '=' },
  { label: '不等于 (!=)', value: '!=' },
  { label: '大于 (>)', value: '>' },
  { label: '小于 (<)', value: '<' },
  { label: '大于等于 (>=)', value: '>=' },
  { label: '小于等于 (<=)', value: '<=' },
  { label: '包含 (LIKE)', value: 'LIKE' },
  { label: '不包含 (NOT LIKE)', value: 'NOT_LIKE' },
  { label: '在列表中 (IN)', value: 'IN' },
  { label: '不在列表中 (NOT IN)', value: 'NOT_IN' },
  { label: '为空 (IS NULL)', value: 'IS_NULL' },
  { label: '不为空 (IS NOT NULL)', value: 'IS_NOT_NULL' },
  { label: '区间 (BETWEEN)', value: 'BETWEEN' }
]

/** 聚合函数选项 */
export const AGGREGATION_OPTIONS = [
  { label: '无', value: '' },
  { label: '求和 (SUM)', value: 'SUM' },
  { label: '计数 (COUNT)', value: 'COUNT' },
  { label: '平均值 (AVG)', value: 'AVG' },
  { label: '最大值 (MAX)', value: 'MAX' },
  { label: '最小值 (MIN)', value: 'MIN' }
]

/** 参数类型选项 */
export const PARAM_TYPE_OPTIONS = [
  { label: '字符串', value: 'STRING' },
  { label: '数字', value: 'NUMBER' },
  { label: '日期', value: 'DATE' },
  { label: '日期时间', value: 'DATETIME' },
  { label: '下拉选择', value: 'SELECT' }
]

/** 排序方向选项 */
export const ORDER_DIRECTION_OPTIONS = [
  { label: '升序 (ASC)', value: 'ASC' },
  { label: '降序 (DESC)', value: 'DESC' }
]

/** BI报表管理页 - 视图对象 */
export namespace BiReportManageVo {
  /** 报表（列表/编辑） */
  export interface Report {
    tenantId?: number
    code: string
    reportName: string
    reportType: ReportType
    reportIcon?: string
    description?: string
    dataTableName?: string
    tableName?: string
    querySql?: string
    queryFields?: string
    queryJoins?: string
    queryWhere?: string
    queryGroupBy?: string
    queryHaving?: string
    queryOrderBy?: string
    queryParams?: string
    queryTimeout?: number
    cacheEnabled: boolean
    cacheDuration?: number
    displayConfig?: string
    filterConfig?: string
    paginationEnabled: boolean
    pageSize?: number
    maxPageSize?: number
    exportEnabled: boolean
    exportFormats?: string
    exportMaxRows?: number
    viewCount?: number
    lastViewTime?: string
    sort: number
    status: BiReportStatus
    createTime?: string
    updateTime?: string
    createBy?: number
    updateBy?: number
  }

  /** 数据源（实体元数据，按表去重） */
  export interface DataSource {
    id: number
    tableName: string
    entityName: string
    entityDesc?: string
  }

  /** 数据表列元数据 */
  export interface TableColumn {
    id: number
    tableName: string
    columnName: string
    fieldName?: string
    fieldDesc?: string
  }

  /** 报表统计信息 */
  export interface Statistics {
    totalCount: number
    totalResultCount: number
    avgExecutionTime: string | null
    failCount: number
    exportCount: number
    todayCount: number
    weekCount: number
  }
}

/** BI报表查看页 - 视图对象 */
export namespace BiReportViewVo {
  /** 报表详情 */
  export interface Report {
    tenantId?: number
    code: string
    reportName: string
    reportType: ReportType
    reportIcon?: string
    description?: string
    dataTableName?: string
    tableName?: string
    querySql?: string
    queryFields?: string
    queryJoins?: string
    queryWhere?: string
    queryGroupBy?: string
    queryHaving?: string
    queryOrderBy?: string
    queryParams?: string
    queryTimeout?: number
    cacheEnabled: boolean
    cacheDuration?: number
    displayConfig?: string
    filterConfig?: string
    paginationEnabled: boolean
    pageSize?: number
    maxPageSize?: number
    exportEnabled: boolean
    exportFormats?: string
    exportMaxRows?: number
    viewCount?: number
    lastViewTime?: string
    sort: number
    status: BiReportStatus
    createTime?: string
    updateTime?: string
    createBy?: number
    updateBy?: number
  }

  /** 执行结果 */
  export interface ExecuteResult {
    code?: string
    reportName?: string
    data: Record<string, unknown>[]
    columns: ExecuteColumn[]
    total?: number
    pageNum?: number
    pageSize?: number
    executionTime?: number
    fromCache?: boolean
  }

  /** 执行结果列信息 */
  export interface ExecuteColumn {
    columnName: string
    displayName?: string
    dataType?: string
    displayOrder?: number
    isDisplay?: boolean
    dictType?: string
  }
}

/** BI报表查看记录 - 视图对象 */
export namespace BiReportHistoryVo {
  /** 查看/导出流水 */
  export interface Log {
    id: number
    startTime?: string
    endTime?: string
    queryUserCode?: string
    queryUserName?: string
    queryParams?: string
    resultCount: number
    executionTime: number
    queryResult?: string
    errorMessage?: string
    isExport: boolean
    exportFormat?: string
    exportRows: number
    clientIp?: string
    userAgent?: string
  }

  /** 查看记录分页结果 */
  export interface Page {
    records: Log[]
    total: number
    size: number
    current: number
  }
}

/** BI报表管理页 - 入参 DTO */
export namespace BiReportManageDto {
  /** 报表创建/更新请求 */
  export interface Save {
    code: string
    reportName: string
    reportType?: ReportType
    reportIcon?: string
    description?: string
    dataTableName?: string
    tableName?: string
    querySql?: string
    queryFields?: string
    queryJoins?: string
    queryWhere?: string
    queryGroupBy?: string
    queryHaving?: string
    queryOrderBy?: string
    queryParams?: string
    queryTimeout?: number
    cacheEnabled?: boolean
    cacheDuration?: number
    displayConfig?: string
    filterConfig?: string
    paginationEnabled?: boolean
    pageSize?: number
    maxPageSize?: number
    exportEnabled?: boolean
    exportFormats?: string
    exportMaxRows?: number
    sort?: number
    status?: BiReportStatus
  }
}

/** BI报表查看页 - 入参 DTO */
export namespace BiReportViewDto {
  /** 报表执行请求 */
  export interface Execute {
    code?: string
    params?: Record<string, unknown>
    sortConfigs?: Sort[]
    filterConfigs?: BiReportViewConfig.Filter[]
    pageNum?: number
    pageSize?: number
    preview?: boolean
    isExport?: boolean
    exportFormat?: string
  }

  /** 排序条件 */
  export interface Sort {
    fieldName?: string
    fieldAlias?: string
    orderDirection?: string
    priority?: number
    nullsLast?: boolean
  }
}

/** BI报表管理页 - 配置 */
export namespace BiReportManageConfig {
  /** 查询字段配置 */
  export interface Field {
    id?: number
    tableName: string
    columnName: string
    columnComment?: string
    alias?: string
    aggregation?: string
    isDisplay: boolean
    displayOrder: number
    expression?: string
    isGroupBy?: boolean
  }

  /** 关联表配置 */
  export interface Join {
    id?: number
    joinType: 'LEFT_JOIN' | 'RIGHT_JOIN' | 'INNER_JOIN' | 'FULL_JOIN' | 'UNION_ALL'
    leftTableName: string
    rightTableName: string
    joinConditions: JoinCondition[]
    tableAlias?: string
  }

  /** 关联条件 */
  export interface JoinCondition {
    leftColumn: string
    operator: '=' | '!=' | '>' | '<' | '>=' | '<='
    rightColumn: string
  }

  /** 筛选条件配置 */
  export interface Filter {
    id?: number
    tableName: string
    columnName: string
    columnComment?: string
    fieldDesc?: string
    operator: FilterOperator
    expression?: string
    valueType?: 'param' | 'constant'
    value?: string
    paramKey?: string
    paramName?: string
    paramType?: string
    isRequired?: boolean
    defaultValue?: string
    dictType?: string
    selectOptions?: string
  }

  /** 排序条件配置 */
  export interface OrderBy {
    id?: number
    tableName: string
    columnName: string
    columnComment?: string
    fieldDesc?: string
    expression?: string
    orderDirection: 'ASC' | 'DESC'
    orderIndex: number
  }

  /** 扩展列配置 */
  export interface ExtendedColumn {
    id: number
    tableName: string
    tableAlias?: string
    columnName: string
    columnComment?: string
    fieldDesc?: string
    dataType?: string
    isPk?: boolean
    isNullable?: boolean
    isDisplay?: boolean
    isGroupBy?: boolean
    isSensitive?: boolean
    displayName?: string
    dictType?: string
    sort?: number
    isSelected?: boolean
    expression?: string
  }
}

/** BI报表查看页 - 配置 */
export namespace BiReportViewConfig {
  /** 查询字段配置 */
  export interface Field {
    id?: number
    tableName: string
    columnName: string
    columnComment?: string
    alias?: string
    aggregation?: string
    isDisplay: boolean
    displayOrder: number
    expression?: string
    isGroupBy?: boolean
  }

  /** 查询参数配置 */
  export interface Param {
    paramKey: string
    paramName: string
    paramType: 'STRING' | 'NUMBER' | 'DATE' | 'DATETIME' | 'SELECT'
    isRequired: boolean
    defaultValue?: string
    dictType?: string
    selectOptions?: string
    columnName?: string
    tableName?: string
    operator?: string
  }

  /** 筛选条件配置 */
  export interface Filter {
    tableName?: string
    columnName?: string
    columnComment?: string
    operator?: FilterOperator
    expression?: string
    valueType?: 'param' | 'constant'
    value?: string
    paramKey?: string
    paramName?: string
    paramType?: string
    isRequired?: boolean
  }
}
