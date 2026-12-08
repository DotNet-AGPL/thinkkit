export default [
  {
    path: 'EntityMetaManage',
    name: 'EntityMetaManage',
    component: () => import('@/views/sysModule/config/EntityMetaManage.vue'),
    meta: { title: '实体元数据', icon: 'Document', requiresAuth: true }
  },
  {
    path: 'OperationConfigManage',
    name: 'OperationConfigManage',
    component: () => import('@/views/sysModule/config/OperationConfigManage.vue'),
    meta: { title: '操作记录配置', icon: 'Lock', requiresAuth: true }
  }
]
