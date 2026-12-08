import { createRouter, createWebHistory } from 'vue-router'
import { usePermissionStore } from '@/stores/permission'
import { appConfig } from '@/config'

import loginRoutes from './modules/login'
import sysRoutes from './modules/sysModule'
import fileRoutes from './modules/file'
import aiRoutes from './modules/ai'

const routes = [
  ...loginRoutes,
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/403.vue'),
    meta: { title: '无权限' }
  },
  {
    path: '/',
    component: () => import('@/components/layout/DashboardLayout.vue'),
    meta: { requiresAuth: true },
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页', icon: 'HomeFilled', requiresAuth: true }
      },
      ...sysRoutes,
      ...fileRoutes,
      ...aiRoutes,
      {
        path: ':pathMatch(.*)*',
        name: 'DashboardNotFound',
        component: () => import('@/views/404.vue'),
        meta: { title: '页面不存在', requiresAuth: true }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/404.vue')
  }
]

const router = createRouter({
  history: createWebHistory(appConfig.appBase),
  routes
})

router.beforeEach(async (to, _from, next) => {
  const token = localStorage.getItem('token')
  
  if (to.meta.requiresAuth && !token) {
    next('/login')
    return
  }
  
  if (to.meta.requiresAuth && token) {
    const permissionStore = usePermissionStore()
    
    // 提前判断是否为超级管理员
    const userInfoStr = localStorage.getItem('userInfo')
    if (userInfoStr) {
      const userInfo = JSON.parse(userInfoStr)
      permissionStore.isSuperAdmin = userInfo.isAdmin
    }
    
    if (!permissionStore.isLoaded) {
      await permissionStore.loadPermissions()
    }

    // 非超级管理员校验权限
    if (!permissionStore.isSuperAdmin && !permissionStore.hasMenuPath(to.path)) {
      if (to.path !== '/home' && !to.meta.skipMenuCheck) {
        next('/403')
        return
      }
    }
  }
  
  next()
})

export default router