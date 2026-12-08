export default [
  {
    path: 'ai',
    name: 'AiLayout',
    redirect: 'ai/AiAssistant',
    meta: { title: '智能中心', icon: 'MagicStick', requiresAuth: true },
    children: [
      {
        path: 'AiAssistant',
        name: 'AiAssistant',
        component: () => import('@/views/ai/AiAssistant.vue'),
        meta: { title: '智能助手', icon: 'ChatDotRound', requiresAuth: true }
      },
      {
        path: 'AiOps',
        name: 'AiOps',
        component: () => import('@/views/ai/AiOps.vue'),
        meta: { title: 'AI 运维', icon: 'Monitor', requiresAuth: true }
      },
      {
        path: 'AiProvider',
        name: 'AiProvider',
        component: () => import('@/views/ai/AiProvider.vue'),
        meta: { title: 'AI 模型配置', icon: 'Key', requiresAuth: true }
      }
    ]
  }
]
