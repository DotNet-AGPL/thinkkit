<template>
  <el-aside
    :width="isCollapse ? '64px' : '220px'"
    class="dashboard-aside"
    :class="{ 'is-collapse': isCollapse }"
  >
    <!-- 菜单搜索 -->
    <div v-if="!isCollapse" class="menu-search">
      <div ref="searchInputRef" class="search-input-wrapper">
        <el-icon class="search-icon"><Search /></el-icon>
        <input
          v-model="searchKeyword"
          type="text"
          class="search-input"
          placeholder="搜索菜单..."
          @focus="handleSearchFocus"
          @blur="handleSearchBlur"
        />
        <el-icon v-if="searchKeyword" class="clear-icon" @click="clearSearch"><CircleClose /></el-icon>
      </div>
      <!-- 搜索结果下拉 -->
      <div
        v-show="isSearchFocused && filteredMenus.length > 0"
        ref="searchResultsRef"
        class="search-results"
        :style="searchResultsStyle"
      >
        <div
          v-for="item in filteredMenus"
          :key="item.code"
          class="search-result-item"
          @click="handleSearchSelect(item)"
        >
          <div class="result-icon-wrapper">
            <el-icon v-if="item.icon"><component :is="getIconComponent(item.icon)" /></el-icon>
            <el-icon v-else><Document /></el-icon>
          </div>
          <div class="result-content">
            <span class="result-name">{{ item.name }}</span>
            <span class="result-path">{{ item.pathText }}</span>
          </div>
          <el-icon class="result-arrow"><ArrowRight /></el-icon>
        </div>
      </div>
      <!-- 无搜索结果提示 -->
      <div
        v-show="isSearchFocused && searchKeyword && filteredMenus.length === 0"
        ref="searchEmptyRef"
        class="search-results empty"
        :style="searchResultsStyle"
      >
        <el-icon class="empty-icon"><Search /></el-icon>
        <span class="no-result">未找到匹配的菜单</span>
      </div>
    </div>
    <!-- 多级菜单 -->
    <el-menu
      ref="menuRef"
      :default-active="activeMenu"
      :default-openeds="activeOpeneds"
      :collapse="isCollapse"
      :collapse-transition="false"
      class="dashboard-menu"
      @select="handleMenuSelect"
    >
      <template v-for="menu in menuData" :key="menu.code">
        <!-- 有子菜单的情况 -->
        <el-sub-menu v-if="menu.children && menu.children.length > 0" :index="menu.code">
          <template #title>
            <el-icon v-if="!isImageUrl(menu.icon)">
              <component :is="getMenuIcon(menu.icon)" />
            </el-icon>
            <img
              v-else
              :src="menu.icon"
              class="menu-icon-image"
              alt=""
            />
            <span>{{ menu.name }}</span>
          </template>
          <!-- 递归渲染子菜单 -->
          <RecursiveMenu :menus="menu.children" />
        </el-sub-menu>
        <!-- 无子菜单的情况 -->
        <el-menu-item v-else :index="menu.code">
          <el-icon v-if="!isImageUrl(menu.icon)">
            <component :is="getMenuIcon(menu.icon)" />
          </el-icon>
          <img
            v-else
            :src="menu.icon"
            class="menu-icon-image"
            alt=""
          />
          <template #title>
            <span>{{ menu.name }}</span>
          </template>
        </el-menu-item>
      </template>
    </el-menu>
    <!-- 折叠按钮 - 非移动端显示 -->
    <div v-if="!isMobile" class="collapse-btn" @click="toggleCollapse">
      <el-icon>
        <Fold v-if="!isCollapse" />
        <Expand v-else />
      </el-icon>
      <span v-if="!isCollapse" class="collapse-text">收起菜单</span>
    </div>
  </el-aside>
</template>

<script setup lang="ts">
import { ref, computed, nextTick, watch } from 'vue'
import { Fold, Expand, Search, Document, CircleClose, ArrowRight } from '@element-plus/icons-vue'
import type { MenuManageVo } from '@/types/sysModule/menu'
import { useIconMap } from '@/composables/useIconMap'
import RecursiveMenu from './RecursiveMenu.vue'

const props = defineProps<{
  activeMenu: string
  activeOpeneds: string[]
  isCollapse: boolean
  isMobile?: boolean
  menuData: MenuManageVo.Nav[]
}>()

const emit = defineEmits<{
  (e: 'toggleCollapse'): void
  (e: 'menuSelect', index: string): void
}>()

// 菜单实例：用于自动展开激活项父级
const menuRef = ref()

