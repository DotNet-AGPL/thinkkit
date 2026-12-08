import { get } from '@/utils/request'
import { appConfig } from '@/config'
import type { PageResult } from '@/types/sysModule/common'
import type { AiOpsVO } from '@/types/ai/ops'

/** 对话记录分页 */
export function getLogs(params: AiOpsVO.LogQuery) {
  return get<PageResult<AiOpsVO.LogVO>>('/ai/logs', { params, silent: true, timeout: 30000 })
}

/** 记录详情 */
export function getLogDetail(id: number) {
  return get<AiOpsVO.LogDetailVO>(`/ai/logs/${id}`, { silent: true, timeout: 30000 })
}

/** 近 N 天调用统计 */
export function getLogStats(days = 7) {
  return get<AiOpsVO.LogStatsVO>('/ai/logs/stats', { params: { days }, silent: true, timeout: 30000 })
}

/** AI 工具（聚合）清单 */
export function getTools() {
  return get<AiOpsVO.ToolVO[]>('/ai/tools', { silent: true, timeout: 30000 })
}

/** 导出 CSV（按当前筛选，浏览器直接下载） */
export async function exportLogs(params: Omit<AiOpsVO.LogQuery, 'page' | 'size'>) {
  const token = sessionStorage.getItem('token') || localStorage.getItem('token')
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') search.append(key, String(value))
  })

  const response = await fetch(`${appConfig.apiBase}/ai/logs/export?${search.toString()}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {}
  })

  if (!response.ok) throw new Error(`导出失败（${response.status}）`)

  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `ai-chat-${new Date().toISOString().slice(0, 19).replace(/[:T]/g, '')}.csv`
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}
