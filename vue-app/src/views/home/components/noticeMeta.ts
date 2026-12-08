import type { NoticeType } from '@/types/notice/noticePortal'

/** 公告类型元数据（标签文案 + 标签颜色） */
export const TYPE_META: Record<NoticeType, { label: string; tag: 'primary' | 'info' | 'warning' | 'danger' }> = {
  NOTICE: { label: '通知', tag: 'primary' },
  ANNOUNCEMENT: { label: '公告', tag: 'info' },
  MAINTENANCE: { label: '维护', tag: 'warning' },
  URGENT: { label: '紧急', tag: 'danger' }
}

/** 获取公告类型元数据 */
export const typeMeta = (type: NoticeType) => TYPE_META[type] ?? TYPE_META.NOTICE

/** 格式化公告时间（截断到分钟） */
export const formatNoticeTime = (value?: string) => {
  if (!value) return '-'
  return value.length > 16 ? value.slice(0, 16) : value
}
