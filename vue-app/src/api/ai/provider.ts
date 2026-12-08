import { get, post, put } from '@/utils/request'
import type { AiProviderVO } from '@/types/ai/provider'

/** 通道列表（含运行态） */
export function listProviders() {
  return get<AiProviderVO.ProviderVO[]>('/ai/providers', { silent: true, timeout: 30000 })
}

/** 新增通道（返回编码） */
export function createProvider(data: AiProviderVO.SaveDTO) {
  return post<string>('/ai/providers', data, { silent: true, timeout: 30000 })
}

/** 编辑通道 */
export function updateProvider(code: string, data: AiProviderVO.SaveDTO) {
  return put<void>(`/ai/providers/${encodeURIComponent(code)}`, data, { silent: true, timeout: 30000 })
}

/** 启用 / 停用 */
export function toggleProvider(code: string, enabled: boolean) {
  return put<void>(
    `/ai/providers/${encodeURIComponent(code)}/enabled`,
    { enabled },
    { silent: true, timeout: 30000 }
  )
}

/** 连通性测试 */
export function testProvider(code: string) {
  return post<AiProviderVO.TestVO>(
    `/ai/providers/${encodeURIComponent(code)}/test`,
    {},
    { silent: true, timeout: 40000 }
  )
}

/** 手动刷新缓存 */
export function reloadProviders() {
  return post<void>('/ai/providers/reload', {}, { silent: true, timeout: 30000 })
}
