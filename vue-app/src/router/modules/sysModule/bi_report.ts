export default [
  {
    path: 'BiReportManage',
    name: 'BiReportManage',
    component: () => import('@/views/sysModule/bi_report/BiReportManage.vue'),
    meta: { title: 'BI报表配置', icon: 'DataAnalysis', requiresAuth: true }
  },
  {
    path: 'BiReportView',
    name: 'BiReportView',
    component: () => import('@/views/sysModule/bi_report/BiReportView.vue'),
    meta: { title: 'BI报表查看', icon: 'DataAnalysis', requiresAuth: true }
  }
]