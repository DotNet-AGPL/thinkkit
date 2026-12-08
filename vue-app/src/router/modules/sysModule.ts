import menuRoutes from './sysModule/menu'
import auditRoutes from './sysModule/audit'
import systemRoutes from './sysModule/system'
import configRoutes from './sysModule/config'
import biReportRoutes from './sysModule/bi_report'
import monitorRoutes from './sysModule/monitor'
import noticeRoutes from './sysModule/notice'
import testRoutes from './sysModule/test'

export default [
  {
    path: 'sys',
    meta: { title: '系统管理', icon: 'Setting', requiresAuth: true },
    children: [
      ...menuRoutes,
      ...auditRoutes,
      ...systemRoutes,
      ...configRoutes,
      ...biReportRoutes,
      ...monitorRoutes,
      ...noticeRoutes,
      ...testRoutes
    ]
  }
]
