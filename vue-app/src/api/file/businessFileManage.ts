import { get, post, put, del } from '@/utils/request'
import type {
  BusinessFileManageVO,
  BusinessFileManageDTO,
  BusinessFileQueryParams
} from '@/types/file/businessFileManage'

/** 分页查询业务文件 */
export function getBusinessFilePage(params: BusinessFileQueryParams) {
  return get<{ records: BusinessFileManageVO.PageVO[]; total: number }>('/business-file/manage/page', { params })
}

/** 按编码获取详情 */
export function getBusinessFileByCode(code: string) {
  return get<BusinessFileManageVO.DetailVO>(`/business-file/manage/code/${code}`)
}

/** 创建 */
export function createBusinessFile(data: BusinessFileManageDTO.SaveDTO) {
  return post<BusinessFileManageVO.DetailVO>('/business-file/manage', data)
}

/** 更新（按编码） */
export function updateBusinessFile(code: string, data: BusinessFileManageDTO.SaveDTO) {
  return put<BusinessFileManageVO.DetailVO>(`/business-file/manage/code/${code}`, data)
}

/** 删除（软删除，按编码） */
export function deleteBusinessFile(code: string) {
  return del(`/business-file/manage/code/${code}`)
}
