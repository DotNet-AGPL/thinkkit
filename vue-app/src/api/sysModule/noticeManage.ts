import { get, post, put, del } from '@/utils/request'
import type {
  NoticeManageVO,
  NoticeManageDTO,
  NoticeQueryParams
} from '@/types/sysModule/noticeManage'

/** 分页查询系统公告 */
export function getNoticePage(params: NoticeQueryParams) {
  return get<{ records: NoticeManageVO.PageVO[]; total: number }>('/notice/manage/page', { params })
}

/** 按编码获取详情 */
export function getNoticeByCode(code: string) {
  return get<NoticeManageVO.DetailVO>(`/notice/manage/code/${code}`)
}

/** 创建 */
export function createNotice(data: NoticeManageDTO.SaveDTO) {
  return post<NoticeManageVO.DetailVO>('/notice/manage', data)
}

/** 更新（按编码） */
export function updateNotice(code: string, data: NoticeManageDTO.SaveDTO) {
  return put<NoticeManageVO.DetailVO>(`/notice/manage/code/${code}`, data)
}

/** 切换状态 */
export function toggleNoticeStatus(code: string, status: boolean) {
  return put('/notice/manage/code/' + code + '/status', null, { params: { status } })
}

/** 删除（软删除，按编码） */
export function deleteNotice(code: string) {
  return del(`/notice/manage/code/${code}`)
}
