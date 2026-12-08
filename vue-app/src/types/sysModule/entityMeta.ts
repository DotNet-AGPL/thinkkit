export interface EntityMetaVo {
  id: number
  entityClass: string
  entityName: string
  entityDesc?: string
  tableName: string
  columnName: string
  fieldName: string
  fieldDesc?: string
  fieldType: string
  isPrimaryKey: boolean
  isLogicDelete: boolean
  fillStrategy: string
  createTime: string
  updateTime: string
  createBy: number
  updateBy: number
}
