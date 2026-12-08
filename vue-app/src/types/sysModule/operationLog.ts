/**
 * 操作记录类型定义（按后端 OperationLogManageVo 对齐）
 */

/** 操作日志管理页 - 视图对象 */
export namespace OperationLogManageVo {
  /** 操作记录（对应后端 LogVo） */
  export interface Log {
    id: number
    code: string
    operationType: string
    operationDesc: string
    targetTable: string
    targetRecordId: string
    targetRecordName: string
    requestMethod: string
    requestUrl: string
    requestParams: string
    requestBody: string
    responseCode: number
    responseMsg: string
    executionTime: number
    ipAddress: string
    location: string
    userAgent: string
    operatorCode: string
    operatorName: string
    operatorDeptId: string
    operatorDeptName: string
    changeCount: number
    configTableName: string
    sqlStatement: string
    sqlType: string
    createTime: string
  }

  /** 操作记录详情（对应后端 DetailVo） */
  export interface Detail {
    id: number
    operationLogId: number
    tableName: string
    recordId: string
    fieldName: string
    fieldDesc: string
    oldValue: string
    newValue: string
    changeType: number
    columnName: string
    displayName: string
    oldValueDisplay: string
    newValueDisplay: string
    createTime: string
  }

  /** 操作记录详情响应（对应后端 DetailResponseVo） */
  export interface DetailResponse {
    operationLog: Log
    changeDetails: Detail[]
  }

  /** 操作类型选项（对应后端 TypeOptionVo） */
  export interface TypeOption {
    value: string
    label: string
  }
}

/** 操作记录查询 DTO */
export interface OperationLogQueryDTO {
  operationType?: string
  targetTable?: string
  operatorCode?: string
  startTime?: string
  endTime?: string
  keyword?: string
  current?: number
  size?: number
}

/** 分页结果 */
export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

/** 查询表单状态 */
export interface OperationLogQueryForm {
  operationType: string
  targetTable: string
  dateRange: [string, string] | null
  keyword: string
}
