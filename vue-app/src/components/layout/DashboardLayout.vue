<template>
  <div class="dashboard-layout-container">
    <el-container class="outer-container">
      <!-- Header 区域 -->
      <AppHeader
        :is-mobile="isMobile"
        @command="handleCommand"
        @toggle-mobile-menu="toggleMobileMenu"
      />

      <el-container class="inner-container">
        <!-- 左侧菜单区域 - PC端 -->
        <AppSidebar
          v-if="!isMobile"
          :active-menu="activeMenu"
          :active-openeds="activeOpeneds"
          :is-collapse="isCollapse"
          :menu-data="menuData"
          @toggle-collapse="toggleCollapse"
          @menu-select="handleMenuSelect"
        />

        <!-- 移动端侧边栏抽屉 -->
        <div
          v-if="isMobile"
          class="mobile-sidebar-overlay"
          :class="{ 'is-visible': mobileMenuVisible }"
          @click="closeMobileMenu"
        >
          <div class="mobile-sidebar-wrapper" @click.stop>
            <AppSidebar
              :active-menu="activeMenu"
              :active-openeds="activeOpeneds"
              :is-collapse="false"
              :is-mobile="true"
              :menu-data="menuData"
              @menu-select="handleMobileMenuSelect"
              @toggle-collapse="toggleCollapse"
            />
          </div>
        </div>

        <el-main class="main-content" :class="{ 'is-mobile': isMobile }">
          <!-- Tabs 标签页 -->
          <div class="tabs-container">
            <el-tabs
              v-model="activeTab"
              type="card"
              @tab-click="handleTabClick"
              @tab-remove="handleTabRemove"
              @contextmenu.prevent="handleContextMenu"
            >
              <el-tab-pane
                v-for="tab in tabList"
                :key="getTabKey(tab)"
                :label="tab.title"
                :name="getTabKey(tab)"
                :closable="isTabClosable(tab)"
              >
                <template #label>
                  <span
                    class="tab-label"
                    @contextmenu.prevent="handleTabContextMenu($event, tab)"
                  >
                    <el-icon v-if="tab.icon" class="tab-icon">
                      <component :is="tab.icon" />
                    </el-icon>
                    {{ tab.title }}
                  </span>
                </template>
              </el-tab-pane>
            </el-tabs>
          </div>

          <!-- 页面内容区域 -->
          <div class="page-container">
            <router-view v-slot="{ Component, route }">
              <keep-alive :include="cachedViews">
                <component
                  :is="Component"
                  :key="route.path"
                  v-if="isRefreshing"
                />
              </keep-alive>
            </router-view>
          </div>
        </el-main>
      </el-container>
    </el-container>

    <!-- Tab 右键菜单 -->
    <el-dropdown
      ref="contextMenuRef"
      trigger="contextmenu"
      :teleported="true"
      popper-class="tab-context-menu"
      :popper-options="contextMenuPopperOptions"
    >
      <span></span>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item @click="refreshCurrentTab">
            <el-icon><Refresh /></el-icon>
            <span>刷新</span>
          </el-dropdown-item>
          <el-dropdown-item
            divided
            :disabled="isCurrentTabHome"
            @click="closeCurrentTab"
          >
            <el-icon><Close /></el-icon>
            <span>关闭当前</span>
          </el-dropdown-item>
          <el-dropdown-item
            :disabled="!canCloseLeftTabs"
            @click="closeLeftTabs"
          >
            <el-icon><ArrowLeft /></el-icon>
            <span>关闭左侧全部</span>
          </el-dropdown-item>
          <el-dropdown-item
            :disabled="!canCloseRightTabs"
            @click="closeRightTabs"
          >
            <el-icon><ArrowRight /></el-icon>
            <span>关闭右侧全部</span>
          </el-dropdown-item>
          <el-dropdown-item
            divided
            :disabled="!canCloseOtherTabs"
            @click="closeOtherTabs"
          >
            <el-icon><CircleClose /></el-icon>
            <span>关闭其它</span>
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Refresh,
  Close,
  ArrowLeft,
  ArrowRight,
  CircleClose
} from '@element-plus/icons-vue'
import type { MenuManageVo } from '@/types/sysModule/menu'
import { useMenuData } from '@/composables/useMenuData'
import { useUserTabs } from '@/composables/useUserTabs'
import { useMenuMetaMap } from '@/composables/useMenuMetaMap'
import AppHeader from '@/components/layout/AppHeader.vue'
import AppSidebar from '@/components/layout/AppSidebar.vue'
import { clearAuthState } from '@/utils/auth'

