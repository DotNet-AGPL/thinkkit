/** 系统公告管理页 - 视图对象 */
export interface NoticeManageVO {}

export namespace NoticeManageVO {
  /** 系统公告列表项（分页查询专用） */
  export interface PageVO {
    id: number
    code?: string
    title?: string
    noticeType?: string
    level?: string
    isTop: boolean
    sort: number
    status: boolean
    publishTime?: string
    expireTime?: string
    createTime: string
  }

  /** 系统公告详情 */
  export interface DetailVO {
    id: number
    code?: string
    title?: string
    content?: string
    noticeType?: string
    level?: string
    isTop: boolean
    sort: number
    status: boolean
    publishTime?: string
    expireTime?: string
    createTime: string
  }
}

/** 系统公告管理页 - DTO */
export interface NoticeManageDTO {}

export namespace NoticeManageDTO {
  /** 保存（创建/更新共用） */
  export interface SaveDTO {
    code?: string
    title?: string
    content?: string
    noticeType?: string
    level?: string
    isTop?: boolean
    sort?: number
    status?: boolean
    publishTime?: string
    expireTime?: string
  }
}

/** 查询参数 */
export interface NoticeQueryParams {
  page: number
  size: number
  keyword?: string
  noticeType?: string
  status?: boolean
}
