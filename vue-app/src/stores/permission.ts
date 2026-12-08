import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getUserPermissions } from '@/api/sysModule/permission'
import { getUserMenus } from '@/api/sysModule/role'

/**
 * 权限状态管理 Store
 * 管理当前登录用户的按钮权限标识
 */
export const usePermissionStore = defineStore('permission', () => {
  // 状态：权限标识集合
  const permissions = ref<Set<string>>(new Set())
  
  // 状态：是否已加载权限
  const isLoaded = ref(false)
  
  // 状态：是否为超级管理员
  const isSuperAdmin = ref(false)
  
  // 状态：用户编码
  const userCode = ref<string | null>(null)

  // 状态：用户可访问的菜单路径集合（用于路由权限校验）
  const menuPaths = ref<Set<string>>(new Set())

  /**
   * 获取用户信息
   */
  const getUserInfo = (): { userCode: string; isAdmin: boolean } | null => {
    const userInfoStr = localStorage.getItem('userInfo')
    if (!userInfoStr) return null
    try {
      return JSON.parse(userInfoStr)
    } catch {
      return null
    }
  }

  /**
   * 从服务器加载用户权限
   */
  const loadPermissions = async (): Promise<boolean> => {
    const user = getUserInfo()
    if (!user) {
      console.warn('无法获取用户信息，权限加载失败')
      return false
    }
    
    // 提前判断是否为超级管理员
    if (user) {
      isSuperAdmin.value = user.isAdmin
    }
    
    userCode.value = user.userCode
    
    try {
      const [permissionList, menuList] = await Promise.all([
        getUserPermissions(userCode.value!),
        getUserMenus(userCode.value!)
      ])
      
      permissions.value = new Set(permissionList)
      
      // 提取菜单路径用于路由权限校验
      const extractPaths = (menus: any[], parentPath = ''): string[] => {
        const paths: string[] = []
        for (const menu of menus) {
          if (menu.path) {
            // 构建完整路径，与 router 的 to.path 格式一致
            const fullPath = parentPath ? `${parentPath}/${menu.path}` : `/${menu.path}`
            paths.push(fullPath)
          }
          if (menu.children && menu.children.length > 0) {
            const currentPath = menu.path ? (parentPath ? `${parentPath}/${menu.path}` : `/${menu.path}`) : parentPath
            paths.push(...extractPaths(menu.children, currentPath))
          }
        }
        return paths
      }
      menuPaths.value = new Set(extractPaths(menuList))
      
      isLoaded.value = true
      
      return true
    } catch (error) {
      console.error('加载权限失败:', error)
      return false
    }
  }

  /**
   * 检查是否有指定权限
   * @param authId 权限标识（按钮的 authId 属性值）
   * @returns 是否有权限
   */
  const hasPermission = (authId: string | number): boolean => {
    // 超级管理员拥有所有权限
    if (isSuperAdmin.value) {
      return true
    }
    
    // 未加载权限时，默认无权限
    if (!isLoaded.value) {
      console.warn('权限未加载，无法判断权限')
      return false
    }
    
    // 转换为字符串进行比较
    const permissionStr = String(authId)
    return permissions.value.has(permissionStr)
  }

  /**
   * 批量检查权限
   * @param authIds 权限标识数组
   * @returns 每个权限的检查结果
   */
  const hasPermissions = (authIds: (string | number)[]): boolean[] => {
    return authIds.map(id => hasPermission(id))
  }

  /**
   * 检查是否有访问该菜单路径的权限
   * @param path 菜单路径
   * @returns 是否有权限访问
   */
  const hasMenuPath = (path: string): boolean => {
    // 超级管理员拥有所有菜单路径的访问权限
    if (isSuperAdmin.value) {
      return true
    }
    
    // 未加载权限时，默认无权限
    if (!isLoaded.value) {
      console.warn('权限未加载，无法判断菜单权限')
      return false
    }
    
    return menuPaths.value.has(path)
  }

  /**
   * 检查是否拥有任一权限
   * @param authIds 权限标识数组
   * @returns 是否拥有任一权限
   */
  const hasAnyPermission = (authIds: (string | number)[]): boolean => {
    if (isSuperAdmin.value) return true
    return authIds.some(id => hasPermission(id))
  }

  /**
   * 检查是否拥有所有权限
   * @param authIds 权限标识数组
   * @returns 是否拥有所有权限
   */
  const hasAllPermissions = (authIds: (string | number)[]): boolean => {
    if (isSuperAdmin.value) return true
    return authIds.every(id => hasPermission(id))
  }

  /**
   * 清除权限（登出时调用）
   */
  const clearPermissions = (): void => {
    permissions.value.clear()
    menuPaths.value.clear()
    isLoaded.value = false
    isSuperAdmin.value = false
    userCode.value = null
  }

  /**
   * 获取所有权限列表
   */
  const permissionList = computed(() => Array.from(permissions.value))

  return {
    permissions,
    isLoaded,
    isSuperAdmin,
    userCode,
    permissionList,
    loadPermissions,
    hasPermission,
    hasPermissions,
    hasAnyPermission,
    hasAllPermissions,
    hasMenuPath,
    menuPaths,
    clearPermissions
  }
})