// Tab 类型定义
interface TabItem {
  title: string
  path: string
  name: string
  icon?: string
  query?: Record<string, any>
}

const router = useRouter()
const route = useRoute()
const { menuData } = useMenuData()
const { getCurrentUserCode, restoreTabs, saveTabs } = useUserTabs()
const { getMenuItemByPath, getMenuItemByCode, getAncestorCodesByPath } = useMenuMetaMap()

// 首页路径常量
const HOME_PATH = '/home'
// 首页路由名：从路由表取，避免与 router 定义漂移
// 注意：router.resolve().name 可能是 symbol，这里按本项目约定（字符串路由名）直接收敛为 string
const HOME_NAME = (router.resolve(HOME_PATH).name as string) || 'Home'

// 左侧菜单折叠状态
const isCollapse = ref<boolean>(false)

// 移动端相关
const isMobile = ref<boolean>(false)
const mobileMenuVisible = ref<boolean>(false)

// 检测是否为移动端
const checkMobile = () => {
  isMobile.value = window.innerWidth <= 768
  if (!isMobile.value) {
    mobileMenuVisible.value = false
  }
}

// 切换移动端菜单
const toggleMobileMenu = () => {
  mobileMenuVisible.value = !mobileMenuVisible.value
}

// 关闭移动端菜单
const closeMobileMenu = () => {
  mobileMenuVisible.value = false
}

// 移动端菜单选择
const handleMobileMenuSelect = (index: string) => {
  handleMenuSelect(index)
  closeMobileMenu()
}

// 当前激活的菜单项
const activeMenu = ref<string>('')

// 当前激活菜单的父级 code 链（用于自动展开）
const activeOpeneds = ref<string[]>([])

// Tabs 相关
const activeTab = ref<string>('')
const tabList = ref<TabItem[]>([])
const cachedViews = ref<string[]>([])
const isRefreshing = ref(true)
const isTabsRestored = ref(false)  // 标记 tabs 是否已从 storage 恢复
const pendingMenuCtx = ref<MenuManageVo.Nav | null>(null)  // 菜单点击上下文，供 addTabFromRoute 优先使用

// 生成 tab 的唯一 key（包含 query 参数）
const getTabKey = (tab: TabItem): string => {
  return tab.query && Object.keys(tab.query).length > 0
    ? `${tab.path}?${new URLSearchParams(tab.query).toString()}`
    : tab.path
}

// 从 sessionStorage 恢复 tab 列表（用户隔离）
const restoreTabList = () => {
  try {
    const userCode = getCurrentUserCode()
    if (!userCode) {
      console.warn('[Tabs] 无法获取当前用户账号，跳过恢复 tabs')
      isTabsRestored.value = true
      return
    }

    const userTabsData = restoreTabs(userCode)
    if (userTabsData) {
      tabList.value = userTabsData.tabList
      activeTab.value = userTabsData.activeTab
      cachedViews.value = userTabsData.cachedViews
    }
    isTabsRestored.value = true
  } catch (e) {
    console.error('[Tabs] 恢复 Tab 列表失败:', e)
    isTabsRestored.value = true
  }
}

// 保存 tab 列表到 sessionStorage（用户隔离）
const saveTabList = () => {
  // 如果 tabs 还未恢复完成，不执行保存（防止初始化时覆盖存储的数据）
  if (!isTabsRestored.value) return

  try {
    const userCode = getCurrentUserCode()
    if (!userCode) return

    saveTabs(userCode, {
      tabList: tabList.value,
      activeTab: activeTab.value,
      cachedViews: cachedViews.value
    })
  } catch (e) {
    console.error('[Tabs] 保存 Tab 列表失败:', e)
  }
}

// 右键菜单相关
const contextMenuRef = ref<any>(null)
const contextMenuTab = ref<TabItem | null>(null)
const contextMenuVisible = ref(false)
const contextMenuPosition = ref({ x: 0, y: 0 })

// 右键菜单 popper 配置
const contextMenuPopperOptions = computed(() => ({
  placement: 'bottom-start' as const,
  strategy: 'fixed' as const,
  modifiers: [
    {
      name: 'offset',
      options: {
        offset: [0, 0]
      }
    },
    {
      name: 'preventOverflow',
      enabled: false
    },
    {
      name: 'flip',
      enabled: false
    },
    {
      name: 'computeStyles',
      options: {
        gpuAcceleration: false,
        adaptive: false,
        roundOffsets: ({}: { x: number; y: number }) => ({
          x: Math.round(contextMenuPosition.value.x),
          y: Math.round(contextMenuPosition.value.y)
        })
      }
    }
  ]
}))

