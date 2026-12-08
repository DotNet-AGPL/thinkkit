/**
 * 菜单管理页类型定义（按后端 MenuManageVo / MenuManageDto 对齐）
 */

/** 菜单类型枚举 */
export type MenuType = 'DIRECTORY' | 'MENU' | 'BUTTON'

/** 菜单管理页 - 视图对象 */
export namespace MenuManageVo {
  /** 导航菜单项（对应后端 NavVo） */
  export interface Nav {
    code: string
    name: string
    icon?: string
    path?: string
    children?: Nav[]
  }

  /** 菜单树（对应后端 MenuVo） */
  export interface Menu {
    code: string
    name: string
    description?: string
    parentCode: string
    menuType: MenuType
    sort: number
    path?: string
    status: boolean
    parentName?: string
    icon?: string
    permission?: string
    ancestors?: string
    createTime?: string
    updateTime?: string
    createBy?: number
    updateBy?: number
    children?: Menu[]
    hasChildren?: boolean
  }

  /** 菜单列表（对应后端 ListVo，不含子菜单树结构） */
  export interface List {
    code: string
    name: string
    description?: string
    parentCode: string
    menuType: MenuType
    sort: number
    path?: string
    status: boolean
    parentName?: string
    icon?: string
    permission?: string
    ancestors?: string
    createTime?: string
    updateTime?: string
    createBy?: number
    updateBy?: number
  }
}

/** 菜单管理页 - 入参 DTO */
export namespace MenuManageDto {
  /** 菜单创建/更新请求 */
  export interface Save {
    code?: string
    name: string
    description?: string
    parentCode?: string
    menuType: MenuType
    sort?: number
    path?: string
    status?: boolean
    parentName?: string
    icon?: string
    permission?: string
  }
}
