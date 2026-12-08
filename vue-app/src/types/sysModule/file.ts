/**
 * 文件信息视图对象
 */
export interface SysFileVo {
  /** 文件ID */
  id: number
  /** 文件编码 */
  code: string
  /** 文件名称 */
  name: string
  /** 文件路径URL */
  url: string
  /** 文件大小（字节） */
  size: number
  /** 文件大小（格式化显示） */
  fileSizeDisplay: string
  /** 文件类型（扩展名） */
  fileType: string
  /** MIME类型 */
  mimeType: string
  /** 创建时间 */
  createTime: string
}

/**
 * 文件查询参数
 */
export interface FileQueryParams {
  /** 页码 */
  pageNum?: number
  /** 每页大小 */
  pageSize?: number
  /** 文件名称（模糊查询） */
  fileName?: string
  /** 文件类型 */
  fileType?: string
  /** 开始日期 */
  startDate?: string
  /** 结束日期 */
  endDate?: string
}

/**
 * 分页结果
 */
export interface PageResult<T> {
  /** 记录列表 */
  records: T[]
  /** 总记录数 */
  total: number
  /** 每页大小 */
  size: number
  /** 当前页码 */
  current: number
  /** 总页数 */
  pages: number
}
