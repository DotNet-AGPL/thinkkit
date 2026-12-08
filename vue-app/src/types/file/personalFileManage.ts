/** 个人文件管理页 - 视图对象 */
export interface PersonalFileManageVO {}

export namespace PersonalFileManageVO {
  /** 个人文件列表项（分页查询专用） */
  export interface PageVO {
    id: number
    code?: string
    fileData?: string
    remark?: string
    createTime: string
  }

  /** 个人文件详情 */
  export interface DetailVO {
    id: number
    code?: string
    fileData?: string
    remark?: string
    createTime: string
  }
}

/** 个人文件管理页 - DTO */
export interface PersonalFileManageDTO {}

export namespace PersonalFileManageDTO {
  /** 保存（创建/更新共用） */
  export interface SaveDTO {
    code?: string
    fileData?: string
    remark?: string
  }
}

/** 查询参数 */
export interface PersonalFileQueryParams {
  page: number
  size: number
  keyword?: string
}
