/**
 * 用户隔离的 Tabs 存储管理
 * 使用 sessionStorage 实现多用户间的 tabs 状态隔离存储
 */

// 存储版本号，用于数据迁移
const STORAGE_VERSION = 1

/**
 * Tab 项数据接口
 */
interface TabItem {
  title: string
  titleKey?: string
  path: string
  name: string
  icon?: string
  query?: Record<string, any>
}

/**
 * 用户 Tabs 数据接口
 */
interface UserTabsData {
  version: number
  tabList: TabItem[]
  activeTab: string
  cachedViews: string[]
  savedAt: number
}

/**
 * 生成存储 key
 * @param userCode 用户账号
 * @returns 存储 key
 */
function getStorageKey(userCode: string): string {
  return `user_tabs_${userCode}`
}

/**
 * 从 localStorage 获取当前登录用户的账号（code）
 * @returns 用户账号 或 null
 */
function getCurrentUserCode(): string | null {
  try {
    const userInfoStr = localStorage.getItem('userInfo')
    if (!userInfoStr) return null

    const userInfo = JSON.parse(userInfoStr)
    return userInfo?.code ?? null
  } catch {
    return null
  }
}

/**
 * 恢复指定用户的 tabs 数据
 * @param userCode 用户账号
 * @returns UserTabsData 或 null（版本不匹配或数据不存在）
 */
function restoreTabs(userCode: string): UserTabsData | null {
  try {
    const key = getStorageKey(userCode)
    const dataStr = sessionStorage.getItem(key)

    if (!dataStr) return null

    const data: UserTabsData = JSON.parse(dataStr)

    // 版本检查：版本不匹配返回 null
    if (data.version !== STORAGE_VERSION) {
      console.warn(`Tabs 数据版本不匹配: 期望 ${STORAGE_VERSION}, 实际 ${data.version}`)
      return null
    }

    return data
  } catch (error) {
    console.error('恢复 tabs 数据失败:', error)
    return null
  }
}

/**
 * 保存指定用户的 tabs 数据
 * @param userCode 用户账号
 * @param data 需要保存的 tabs 数据（不包含 version 和 savedAt）
 */
function saveTabs(
  userCode: string,
  data: Omit<UserTabsData, 'version' | 'savedAt'>
): void {
  try {
    const key = getStorageKey(userCode)
    const fullData: UserTabsData = {
      ...data,
      version: STORAGE_VERSION,
      savedAt: Date.now()
    }

    sessionStorage.setItem(key, JSON.stringify(fullData))
  } catch (error) {
    console.error('保存 tabs 数据失败:', error)
  }
}

/**
 * 清理指定用户的 tabs 数据
 * @param userCode 用户账号
 */
function clearTabs(userCode: string): void {
  try {
    const key = getStorageKey(userCode)
    sessionStorage.removeItem(key)
  } catch (error) {
    console.error('清理 tabs 数据失败:', error)
  }
}

/**
 * 清理当前登录用户的 tabs 数据
 * 便捷方法，用于登出时调用
 */
function clearCurrentUserTabs(): void {
  const userCode = getCurrentUserCode()
  if (userCode) {
    clearTabs(userCode)
  }
}

/**
 * 用户 Tabs 存储管理组合式函数
 * 提供用户隔离的 tabs 数据存储和恢复功能
 */
export function useUserTabs() {
  return {
    getStorageKey,
    getCurrentUserCode,
    restoreTabs,
    saveTabs,
    clearTabs,
    clearCurrentUserTabs
  }
}

// 导出类型定义
export type { TabItem, UserTabsData }

// 导出独立方法，方便直接调用
export {
  getStorageKey,
  getCurrentUserCode,
  restoreTabs,
  saveTabs,
  clearTabs,
  clearCurrentUserTabs
}
