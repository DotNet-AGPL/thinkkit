import { computed, ref } from 'vue'
import { usePermissionStore } from '@/stores/permission'

/**
 * 权限管理组合式函数
 * 提供便捷的权限检查方法
 */
export function usePermission() {
  const permissionStore = usePermissionStore()
  const isLoading = ref(false)

  /**
   * 确保权限已加载
   */
  const ensureLoaded = async () => {
    if (!permissionStore.isLoaded) {
      isLoading.value = true
      await permissionStore.loadPermissions()
      isLoading.value = false
    }
  }

  /**
   * 检查是否有指定权限
   * @param authId 权限标识
   */
  const hasPermission = (authId: string | number): boolean => {
    return permissionStore.hasPermission(authId)
  }

  /**
   * 检查是否拥有任一权限
   * @param authIds 权限标识数组
   */
  const hasAnyPermission = (authIds: (string | number)[]): boolean => {
    return permissionStore.hasAnyPermission(authIds)
  }

  /**
   * 检查是否拥有所有权限
   * @param authIds 权限标识数组
   */
  const hasAllPermissions = (authIds: (string | number)[]): boolean => {
    return permissionStore.hasAllPermissions(authIds)
  }

  /**
   * 获取权限列表
   */
  const permissions = computed(() => permissionStore.permissionList)

  /**
   * 是否为超级管理员
   */
  const isSuperAdmin = computed(() => permissionStore.isSuperAdmin)

  /**
   * 是否已加载权限
   */
  const isLoaded = computed(() => permissionStore.isLoaded)

  return {
    isLoading,
    ensureLoaded,
    hasPermission,
    hasAnyPermission,
    hasAllPermissions,
    permissions,
    isSuperAdmin,
    isLoaded
  }
}
