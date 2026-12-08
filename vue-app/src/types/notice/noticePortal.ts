/**
 * 门户公告类型定义
 *
 * 与后端门户接口（NoticePortalVo）保持对齐，
 * Phase 1 使用静态数据，后续接入真实接口时类型不变。
 */

/** 公告类型 */
export type NoticeType = 'NOTICE' | 'ANNOUNCEMENT' | 'MAINTENANCE' | 'URGENT'

/** 公告级别 */
export type NoticeLevel = 'NORMAL' | 'IMPORTANT'

/** 门户公告项 */
export interface PortalNotice {
  /** 主键ID */
  id: number
  /** 标题 */
  title: string
  /** 正文 */
  content: string
  /** 公告类型 */
  noticeType: NoticeType
  /** 公告级别 */
  level: NoticeLevel
  /** 是否置顶 */
  isTop: boolean
  /** 发布时间 */
  publishTime: string
}
