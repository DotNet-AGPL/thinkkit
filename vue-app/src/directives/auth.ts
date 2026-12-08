import type { Directive, DirectiveBinding } from 'vue'
import { usePermissionStore } from '@/stores/permission'

/**
 * v-auth 指令
 * 根据元素的 authId 属性或指令值判断是否显示该元素
 * 
 * 使用方式：
 * 1. 基于元素的 authId 属性：
 *    <el-button v-auth authId="2847391856274816">按钮</el-button>
 * 
 * 2. 直接传递权限值：
 *    <el-button v-auth="'2847391856274816'">按钮</el-button>
 * 
 * 3. 传递权限数组（拥有任一权限即可显示）：
 *    <el-button v-auth="['2847391856274816', '2847391856274817']">按钮</el-button>
 */
export const authDirective: Directive = {
  mounted(el: HTMLElement, binding: DirectiveBinding) {
    checkPermission(el, binding)
  },
  
  updated(el: HTMLElement, binding: DirectiveBinding) {
    checkPermission(el, binding)
  }
}

/**
 * 检查权限并处理元素显示状态
 */
function checkPermission(el: HTMLElement, binding: DirectiveBinding) {
  const permissionStore = usePermissionStore()
  
  // 获取权限标识
  let authIds: (string | number)[] = []
  
  // 优先使用指令绑定的值
  if (binding.value !== undefined) {
    if (Array.isArray(binding.value)) {
      authIds = binding.value
    } else {
      authIds = [binding.value]
    }
  } else {
    // 从元素的 authId 属性获取
    const authId = el.getAttribute('authId')
    if (authId) {
      authIds = [authId]
    }
  }
  
  // 如果没有指定权限标识，默认显示
  if (authIds.length === 0) {
    console.warn('v-auth 指令未指定权限标识，元素将默认显示')
    return
  }
  
  // 检查权限（拥有任一权限即可显示）
  const hasPermission = permissionStore.hasAnyPermission(authIds)
  
  if (!hasPermission) {
    // 移除元素
    el.parentNode?.removeChild(el)
  }
}

/**
 * v-auth-all 指令
 * 需要拥有所有权限才能显示
 * 
 * 使用方式：
 *    <el-button v-auth-all="['2847391856274816', '2847391856274817']">按钮</el-button>
 */
export const authAllDirective: Directive = {
  mounted(el: HTMLElement, binding: DirectiveBinding) {
    checkAllPermission(el, binding)
  },
  
  updated(el: HTMLElement, binding: DirectiveBinding) {
    checkAllPermission(el, binding)
  }
}

/**
 * 检查是否拥有所有权限
 */
function checkAllPermission(el: HTMLElement, binding: DirectiveBinding) {
  const permissionStore = usePermissionStore()
  
  // 获取权限标识数组
  let authIds: (string | number)[] = []
  
  if (Array.isArray(binding.value)) {
    authIds = binding.value
  } else if (binding.value !== undefined) {
    authIds = [binding.value]
  } else {
    // 从元素的 authId 属性获取
    const authId = el.getAttribute('authId')
    if (authId) {
      authIds = [authId]
    }
  }
  
  if (authIds.length === 0) {
    return
  }
  
  const hasAllPermission = permissionStore.hasAllPermissions(authIds)
  
  if (!hasAllPermission) {
    el.parentNode?.removeChild(el)
  }
}

/**
 * v-auth-disable 指令
 * 没有权限时禁用元素而不是移除
 * 
 * 使用方式：
 *    <el-button v-auth-disable authId="2847391856274816">按钮</el-button>
 */
export const authDisableDirective: Directive = {
  mounted(el: HTMLElement, binding: DirectiveBinding) {
    checkAndDisable(el, binding)
  },
  
  updated(el: HTMLElement, binding: DirectiveBinding) {
    checkAndDisable(el, binding)
  }
}

/**
 * 检查权限并禁用元素
 */
function checkAndDisable(el: HTMLElement, binding: DirectiveBinding) {
  const permissionStore = usePermissionStore()
  
  let authIds: (string | number)[] = []
  
  if (binding.value !== undefined) {
    if (Array.isArray(binding.value)) {
      authIds = binding.value
    } else {
      authIds = [binding.value]
    }
  } else {
    const authId = el.getAttribute('authId')
    if (authId) {
      authIds = [authId]
    }
  }
  
  if (authIds.length === 0) {
    return
  }
  
  const hasPermission = permissionStore.hasAnyPermission(authIds)
  
  if (!hasPermission) {
    // 禁用元素
    el.setAttribute('disabled', 'true')
    el.classList.add('is-disabled')
    el.style.pointerEvents = 'none'
    el.style.opacity = '0.5'
    el.style.cursor = 'not-allowed'
    
    // 对于 Element Plus 按钮，添加 disabled 类
    if (el.classList.contains('el-button')) {
      el.classList.add('is-disabled')
    }
  } else {
    // 恢复元素
    el.removeAttribute('disabled')
    el.classList.remove('is-disabled')
    el.style.pointerEvents = ''
    el.style.opacity = ''
    el.style.cursor = ''
  }
}

// 导出所有指令
export default {
  auth: authDirective,
  authAll: authAllDirective,
  authDisable: authDisableDirective
}
