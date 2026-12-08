import { del, get, post, put } from '@/utils/request'
import { appConfig } from '@/config'
import type { PageResult } from '@/types/sysModule/common'
import type { AiChatDTO, AiChatVO } from '@/types/ai/assistant'

/** 提问（AI 多轮工具调用耗时可达数十秒，单独放宽超时，不跟随全局 10s） */
export function askAssistant(data: AiChatDTO.ChatDTO) {
  return post<AiChatVO.AnswerVO>('/ai/chat', data, { silent: true, timeout: 180000 })
}

/** 停止生成：显式通知服务端（同步 Servlet 无法可靠感知客户端断开） */
export function cancelAssistant(sessionId?: string) {
  return post<void>('/ai/chat/cancel', { sessionId }, { silent: true, timeout: 10000 })
}

/** 历史会话列表（仅当前用户，支持关键词与分页） */
export function listSessions(params?: { page?: number; size?: number; keyword?: string }) {
  return get<PageResult<AiChatVO.SessionVO>>('/ai/chat/sessions', {
    params,
    silent: true,
    timeout: 30000
  })
}

/** 置顶 / 取消置顶会话 */
export function pinSession(sessionId: string, pinned: boolean) {
  return put<void>(
    `/ai/chat/sessions/${encodeURIComponent(sessionId)}/pin`,
    { pinned },
    { silent: true, timeout: 30000 }
  )
}

/** 历史会话消息 */
export function getSessionMessages(sessionId: string) {
  return get<AiChatVO.SessionMessageVO[]>(
    `/ai/chat/sessions/${encodeURIComponent(sessionId)}`,
    { silent: true, timeout: 30000 }
  )
}

/** 重命名会话（空标题 = 恢复默认首问标题） */
export function renameSession(sessionId: string, title: string) {
  return put<void>(
    `/ai/chat/sessions/${encodeURIComponent(sessionId)}/title`,
    { title },
    { silent: true, timeout: 30000 }
  )
}

/** 删除（归档）会话 */
export function deleteSession(sessionId: string) {
  return del<void>(
    `/ai/chat/sessions/${encodeURIComponent(sessionId)}`,
    { silent: true, timeout: 30000 }
  )
}

/** 流式事件 */
export interface StreamEvent {
  type: 'session' | 'queued' | 'step' | 'delta' | 'done' | 'error'
  /** session / done：会话标识 */
  sessionId?: string
  /** step：工具名 */
  name?: string
  /** step：工具参数 */
  arguments?: string
  /** delta：文本增量 */
  text?: string
  /** done：最终回答（已剥离 DSML） */
  answer?: string
  /** done：本次提问耗时（毫秒） */
  durationMs?: number
  /** done：工具调用明细 */
  toolCalls?: AiChatVO.ToolCallVO[]
  /** error：消息与错误码 */
  message?: string
  code?: string
}

/**
 * 流式提问（SSE）。
 * <para>用 fetch + ReadableStream 而非 axios：axios 不适合逐块读取响应体。</para>
 */
export async function askAssistantStream(
  data: AiChatDTO.ChatDTO,
  onEvent: (event: StreamEvent) => void,
  signal?: AbortSignal
): Promise<void> {
  const token = sessionStorage.getItem('token') || localStorage.getItem('token')
  const response = await fetch(`${appConfig.apiBase}/ai/chat/stream`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: JSON.stringify(data),
    signal
  })

  if (!response.ok || !response.body) {
    const message = response.status === 401 ? '登录已失效，请重新登录' : `请求失败（${response.status}）`
    throw new Error(message)
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  const dispatch = (chunk: string) => {
    for (const line of chunk.split('\n')) {
      if (!line.startsWith('data:')) continue
      const json = line.slice(5).trim()
      if (!json) continue
      onEvent(JSON.parse(json) as StreamEvent)
    }
  }

  while (true) {
    const { value, done } = await reader.read()
    if (done) break

    buffer += decoder.decode(value, { stream: true })

    let index = buffer.indexOf('\n\n')
    while (index >= 0) {
      dispatch(buffer.slice(0, index))
      buffer = buffer.slice(index + 2)
      index = buffer.indexOf('\n\n')
    }
  }

  if (buffer.trim()) dispatch(buffer)
}
