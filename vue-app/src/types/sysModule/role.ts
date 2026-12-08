/**
 * 角色管理页类型定义（按后端 RoleManageVo / RoleManageDto 对齐）
 */

/** 角色管理页 - 视图对象 */
export namespace RoleManageVo {
  /** 角色详情（对应后端 DetailVo / 前端 RoleVO） */
  export interface Detail {
    /** 角色ID */
    id: number
    /** 编码 */
    code: string
    /** 名称 */
    name: string
    /** 角色描述 */
    description?: string
    /** 排序号 */
    sort?: number
    /** 状态：true-启用，false-禁用 */
    status: boolean
    /** 状态名称 */
    statusName?: string
    /** 主页菜单编码 */
    homeMenuCode?: string
    /** 主页菜单名称 */
    homeMenuName?: string
    /** 关联的菜单编码列表 */
    menuCodes?: string[]
    /** 关联的用户数量 */
    userCount?: number
    /** 关联的部门数量 */
    departmentCount?: number
    /** 创建时间 */
    createTime?: string
    /** 更新时间 */
    updateTime?: string
  }

  /** 角色用户成员（对应后端 UserVo / 前端 RoleUserVO） */
  export interface User {
    id?: number
    code?: string
    name?: string
    userCode?: string
    username?: string
    nickname?: string
    departmentName?: string
    createTime?: string
    createByName?: string
  }

  /** 角色部门成员（对应后端 DepartmentVo / 前端 RoleDepartmentVO） */
  export interface Department {
    id?: number
    code?: string
    name?: string
    deptCode: string
    departmentName?: string
    departmentCode?: string
    parentCode?: string
    leaderName?: string
    createTime?: string
    createByName?: string
  }

  /** 角色岗位成员（对应后端 PostVo / 前端 RolePostVO） */
  export interface Post {
    id?: number
    code?: string
    postCode?: string
    postName?: string
    postCategory?: string
    postLevel?: string
    postLevelName?: string
    deptCode?: string
    departmentName?: string
    createTime?: string
  }

  /** 角色菜单（对应后端 MenuVo / 前端 RoleMenuVO） */
  export interface Menu {
    id?: number
    code?: string
    name?: string
    menuCode: string
    menuName?: string
    menuType?: string
    path?: string
    icon?: string
    permission?: string
    parentCode?: string
    parentName?: string
    ancestors?: string
    createTime?: string
    createByName?: string
  }
}

/** 角色管理页 - 入参 DTO */
export namespace RoleManageDto {
  /** 创建角色请求 */
  export interface Create {
    code: string
    name: string
    description?: string
    sort?: number
    status?: boolean
  }

  /** 更新角色请求 */
  export interface Update {
    code?: string
    name?: string
    description?: string
    sort?: number
    status?: boolean
  }

  /** 分配菜单给角色请求 */
  export interface AssignMenus {
    roleCode: string
    menuCodes: string[]
  }

  /** 同步角色成员请求 */
  export interface SyncMembers {
    roleCode: string
    userCodes: CodeChanges
    deptCodes: CodeChanges
    postCodes: CodeChanges
  }

  /** 编码变更集合 */
  export interface CodeChanges {
    add: string[]
    remove: string[]
  }
}