const syncOpenedMenus = () => {
  nextTick(() => {
    props.activeOpeneds?.forEach(code => menuRef.value?.open?.(code))
  })
}

watch(
  [() => props.activeOpeneds, () => props.menuData],
  syncOpenedMenus,
  { immediate: true }
)

const { getIconComponent, isImageUrl } = useIconMap()

/**
 * 获取菜单图标组件，如果没有配置则返回默认图标
 * @param iconName - 图标名称
 * @returns 对应的组件或默认 Document 组件
 */
const getMenuIcon = (iconName?: string) => {
  if (iconName) {
    return getIconComponent(iconName)
  }
  return Document
}

// 搜索相关
const searchKeyword = ref('')
const isSearchFocused = ref(false)
const searchInputRef = ref<HTMLElement | null>(null)

// 搜索结果下拉框位置样式
const searchResultsStyle = ref({
  top: '0px',
  left: '0px'
})

// 计算并更新下拉框位置
const updateSearchResultsPosition = () => {
  nextTick(() => {
    if (searchInputRef.value) {
      const rect = searchInputRef.value.getBoundingClientRect()
      searchResultsStyle.value = {
        top: `${rect.bottom + 8}px`,
        left: `${rect.left}px`
      }
    }
  })
}

// 处理搜索框聚焦
const handleSearchFocus = () => {
  isSearchFocused.value = true
  updateSearchResultsPosition()
}

// 扁平化菜单数据用于搜索
interface SearchMenuItem extends MenuManageVo.Nav {
  pathText: string
}

const flattenMenus = (menus: MenuManageVo.Nav[], parentPath = ''): SearchMenuItem[] => {
  const result: SearchMenuItem[] = []
  menus.forEach(menu => {
    const currentPath = parentPath ? `${parentPath} / ${menu.name}` : menu.name
    if (menu.children && menu.children.length > 0) {
      result.push(...flattenMenus(menu.children, currentPath))
    } else {
      result.push({ ...menu, pathText: currentPath })
    }
  })
  return result
}

// 搜索过滤后的菜单 - 始终搜索完整的 menuData
const filteredMenus = computed(() => {
  if (!searchKeyword.value.trim()) return []
  const allMenus = flattenMenus(props.menuData ?? [])
  const keyword = searchKeyword.value.toLowerCase()
  return allMenus.filter(menu =>
    menu.name.toLowerCase().includes(keyword) ||
    menu.pathText.toLowerCase().includes(keyword)
  ).slice(0, 10) // 最多显示10条结果
})

const toggleCollapse = () => {
  emit('toggleCollapse')
}

const handleMenuSelect = (index: string) => {
  emit('menuSelect', index)
}

// 处理搜索结果选择
const handleSearchSelect = (item: SearchMenuItem) => {
  emit('menuSelect', item.code)
  searchKeyword.value = ''
  isSearchFocused.value = false
}

// 清除搜索
const clearSearch = () => {
  searchKeyword.value = ''
  isSearchFocused.value = false
}

// 处理搜索框失焦（延迟关闭下拉框，以便点击结果）
const handleSearchBlur = () => {
  setTimeout(() => {
    isSearchFocused.value = false
  }, 200)
}
</script>

<style scoped lang="scss">
@use '@/styles/variables.scss' as *;

@mixin flex-center {
  display: flex;
  align-items: center;
}