// 初始化首页 Tab
const initHomeTab = () => {
  const homeTab: TabItem = {
    title: '首页',
    path: HOME_PATH,
    name: HOME_NAME,
    icon: 'HomeFilled',
    query: {}
  }
  tabList.value = [homeTab]
  // 首页 tab 不带 query 参数
  activeTab.value = homeTab.path
}

// 判断是否为首页
const isHomeTab = (path: string): boolean => {
  return path === HOME_PATH
}

// 判断标签页是否可关闭
const isTabClosable = (tab: TabItem): boolean => {
  return !isHomeTab(tab.path)
}

// 计算当前右键菜单的 tab 是否为首页
const isCurrentTabHome = computed(() => {
  return contextMenuTab.value ? isHomeTab(contextMenuTab.value.path) : false
})

// 计算是否可以关闭左侧标签页
const canCloseLeftTabs = computed(() => {
  if (!contextMenuTab.value) return false
  const currentIndex = tabList.value.findIndex(
    tab => tab.path === contextMenuTab.value!.path
  )
  // 左侧有非首页的标签页才能关闭
  const leftTabs = tabList.value.slice(0, currentIndex)
  return leftTabs.some(tab => !isHomeTab(tab.path))
})

// 计算是否可以关闭右侧标签页
const canCloseRightTabs = computed(() => {
  if (!contextMenuTab.value) return false
  const currentIndex = tabList.value.findIndex(
    tab => tab.path === contextMenuTab.value!.path
  )
  const rightTabs = tabList.value.slice(currentIndex + 1)
  return rightTabs.length > 0
})

// 计算是否可以关闭其它标签页
const canCloseOtherTabs = computed(() => {
  if (!contextMenuTab.value) return false
  const otherTabs = tabList.value.filter(
    tab => tab.path !== contextMenuTab.value!.path && !isHomeTab(tab.path)
  )
  return otherTabs.length > 0
})

// 处理 Tab 右键菜单
const handleTabContextMenu = (event: MouseEvent, tab: TabItem) => {
  event.preventDefault()
  contextMenuTab.value = tab
  contextMenuVisible.value = true

  // 保存鼠标点击位置
  contextMenuPosition.value = {
    x: event.clientX,
    y: event.clientY
  }

  // 使用 nextTick 确保菜单位置正确
  nextTick(() => {
    if (contextMenuRef.value) {
      const dropdown = contextMenuRef.value
      // 手动触发下拉菜单显示
      dropdown.handleOpen()
    }
  })
}

// 处理容器右键菜单（阻止默认行为）
const handleContextMenu = (event: MouseEvent) => {
  event.preventDefault()
}

// 刷新当前标签页
const refreshCurrentTab = () => {
  if (!contextMenuTab.value) return

  const tabName = contextMenuTab.value.name

  // 从缓存中移除
  const index = cachedViews.value.indexOf(tabName)
  if (index > -1) {
    cachedViews.value.splice(index, 1)
  }

  // 触发刷新
  isRefreshing.value = false
  nextTick(() => {
    cachedViews.value.push(tabName)
    isRefreshing.value = true
  })

  ElMessage.success('页面已刷新')
}

// 关闭当前标签页
const closeCurrentTab = () => {
  if (!contextMenuTab.value) return
  if (isHomeTab(contextMenuTab.value.path)) {
    ElMessage.warning('首页不能关闭')
    return
  }
  handleTabRemove(getTabKey(contextMenuTab.value))
}

// 关闭左侧全部标签页
const closeLeftTabs = () => {
  if (!contextMenuTab.value) return

  const currentTabKey = getTabKey(contextMenuTab.value)
  const currentIndex = tabList.value.findIndex(
    tab => getTabKey(tab) === currentTabKey
  )

  // 保留首页和当前及右侧的标签页
  const homeTab = tabList.value.find(tab => isHomeTab(tab.path))
  const currentAndRightTabs = tabList.value.slice(currentIndex)

  tabList.value = homeTab
    ? [homeTab, ...currentAndRightTabs.filter(tab => !isHomeTab(tab.path))]
    : currentAndRightTabs

  // 更新缓存
  cachedViews.value = tabList.value.map(tab => tab.name)

  // 如果当前激活的 tab 被关闭了，切换到右键菜单的 tab
  const currentActiveTabKey = activeTab.value
  if (!tabList.value.find(tab => getTabKey(tab) === currentActiveTabKey)) {
    const newActiveTab = contextMenuTab.value
    activeTab.value = getTabKey(newActiveTab)
    router.push({ path: newActiveTab.path, query: newActiveTab.query || {} })
  }

  ElMessage.success('左侧标签页已关闭')
}

