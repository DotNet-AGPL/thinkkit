export default [
  {
    path: 'MenuManage',
    name: 'MenuManage',
    component: () => import('@/views/sysModule/menu/MenuManage.vue'),
    meta: { title: '菜单管理', icon: 'Menu', requiresAuth: true }
  }
]