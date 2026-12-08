/** AI 模型通道 - 视图对象 */
export namespace AiProviderVO {
  /** 通道（配置 + 运行态） */
  export interface ProviderVO {
    code: string
    name?: string
    sessionHeader?: string
    baseUrl?: string
    model?: string
    apiKey?: string
    maxConcurrency: number
    hitRate: number
    maxOutputTokens?: number
    cooldownSeconds?: number
    extraHeaders?: string
    enabled: boolean
    remark?: string
    createTime: string
    /** 运行态：当前在途 */
    inflight: number
    /** 运行态：OK / COOLING / INVALID / DISABLED */
    status: string
    coolingUntil?: string
    lastUsedTime?: string
    lastError?: string
  }

  /** 连通性测试结果 */
  export interface TestVO {
    ok: boolean
    durationMs: number
    error?: string
  }

  /** 新增 / 编辑 */
  export interface SaveDTO {
    name?: string
    sessionHeader?: string
    baseUrl?: string
    model?: string
    apiKey?: string
    maxConcurrency: number
    hitRate: number
    maxOutputTokens?: number
    cooldownSeconds?: number
    extraHeaders?: string
    enabled: boolean
    remark?: string
  }
}
