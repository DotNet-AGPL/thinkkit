import { get, del } from '@/utils/request'
import { buildApiUrl } from '@/utils/url'
import type { SysFileVo, FileQueryParams, PageResult } from '@/types/sysModule/file'

export function getFilePage(params: FileQueryParams): Promise<PageResult<SysFileVo>> {
  return get<PageResult<SysFileVo>>('/sysFile/page', { params })
}

export function getFileDetail(code: string): Promise<SysFileVo> {
  return get<SysFileVo>(`/sysFile/code/${code}`)
}

export function downloadFileByCode(code: string): string {
  return buildApiUrl(`/sysFile/download/${code}`)
}

export function previewFile(code: string): Promise<string> {
  return get<string>(`/sysFile/code/${code}/preview`)
}

export function deleteFile(code: string): Promise<void> {
  return del<void>(`/sysFile/delete/${code}`)
}

export function batchDeleteFiles(codes: string[]): Promise<void> {
  return del<void>('/sysFile/batch', { data: codes })
}