// 关闭右侧全部标签页
const closeRightTabs = () => {
  if (!contextMenuTab.value) return

  const currentTabKey = getTabKey(contextMenuTab.value)
  const currentIndex = tabList.value.findIndex(
    tab => getTabKey(tab) === currentTabKey
  )

  // 保留当前及左侧的标签页
  tabList.value = tabList.value.slice(0, currentIndex + 1)

  // 更新缓存
  cachedViews.value = tabList.value.map(tab => tab.name)

  ElMessage.success('右侧标签页已关闭')
}

// 关闭其它标签页
const closeOtherTabs = () => {
  if (!contextMenuTab.value) return

  const homeTab = tabList.value.find(tab => isHomeTab(tab.path))
  const currentTab = contextMenuTab.value

  // 如果当前标签页就是首页，只保留首页
  // 否则保留首页和当前标签页
  if (isHomeTab(currentTab.path)) {
    tabList.value = homeTab ? [homeTab] : [currentTab]
  } else {
    tabList.value = homeTab
      ? [homeTab, currentTab]
      : [currentTab]
  }

  // 更新缓存
  cachedViews.value = tabList.value.map(tab => tab.name)

  // 激活当前标签页
  activeTab.value = getTabKey(currentTab)
  router.push({ path: currentTab.path, query: currentTab.query || {} })

  ElMessage.success('其它标签页已关闭')
}

// 添加 Tab
const addTab = (tab: TabItem) => {
  // 使用 path + query 来区分同一个页面不同参数的情况
  const tabKey = getTabKey(tab)
  
  const exists = tabList.value.find(t => getTabKey(t) === tabKey)
  
  if (!exists) {
    tabList.value.push(tab)
    // 添加到缓存
    if (!cachedViews.value.includes(tab.name)) {
      cachedViews.value.push(tab.name)
    }
  }
  // 设置 activeTab 为完整的 tabKey（包含 query）
  activeTab.value = tabKey
}

// 移除 Tab
const handleTabRemove = (targetTabKey: string) => {
  // 解析出 path
  const targetPath = targetTabKey.split('?')[0] || ''
  
  // 首页不能关闭
  if (isHomeTab(targetPath!)) {
    ElMessage.warning('首页不能关闭')
    return
  }

  const tabs = tabList.value
  let newActiveTab = activeTab.value

  // 如果关闭的是当前激活的 tab，需要切换到其他 tab
  if (activeTab.value === targetTabKey) {
    const currentIndex = tabs.findIndex(tab => getTabKey(tab) === targetTabKey)
    if (currentIndex !== -1) {
      const nextTab = tabs[currentIndex + 1] || tabs[currentIndex - 1]
      if (nextTab) {
        newActiveTab = getTabKey(nextTab)
      }
    }
  }

  // 过滤掉关闭的 tab
  tabList.value = tabs.filter(tab => getTabKey(tab) !== targetTabKey)

  // 从缓存中移除
  const removedTab = tabs.find(tab => getTabKey(tab) === targetTabKey)
  if (removedTab) {
    const index = cachedViews.value.indexOf(removedTab.name)
    if (index > -1) {
      cachedViews.value.splice(index, 1)
    }
  }

  // 更新激活的 tab 并跳转
  activeTab.value = newActiveTab
  if (newActiveTab !== targetTabKey) {
    // 解析 newActiveTab 获取 path 和 query
    const newPath = newActiveTab.split('?')[0]
    const newQuery: Record<string, string> = {}
    const queryStr = newActiveTab.split('?')[1]
    if (queryStr) {
      new URLSearchParams(queryStr).forEach((value, key) => {
        newQuery[key] = value
      })
    }
    router.push({ path: newPath, query: newQuery })
  }

  // 如果关闭后没有 tab 了，重置为首页
  if (tabList.value.length === 0) {
    initHomeTab()
    router.push(HOME_PATH)
  }
}

