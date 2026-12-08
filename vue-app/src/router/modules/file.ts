export default [
  {
    path: 'file',
    name: 'FileLayout',
    redirect: 'file/BusinessFileManage',
    meta: { title: '文件管理', icon: 'Folder', requiresAuth: true, skipMenuCheck: true },
    children: [
      {
        path: 'BusinessFileManage',
        name: 'BusinessFileManage',
        component: () => import('@/views/file/BusinessFileManage.vue'),
        meta: { title: '业务文件', icon: 'Document', requiresAuth: true, skipMenuCheck: true }
      },
      {
        path: 'PersonalFileManage',
        name: 'PersonalFileManage',
        component: () => import('@/views/file/PersonalFileManage.vue'),
        meta: { title: '个人文件', icon: 'FolderOpened', requiresAuth: true, skipMenuCheck: true }
      }
    ]
  }
]
