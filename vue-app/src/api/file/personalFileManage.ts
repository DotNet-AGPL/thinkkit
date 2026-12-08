import { get, post, put, del } from '@/utils/request'
import type {
  PersonalFileManageVO,
  PersonalFileManageDTO,
  PersonalFileQueryParams
} from '@/types/file/personalFileManage'

/** 分页查询个人文件 */
export function getPersonalFilePage(params: PersonalFileQueryParams) {
  return get<{ records: PersonalFileManageVO.PageVO[]; total: number }>('/personal-file/manage/page', { params })
}

/** 按编码获取详情 */
export function getPersonalFileByCode(code: string) {
  return get<PersonalFileManageVO.DetailVO>(`/personal-file/manage/code/${code}`)
}

/** 创建 */
export function createPersonalFile(data: PersonalFileManageDTO.SaveDTO) {
  return post<PersonalFileManageVO.DetailVO>('/personal-file/manage', data)
}

/** 更新（按编码） */
export function updatePersonalFile(code: string, data: PersonalFileManageDTO.SaveDTO) {
  return put<PersonalFileManageVO.DetailVO>(`/personal-file/manage/code/${code}`, data)
}

/** 删除（软删除，按编码） */
export function deletePersonalFile(code: string) {
  return del(`/personal-file/manage/code/${code}`)
}
