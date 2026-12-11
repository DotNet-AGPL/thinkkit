export default [
  {
    path: 'DataManage',
    name: 'DataManage',
    component: () => import('@/views/sysModule/data/DataManage.vue'),
    meta: { title: '数据管理', icon: 'Coin', requiresAuth: true }
  },
  {
    path: 'DepartmentManage',
    name: 'DepartmentManage',
    component: () => import('@/views/sysModule/system/DepartmentManage.vue'),
    meta: { title: '部门管理', icon: 'OfficeBuilding', requiresAuth: true }
  },
  {
    path: 'PermissionManage',
    name: 'PermissionManage',
    component: () => import('@/views/sysModule/system/PermissionManage.vue'),
    meta: { title: '权限管理', icon: 'Lock', requiresAuth: true }
  },
  {
    path: 'SysUserManagement',
    name: 'SysUserManagement',
    component: () => import('@/views/sysModule/system/SysUserManagement.vue'),
    meta: { title: '用户管理', icon: 'UserFilled', requiresAuth: true }
  }
]