// 侧边栏
.dashboard-aside {
  background: $menu-bg;
  border-right: 1px solid $menu-border;
  transition: width $transition-duration;
  display: flex;
  flex-direction: column;
  overflow: hidden;

  &.is-collapse {
    .collapse-btn {
      justify-content: center;
      padding: 0;
    }
  }

  :deep(.el-menu-item),
  :deep(.el-sub-menu__title) {
    color: $menu-text;
  }

  :deep(.el-sub-menu.is-active > .el-sub-menu__title) {
    color: $menu-active-text;
  }

  :deep(.el-menu) {
    background-color: $menu-bg;
    border-right: none;
    flex: 1;
    overflow-y: auto;
    overflow-x: hidden;

    &::-webkit-scrollbar {
      width: 4px;
    }

    &::-webkit-scrollbar-thumb {
      background: rgba(0, 0, 0, 0.12);
      border-radius: 2px;
    }
  }

  :deep(.el-sub-menu__title) {
    &:hover {
      background: $menu-hover !important;
    }
  }

  :deep(.el-menu-item) {
    &:hover {
      background: $menu-hover !important;
    }

    &.is-active {
      color: $menu-active-text !important;
      background: $menu-active-bg !important;
      box-shadow: inset 3px 0 0 $primary-color;
    }
  }

  // 修复第3级菜单样式
  :deep(.el-sub-menu .el-sub-menu) {
    .el-menu-item {
      color: $menu-text;

      &:hover {
        color: $menu-text;
        background: $menu-hover !important;
      }

      &.is-active {
        color: $menu-active-text;
        background: $menu-active-bg !important;
        box-shadow: inset 3px 0 0 $primary-color;
      }
    }
  }

  // 移动端一级菜单图标颜色统一
  :deep(.el-sub-menu__title) {
    .el-icon {
      color: $menu-text;
    }
  }

  // 移动端一级菜单（无子菜单）图标颜色统一
  :deep(.el-menu-item) {
    .el-icon {
      color: $menu-text;
    }
  }

  // 修复第3级菜单图标大小
  :deep(.el-menu-item .el-icon),
  :deep(.el-sub-menu__title .el-icon) {
    width: 18px;
    height: 18px;
    font-size: 18px;
    flex-shrink: 0;
  }

  // 菜单图片图标样式
  :deep(.el-menu-item .menu-icon-image),
  :deep(.el-sub-menu__title .menu-icon-image) {
    width: 18px;
    height: 18px;
    object-fit: contain;
    margin-right: 5px;
    flex-shrink: 0;
  }

  // 确保第3级菜单项正确显示
  :deep(.el-sub-menu .el-menu-item) {
    height: 40px;
    line-height: 40px;
    font-size: 14px;
  }
}

// 菜单搜索
.menu-search {
  position: relative;
  padding: 16px;
  background: $menu-bg;
  border-bottom: 1px solid $menu-border;

  .search-input-wrapper {
    position: relative;
    display: flex;
    align-items: center;
    background: $menu-input-bg;
    border-radius: 8px;
    border: 1px solid $menu-input-border;
    transition: all 0.3s ease;
    padding: 0 12px;
    height: 40px;

    &:hover {
      border-color: $menu-input-border;
    }

    &:focus-within {
      border-color: $primary-color;
      box-shadow: 0 0 0 3px rgba($primary-color, 0.12);
      background: $menu-bg;
    }

    .search-icon {
      font-size: 16px;
      color: $menu-muted;
      margin-right: 10px;
      flex-shrink: 0;
    }

    .search-input {
      flex: 1;
      border: none;
      outline: none;
      background: transparent;
      color: $menu-text;
      font-size: 14px;
      height: 100%;

      &::placeholder {
        color: $menu-muted;
      }
    }

    .clear-icon {
      font-size: 14px;
      color: $menu-muted;
      cursor: pointer;
      margin-left: 8px;
      flex-shrink: 0;
      transition: color 0.2s;

      &:hover {
        color: $menu-text;
      }
    }
  }
}

// 搜索结果下拉
.search-results {
  position: fixed;
  top: auto;
  left: auto;
  width: 280px;
  max-height: 320px;
  overflow-y: auto;
  background: var(--el-color-white);
  border-radius: 8px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
  z-index: 100;
  padding: 8px 0;

  &.empty {
    padding: 24px 12px;
    text-align: center;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;

    .empty-icon {
      font-size: 32px;
      color: var(--el-text-color-placeholder);
    }
  }

  .no-result {
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }
}

.search-result-item {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  cursor: pointer;
  transition: all 0.2s ease;
  margin: 0 8px;
  border-radius: 6px;

  &:hover {
    background: var(--el-fill-color-light);

    .result-arrow {
      color: $primary-color;
      transform: translateX(2px);
    }
  }

  .result-icon-wrapper {
    width: 32px;
    height: 32px;
    border-radius: 6px;
    background: $brand-gradient;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-right: 12px;
    flex-shrink: 0;

    .el-icon {
      font-size: 16px;
      color: var(--el-color-white);
    }
  }

  .result-content {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .result-name {
    font-size: 14px;
    color: var(--el-text-color-primary);
    font-weight: 500;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .result-path {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .result-arrow {
    font-size: 14px;
    color: var(--el-text-color-placeholder);
    margin-left: 8px;
    flex-shrink: 0;
    transition: all 0.2s ease;
  }
}

// 折叠按钮
.collapse-btn {
  @include flex-center;
  justify-content: center;
  padding: 0 16px;
  height: 48px;
  background: $menu-hover;
  cursor: pointer;
  color: $menu-text;
  transition: all $transition-duration;
  border-top: 1px solid $menu-border;
  flex-shrink: 0;

  &:hover {
    color: $primary-color;
    background: $menu-hover;
  }

  .el-icon {
    font-size: 16px;
    margin-right: 8px;
  }

  .collapse-text {
    font-size: 13px;
  }
}
</style>
