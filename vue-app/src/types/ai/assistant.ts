/** AI 助手 - DTO */
export interface AiChatDTO {}

export namespace AiChatDTO {
  /** 历史对话轮次 */
  export interface HistoryTurnDTO {
    role: 'user' | 'assistant'
    content: string
  }

  /** 提问 */
  export interface ChatDTO {
    question?: string
    /** 会话标识（为空表示新会话，由服务端生成） */
    sessionId?: string
    /** 历史对话（无会话标识时兜底；服务端会裁剪并做角色白名单校验） */
    history?: HistoryTurnDTO[]
  }
}

/** AI 助手 - 视图对象 */
export interface AiChatVO {}

export namespace AiChatVO {
  /** 回答 */
  export interface AnswerVO {
    answer: string
    canContinue: boolean
    sessionId?: string
    /** 本次提问耗时（毫秒） */
    durationMs?: number
    toolCalls?: ToolCallVO[]
  }

  /** 工具调用 */
  export interface ToolCallVO {
    name: string
    arguments?: string
  }

  /** 历史会话概要 */
  export interface SessionVO {
    sessionId: string
    firstQuestion?: string
    /** 自定义标题（为空时回落到首问） */
    title?: string
    /** 是否置顶 */
    pinned?: boolean
    lastTime: string
    turns: number
    promptTokens: number
    cachedTokens: number
    status?: string
  }

  /** 历史会话消息 */
  export interface SessionMessageVO {
    role: 'user' | 'assistant'
    content: string
    time: string
    /** 本次提问耗时（毫秒） */
    durationMs?: number
  }
}
