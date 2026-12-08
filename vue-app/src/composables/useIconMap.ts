import type { Component } from 'vue'
import { h } from 'vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { Document } from '@element-plus/icons-vue'

// 动态创建图标映射表，包含所有 Element Plus 图标
const iconMap: Record<string, Component> = {}

// 遍历所有 Element Plus 图标并添加到映射表
Object.keys(ElementPlusIconsVue).forEach((key) => {
  if (key !== 'default') {
    iconMap[key] = ElementPlusIconsVue[key as keyof typeof ElementPlusIconsVue] as Component
  }
})

/**
 * 判断是否为图片 URL（支持 http/https 和 base64 格式）
 * @param iconValue - 图标值
 * @returns 是否为图片 URL
 */
export const isImageUrl = (iconValue: string | undefined): boolean => {
  if (!iconValue) return false
  // 支持 http/https URL 和 base64 图片格式
  return iconValue.startsWith('http://') ||
         iconValue.startsWith('https://') ||
         iconValue.startsWith('data:image/')
}

/**
 * 创建图片图标组件
 * @param imageUrl - 图片 URL 或 base64 字符串
 * @returns 图片组件
 */
export const createImageIconComponent = (imageUrl: string): Component => {
  return {
    name: 'ImageIcon',
    render() {
      return h('img', {
        src: imageUrl,
        class: 'menu-icon-image',
        style: {
          width: '18px',
          height: '18px',
          objectFit: 'contain',
          display: 'inline-block',
          verticalAlign: 'middle'
        }
      })
    }
  }
}

/**
 * 获取图标组件
 * @param iconName - 图标名称或图片 URL
 * @returns 对应的组件或默认 Document 组件
 */
export const getIconComponent = (iconName: string): Component => {
  // 如果是图片 URL，返回图片组件
  if (isImageUrl(iconName)) {
    return createImageIconComponent(iconName)
  }
  return iconMap[iconName] || Document
}

/**
 * 图标映射组合式函数
 */
export function useIconMap() {
  return {
    getIconComponent,
    iconMap,
    isImageUrl,
    createImageIconComponent
  }
}