// 点击 Tab
const handleTabClick = (tab: any) => {
  const tabName = tab.props.name
  // 解析出 path（可能是带 query 的字符串）
  const path = tabName.split('?')[0]
  
  // 查找对应的 tab 项，获取保存的 query 参数
  const tabItem = tabList.value.find(t => getTabKey(t) === tabName)
  const query = tabItem?.query || {}
  
  // 如果当前路由已经有 query 参数，需要比较
  const currentQuery = route.query || {}
  const queryChanged = JSON.stringify(query) !== JSON.stringify(currentQuery)
  
  if (path !== route.path || queryChanged) {
    router.push({ path, query })
  }
}

// 确保首页 Tab 存在
const ensureHomeTabExists = () => {
  const homeTabExists = tabList.value.find(t => t.path === HOME_PATH)
  if (!homeTabExists) {
    const homeTab: TabItem = {
      title: '首页',
      path: HOME_PATH,
      name: HOME_NAME,
      icon: 'HomeFilled',
      query: {}
    }
    tabList.value.unshift(homeTab)
    if (!cachedViews.value.includes(homeTab.name)) {
      cachedViews.value.push(homeTab.name)
    }
  }
}

// 根据路由添加 Tab（统一入口，菜单数据优先）
const addTabFromRoute = () => {
  const { path, meta, name, query } = route

  // 跳过根路径
  if (path === '/') {
    router.replace(HOME_PATH)
    return
  }

  // 确保首页 Tab 始终存在
  ensureHomeTabExists()

  // 优先使用菜单点击上下文（解决同一路径配置多个菜单名的问题）
  const menuItem = pendingMenuCtx.value || getMenuItemByPath(path)
  pendingMenuCtx.value = null

  // Tab属性：菜单优先，路由meta后备
  const tab: TabItem = {
    title: menuItem?.name || (meta?.title as string) || '未命名',
    path,
    name: (name as string) || path,
    icon: menuItem?.icon || (meta?.icon as string) || '',
    query: Object.fromEntries(
      Object.entries(query || {}).map(([k, v]) => [k, Array.isArray(v) ? v[0] || '' : v || ''])
    ) as Record<string, string>
  }

  addTab(tab)
}

// 切换左侧菜单折叠状态
const toggleCollapse = () => {
  isCollapse.value = !isCollapse.value
}

// 根据当前路由同步侧边栏激活项与展开项
const syncActiveMenusFromRoute = () => {
  activeMenu.value = getMenuItemByPath(route.path)?.code ?? ''
  activeOpeneds.value = getAncestorCodesByPath(route.path)
}

// 菜单选择事件
const handleMenuSelect = (index: string) => {
  activeMenu.value = index

  const menuItem = getMenuItemByCode(index)
  if (menuItem && menuItem.path) {
    let routePath = menuItem.path
    if (!routePath.startsWith('/')) {
      routePath = `/${routePath}`
    }
    pendingMenuCtx.value = menuItem
    router.push({ path: routePath })
  }
}

// 处理下拉菜单命令
const handleCommand = (command: string) => {
  switch (command) {
    case 'settings':
      ElMessage.info('系统设置功能开发中')
      break
    case 'logout':
      handleLogout()
      break
  }
}

// 退出登录
const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    // 统一清理登录态（token / userInfo / 权限 / tabs）
    clearAuthState()
    ElMessage.success('已退出登录')
    router.push('/login')
  }).catch(() => {
    // 取消退出
  })
}

// 监听路由变化
watch(
  () => route.path,
  () => {
    addTabFromRoute()
    syncActiveMenusFromRoute()
    // 路由变化时保存 tab 列表
    saveTabList()
  },
  { immediate: true }
)

// 菜单数据加载完成后同步激活项/展开项（覆盖直接 URL 访问场景）
watch(
  () => menuData.value,
  () => {
    syncActiveMenusFromRoute()
  }
)

// 监听菜单数据变化，更新已有 Tab 的名称（解决直接 URL 访问时 Tab 名称不一致问题）
watch(
  () => menuData.value,
  (newMenuData) => {
    if (!newMenuData || newMenuData.length === 0) return

    // 遍历 tabList，用菜单名称更新匹配的 tab
    for (const tab of tabList.value) {
      // 跳过首页
      if (tab.path === HOME_PATH) continue

      const menuItem = getMenuItemByPath(tab.path)
      if (menuItem) {
        // 更新 tab 名称和图标
        tab.title = menuItem.name
        if (menuItem.icon) {
          tab.icon = menuItem.icon
        }
      }
    }
  },
  { deep: false }
)

// 监听 tab 列表变化，保存到 localStorage
watch(
  [tabList, activeTab, cachedViews],
  () => {
    saveTabList()
  },
  { deep: true }
)

