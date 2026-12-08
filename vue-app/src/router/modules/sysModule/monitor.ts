export default [
  {
    path: 'OnlineUserManage',
    name: 'OnlineUserManage',
    component: () => import('@/views/sysModule/monitor/OnlineUserManage.vue'),
    meta: { title: '在线用户', icon: 'User', requiresAuth: true }
  }
]