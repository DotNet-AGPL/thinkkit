export default [
  {
    path: 'LoginHistoryManage',
    name: 'LoginHistoryManage',
    component: () => import('@/views/sysModule/audit/LoginHistoryManage.vue'),
    meta: { title: '登录日志', icon: 'Clock', requiresAuth: true }
  },
  {
    path: 'OperationLogManage',
    name: 'OperationLogManage',
    component: () => import('@/views/sysModule/audit/OperationLogManage.vue'),
    meta: { title: '操作记录查询', icon: 'Document', requiresAuth: true }
  }
]