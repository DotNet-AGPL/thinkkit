/**
 * 操作记录配置类型定义（按后端 OperationConfigManageDto 对齐）
 */
export namespace OperationConfigManageDto {
  /** 操作配置（列表/详情输出 + 创建/更新入参） */
  export interface Config {
    id: number
    code: string
    tableName: string
    tableComment: string
    entityClass: string
    interceptEnabled: boolean
    interceptOperations: string
    pkColumn: string
    pkType: string
    bizKeyColumn: string
    bizKeyName: string
    ignoreColumns: string
    sensitiveColumns: string
    extConfig: string
    tableSort: number
    createTime: string
    updateTime: string
    createBy: number
    updateBy: number
  }

  /** 实体信息 */
  export interface EntityInfo {
    tableName: string
    entityClass: string
    entityName: string
    tableComment: string
    moduleName: string
  }

  /** 字段信息 */
  export interface FieldInfo {
    columnName: string
    fieldName: string
    fieldType: string
    isPrimaryKey: boolean
    isLogicDelete: boolean
    fillStrategy: string
  }
}

/** 查询参数 */
export interface OperationConfigQueryParams {
  page?: number
  size?: number
  tableName?: string
}
