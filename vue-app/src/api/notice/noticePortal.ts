import { get } from '@/utils/request'
import type { PortalNotice } from '@/types/notice/noticePortal'

export type { PortalNotice } from '@/types/notice/noticePortal'

/** 分页结果 */
export interface PortalNoticePageResult {
  records: PortalNotice[]
  total: number
  size: number
  current: number
}

/**
 * 获取门户公告列表（首页展示，最新 N 条）
 *
 * @param limit 最大返回条数
 */
export function getPublishedNotices(limit = 8): Promise<PortalNotice[]> {
  return get<PortalNotice[]>('/notice/published', { params: { limit } })
}

/** 分页查询参数 */
export interface PortalNoticePageParams {
  page: number
  size: number
  keyword?: string
  noticeType?: string
  startDate?: string
  endDate?: string
}

/**
 * 分页获取门户公告列表
 *
 * @param params 分页 + 筛选参数
 */
export function getPublishedNoticesPage(params: PortalNoticePageParams): Promise<PortalNoticePageResult> {
  return get<PortalNoticePageResult>('/notice/published/page', { params })
}