// 初始化
onMounted(() => {
  const userCode = getCurrentUserCode()

  if (userCode) {
    restoreTabList()
  } else {
    isTabsRestored.value = true
  }

  // 如果没有恢复的 tabs，初始化首页
  if (tabList.value.length === 0) {
    initHomeTab()
  }

  // 确保当前路由对应的 tab 存在（如果是非首页路由）
  if (route.path !== HOME_PATH && route.path !== '/') {
    addTabFromRoute()
  }

  checkMobile()
  window.addEventListener('resize', checkMobile)
})

// 清理事件监听
onUnmounted(() => {
  window.removeEventListener('resize', checkMobile)
})
</script>

<style scoped lang="scss">
@use '@/styles/variables.scss' as *;

// 主容器 - 确保占满全屏
.dashboard-layout-container {
  height: 100vh;
  width: 100vw;
  overflow: hidden;

  :deep(.el-container) {
    height: 100%;
  }

  :deep(.el-container.is-vertical),
  .outer-container {
    height: 100%;
    flex-direction: column;
  }

  .inner-container {
    height: calc(100% - #{$header-height});
    flex-direction: row;
  }
}

// 主内容区
.main-content {
  background: $main-bg;
  padding: 0;
  overflow: hidden;
  height: calc(100vh - #{$header-height});
  display: flex;
  flex-direction: column;
  transition: margin-left $transition-duration;
}

// Tabs 容器
.tabs-container {
  background: var(--el-color-white);
  border-bottom: 1px solid var(--el-border-color-light);
  padding: 8px 16px 0;
  flex-shrink: 0;

  :deep(.el-tabs__header) {
    margin: 0;
    border-bottom: none;
  }

  :deep(.el-tabs__nav) {
    border-radius: 4px 4px 0 0;
  }

  :deep(.el-tabs__item) {
    height: 36px;
    line-height: 36px;
    padding: 0 16px;
    font-size: 13px;
    border-radius: 4px 4px 0 0;

    &.is-active {
      background: $main-bg;
      border-bottom-color: $main-bg;
    }

    // 首页标签页不显示关闭按钮
    &.is-closable .el-icon-close {
      display: inline-flex;
    }

    .tab-label {
      display: flex;
      align-items: center;
      gap: 6px;
      user-select: none;
      cursor: pointer;
    }

    .tab-icon {
      font-size: 14px;
    }
  }

  // 右键菜单样式
  :deep(.tab-context-menu) {
    .el-dropdown-menu__item {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 8px 16px;
      font-size: 13px;

      .el-icon {
        font-size: 14px;
      }

      &.is-disabled {
        color: var(--el-text-color-placeholder);
        cursor: not-allowed;
      }

      &:not(.is-disabled):hover {
        color: var(--el-color-primary);
        background-color: var(--el-color-primary-light-9);
      }
    }

    .el-dropdown-menu__item--divided {
      margin: 6px 0;
      border-top: 1px solid var(--el-border-color-lighter);
    }
  }

  // 隐藏右键菜单触发元素
  .el-dropdown {
    position: fixed;
    visibility: hidden;
    pointer-events: none;
  }
}

// 页面容器
.page-container {
  flex: 1;
  padding: clamp(12px, 1.5vw, 24px);
  overflow-y: auto;
  overflow-x: hidden;
  background: $main-bg;
  min-height: 0; // 重要：确保 flex 子项可以正确收缩并显示滚动条
}

// 移动端侧边栏遮罩层
.mobile-sidebar-overlay {
  position: fixed;
  top: $header-height;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0);
  visibility: hidden;
  z-index: 999;
  transition: all 0.3s ease;

  &.is-visible {
    background: rgba(0, 0, 0, 0.5);
    visibility: visible;

    .mobile-sidebar-wrapper {
      transform: translateX(0);
    }
  }

  .mobile-sidebar-wrapper {
    width: 260px;
    height: 100%;
    background: $menu-bg;
    transform: translateX(-100%);
    transition: transform 0.3s ease;
    box-shadow: 2px 0 8px rgba(0, 0, 0, 0.15);

    :deep(.dashboard-aside) {
      width: 100% !important;
      height: 100%;

      .collapse-btn {
        display: none;
      }
    }
  }
}

// 移动端主内容区适配
.main-content {
  &.is-mobile {
    height: calc(100vh - #{$header-height});
    width: 100%;
    margin-left: 0;
  }
}
</style>
