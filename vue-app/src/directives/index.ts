import type { App } from 'vue'
import { authDirective, authAllDirective, authDisableDirective } from './auth'

/**
 * 注册全局指令
 */
export function setupDirectives(app: App) {
  // 注册 v-auth 指令
  app.directive('auth', authDirective)
  
  // 注册 v-auth-all 指令
  app.directive('auth-all', authAllDirective)
  
  // 注册 v-auth-disable 指令
  app.directive('auth-disable', authDisableDirective)
}

// 导出指令
export { authDirective, authAllDirective, authDisableDirective }
