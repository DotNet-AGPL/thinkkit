/**
 * 部门管理页类型定义（按后端 DepartmentManageVo / DepartmentManageDto 对齐）
 */

/**
 * 组织类型枚举
 * 后端 @JsonValue 返回 String（枚举名称）
 */
export type OrgType = 'COMPANY' | 'DEPARTMENT' | 'GROUP' | 'OTHER'

/**
 * 组织类型映射
 */
export const OrgTypeMap: Record<string, string> = {
  COMPANY: '公司',
  DEPARTMENT: '部门',
  GROUP: '小组',
  OTHER: '其他'
}

/**
 * 部门状态枚举
 */
export type DepartmentStatus = 'ENABLED' | 'DISABLED'

/**
 * 部门状态映射
 */
export const DepartmentStatusMap: Record<DepartmentStatus, string> = {
  ENABLED: '启用',
  DISABLED: '禁用'
}

/** 部门管理页 - 视图对象 */
export namespace DepartmentManageVo {
  /** 部门树（对应后端 DetailVo） */
  export interface Detail {
    name: string
    code: string
    parentCode: string
    ancestors?: string
    isMasterOrg: boolean
    orgType: OrgType
    orgTypeName?: string
    leaderCode?: string
    leaderName?: string
    phone?: string
    email?: string
    address?: string
    status: DepartmentStatus
    sort: number
    remark?: string
    createTime?: string
    updateTime?: string
    createBy?: number
    updateBy?: number
    children?: Detail[]
    hasChildren?: boolean
  }

  /** 部门列表/详情（对应后端 ListVo，不含子部门树） */
  export interface List {
    name: string
    code: string
    parentCode?: string
    ancestors?: string
    isMasterOrg?: boolean
    orgType?: OrgType
    orgTypeName?: string
    leaderCode?: string
    leaderName?: string
    phone?: string
    email?: string
    address?: string
    status: DepartmentStatus
    sort?: number
    remark?: string
    createTime?: string
    updateTime?: string
    createBy?: number
    updateBy?: number
    posts?: SubPost[]
  }

  /** 部门树简化（选择器，对应后端 TreeVo） */
  export interface Tree {
    name: string
    code: string
    parentCode: string
    isMasterOrg?: boolean
    orgType?: OrgType
    leaderName?: string
    status?: DepartmentStatus
    sort?: number
    children?: Tree[]
  }

  /** 部门岗位子表（对应后端 SubPostVo） */
  export interface SubPost {
    code?: string
    deptCode?: string
    name: string
    category?: string
    level?: string
    sort?: number
    status?: string
    remark?: string
  }

  /** 岗位（对应后端 PostVo） */
  export interface Post {
    id: number
    deptCode: string
    departmentName?: string
    departmentCode?: string
    code: string
    name: string
    category?: string
    level?: string
    levelName?: string
    sort: number
    status?: string
    remark?: string
    createTime?: string
    updateTime?: string
  }

  /** 岗位等级选项（对应后端 PostLevelVo） */
  export interface PostLevel {
    level: string
    name: string
  }

  /** 用户选项（负责人下拉，对应后端 UserOptionVo） */
  export interface UserOption {
    code: string
    username: string
    name: string
  }
}

/** 部门管理页 - 入参 DTO */
export namespace DepartmentManageDto {
  /** 部门创建/更新请求 */
  export interface Save {
    name: string
    code?: string
    parentCode?: string
    ancestors?: string
    isMasterOrg?: boolean
    orgType?: OrgType
    leaderCode?: string
    leaderName?: string
    phone?: string
    email?: string
    address?: string
    status?: DepartmentStatus
    sort?: number
    remark?: string
    posts?: Post[]
  }

  /** 部门岗位子表项 */
  export interface Post {
    code?: string
    deptCode?: string
    name: string
    category?: string
    level?: string
    sort?: number
    status?: string
    remark?: string
  }
}
