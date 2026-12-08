import { computed } from 'vue'
import { menuData } from './useMenuData'
import type { MenuManageVo } from '@/types/sysModule/menu'

/**
 * 菜单元数据映射组合式函数
 * 同时构建 path → MenuManageVo.Nav 和 code → MenuManageVo.Nav 映射表
 */
export function useMenuMetaMap() {
  const codeMap = computed(() => {
    const map = new Map<string, MenuManageVo.Nav>()

    const flatten = (items: MenuManageVo.Nav[]) => {
      for (const item of items) {
        map.set(item.code, item)
        if (item.children?.length) {
          flatten(item.children)
        }
      }
    }

    flatten(menuData.value)
    return map
  })

  const metaMap = computed<Map<string, MenuManageVo.Nav>>(() => {
    const pathMap = new Map<string, MenuManageVo.Nav>()

    const flatten = (items: MenuManageVo.Nav[]) => {
      for (const item of items) {
        if (item.path) {
          let normalizedPath = item.path
          if (!normalizedPath.startsWith('/')) {
            normalizedPath = `/${normalizedPath}`
          }
          pathMap.set(normalizedPath, item)
        }

        if (item.children?.length) {
          flatten(item.children)
        }
      }
    }

    flatten(menuData.value)
    return pathMap
  })

  const getMenuItemByPath = (path: string): MenuManageVo.Nav | undefined => {
    let normalizedPath = path
    if (!normalizedPath.startsWith('/')) {
      normalizedPath = `/${normalizedPath}`
    }
    return metaMap.value.get(normalizedPath)
  }

  const getMenuItemByCode = (code: string): MenuManageVo.Nav | undefined => {
    return codeMap.value.get(code)
  }

  /**
   * 构建 path → 祖级 code 链映射（用于自动展开激活项的父级菜单）
   */
  const pathAncestorsMap = computed<Map<string, string[]>>(() => {
    const map = new Map<string, string[]>()

    const flatten = (items: MenuManageVo.Nav[], ancestors: string[]) => {
      for (const item of items) {
        if (item.path) {
          let normalizedPath = item.path
          if (!normalizedPath.startsWith('/')) {
            normalizedPath = `/${normalizedPath}`
          }
          map.set(normalizedPath, ancestors)
        }
        if (item.children?.length) {
          flatten(item.children, [...ancestors, item.code])
        }
      }
    }

    flatten(menuData.value, [])
    return map
  })

  /**
   * 获取指定路由路径对应的祖级 code 列表（不含自身）
   */
  const getAncestorCodesByPath = (path: string): string[] => {
    let normalizedPath = path
    if (!normalizedPath.startsWith('/')) {
      normalizedPath = `/${normalizedPath}`
    }
    return pathAncestorsMap.value.get(normalizedPath) ?? []
  }

  return {
    getMenuItemByPath,
    getMenuItemByCode,
    getAncestorCodesByPath
  }
}
