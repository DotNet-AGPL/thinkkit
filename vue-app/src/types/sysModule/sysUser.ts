/**
 * 用户管理页类型定义（按后端 UserManageVo / UserManageDto 对齐）
 */

/** 用户管理页 - 视图对象 */
export namespace UserManageVo {
  /** 用户分页列表项 */
  export interface Page {
    id: number
    code: string
    username: string
    nickname?: string
    phone?: string
    email?: string
    gender?: string
    status?: string
    isAdmin: boolean
    deptCode?: string
    departmentName?: string
    postName?: string
    createTime: string
  }

  /** 用户详情（含部门） */
  export interface Detail {
    id: number
    code: string
    username: string
    nickname?: string
    phone?: string
    email?: string
    gender?: string
    status?: string
    isAdmin: boolean
    lastLoginIp?: string
    lastLoginTime?: string
    remarks?: string
    createTime: string
    departments?: Department[]
  }

  /** 用户部门 */
  export interface Department {
    id: number
    userCode?: string
    deptCode: string
    deptName?: string
    isMain: boolean
    postCode?: string
    postName?: string
    directSuperiorCode?: string
    directSuperiorName?: string
    sort?: number
    remark?: string
  }
}

/** 用户管理页 - 入参 DTO */
export namespace UserManageDto {
  /** 创建用户请求 */
  export interface Create {
    code?: string
    username?: string
    password?: string
    phone?: string
    email?: string
    nickname?: string
    gender?: string
    status?: string
    isAdmin?: boolean
    remarks?: string
    departments?: Department[]
  }

  /** 更新用户请求（code 为业务主键，不可修改） */
  export interface Update {
    code: string
    username?: string
    phone?: string
    email?: string
    nickname?: string
    gender?: string
    status?: string
    isAdmin?: boolean
    remarks?: string
    departments?: Department[]
  }

  /** 用户部门项 */
  export interface Department {
    id?: number
    userCode?: string
    deptCode: string
    isMain: boolean
    postCode?: string
    postName?: string
    directSuperiorCode?: string
    sort?: number
    remark?: string
  }
}

/** 查询参数 */
export interface UserQueryParams {
  page: number
  size: number
  keyword?: string
  status?: string
  deptCode?: string
}
