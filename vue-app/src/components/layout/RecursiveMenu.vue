<template>
  <template v-for="menu in menus" :key="menu.code">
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
        <span class="menu-title">{{ menu.name }}</span>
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
        <span class="menu-title">{{ menu.name }}</span>
      </template>
    </el-menu-item>
  </template>
</template>

<script setup lang="ts">
import { Document } from '@element-plus/icons-vue'
import type { MenuManageVo } from '@/types/sysModule/menu'
import { useIconMap } from '@/composables/useIconMap'

interface Props {
  menus: MenuManageVo.Nav[]
}

const props = defineProps<Props>()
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
</script>

<style scoped lang="scss">
@use '@/styles/variables.scss' as *;

// 修复第3级及以下菜单的样式
:deep(.el-menu-item) {
  color: $menu-text;

  &:hover {
    color: $menu-text;
    background: $menu-hover !important;
  }

  &.is-active {
    color: $menu-active-text;
    background: $menu-active-bg !important;
    box-shadow: inset 3px 0 0 $primary-color;

    // 确保激活状态下的文字颜色统一
    .menu-title {
      color: $menu-active-text;
    }
  }

  // 确保菜单文字颜色
  .menu-title {
    color: inherit;
  }
}

// 修复图标大小和样式
:deep(.el-icon) {
  width: 18px !important;
  height: 18px !important;
  font-size: 18px !important;
  flex-shrink: 0;
  color: inherit;

  svg {
    width: 18px !important;
    height: 18px !important;
  }
}

// 菜单图片图标样式
:deep(.menu-icon-image) {
  width: 18px;
  height: 18px;
  object-fit: contain;
  margin-right: 5px;
  flex-shrink: 0;
}

// 修复第3级菜单项的内边距和高度
:deep(.el-sub-menu .el-menu-item) {
  height: 40px;
  line-height: 40px;
  font-size: 14px;
  padding-left: 50px !important;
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

// 修复第3级子菜单标题样式
:deep(.el-sub-menu .el-sub-menu__title) {
  height: 40px;
  line-height: 40px;
  font-size: 14px;
  color: $menu-text;

  &:hover {
    color: $menu-text;
    background: $menu-hover !important;
  }

  // 子菜单展开时的标题样式
  .menu-title {
    color: inherit;
  }
}

// 确保子菜单文字颜色继承正确
:deep(.el-sub-menu) {
  .menu-title {
    color: inherit;
  }
}
</style>
