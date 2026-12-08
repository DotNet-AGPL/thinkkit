/** AI 运维 - 视图对象 */
export namespace AiOpsVO {
  /** 对话记录 */
  export interface LogVO {
    id: number
    userCode?: string
    question?: string
    status?: string
    errorCode?: string
    model?: string
    /** 模型通道编码 */
    providerCode?: string
    sessionId?: string
    promptTokens?: number
    completionTokens?: number
    cachedTokens?: number
    durationMs: number
    firstTokenMs?: number
    createTime: string
  }

  /** 记录详情 */
  export interface LogDetailVO {
    log: LogVO
    answer?: string
    toolCalls?: string
  }

  /** 错误码计数 */
  export interface ErrorCodeCountVO {
    code: string
    count: number
  }

  /** 调用统计 */
  export interface LogStatsVO {
    total: number
    ok: number
    error: number
    timeout: number
    maxCalls: number
    canceled: number
    avgDurationMs: number
    avgFirstTokenMs: number
    p50DurationMs: number
    p95DurationMs: number
    cacheRate: number
    errorCodes: ErrorCodeCountVO[]
  }

  /** AI 工具（聚合） */
  export interface ToolVO {
    name: string
    summary: string
    description: string
  }

  /** 查询条件 */
  export interface LogQuery {
    page: number
    size: number
    userCode?: string
    status?: string
    errorCode?: string
    keyword?: string
    from?: string
    to?: string
  }
}
