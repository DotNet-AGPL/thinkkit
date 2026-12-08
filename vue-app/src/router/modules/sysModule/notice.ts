export default [
  {
    path: 'NoticeManage',
    name: 'NoticeManage',
    component: () => import('@/views/sysModule/notice/NoticeManage.vue'),
    meta: { title: '系统公告', icon: 'Bell', requiresAuth: true }
  }
]
