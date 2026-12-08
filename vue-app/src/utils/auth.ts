import { usePermissionStore } from '@/stores/permission'
import { clearCurrentUserTabs } from '@/composables/useUserTabs'

/**
 * 清理当前登录态（统一登出清理逻辑）
 *
 * - 清理当前用户的 tabs 缓存
 * - 清理 token 与 userInfo（sessionStorage / localStorage）
 * - 重置权限 store
 *
 * 说明：本函数只负责状态清理，确认框与跳转由调用方处理。
 */
export function clearAuthState(): void {
  clearCurrentUserTabs()

  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
  sessionStorage.removeItem('token')

  try {
    usePermissionStore().clearPermissions()
  } catch (error) {
    console.error('重置权限状态失败:', error)
  }
}
