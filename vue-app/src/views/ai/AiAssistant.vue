<template>
  <div class="ai-page">
    <header class="ai-header">
      <div class="header-left">
        <el-icon class="header-icon"><ChatDotRound /></el-icon>
        <span class="page-title">智能助手</span>
        <span class="page-desc">用自然语言查询用户、权限、审计、公告等系统数据</span>
      </div>
      <div class="header-right">
        <el-button class="history-toggle" @click="toggleSessions">
          <el-icon>
            <Expand v-if="sessionsCollapsed" />
            <Fold v-else />
          </el-icon>
          <span class="toggle-text">{{ sessionsCollapsed ? '展开历史' : '收起历史' }}</span>
        </el-button>
        <el-button :disabled="loading" @click="resetChat">
          <el-icon><RefreshRight /></el-icon>新对话
        </el-button>
      </div>
    </header>

    <div class="ai-main">
      <aside class="ai-sessions" :class="{ collapsed: sessionsCollapsed }">
        <div class="sessions-title">
          <span>历史会话</span>
          <el-button link class="collapse-btn" @click="toggleSessions">
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
        </div>
        <div class="sessions-search">
          <el-input
            v-model="sessionKeyword"
            placeholder="搜索会话"
            clearable
            size="small"
            @input="onSessionSearch"
          />
        </div>
        <div class="session-list">
          <div
            v-for="item in sessions"
            :key="item.sessionId"
            class="session"
            :class="{ active: item.sessionId === sessionId }"
            @click="openSession(item.sessionId)"
          >
            <div class="session-main">
              <div class="session-title">
                <el-icon v-if="item.pinned" class="pin-mark"><StarFilled /></el-icon>
                {{ sessionLabel(item) }}
              </div>
              <div class="session-meta">{{ formatTime(item.lastTime) }} · {{ item.turns }} 条</div>
            </div>
            <div class="session-actions" @click.stop>
              <el-button link size="small" :title="item.pinned ? '取消置顶' : '置顶'" @click="togglePin(item)">
                <el-icon><Star v-if="!item.pinned" /><StarFilled v-else /></el-icon>
              </el-button>
              <el-button link size="small" title="重命名" @click="rename(item)">
                <el-icon><Edit /></el-icon>
              </el-button>
              <el-button link size="small" title="删除" @click="remove(item)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </div>
          </div>
          <div v-if="sessions.length === 0" class="sessions-empty">暂无历史会话</div>
          <el-button
            v-if="sessions.length < sessionTotal"
            link
            class="load-more"
            @click="loadMoreSessions"
          >
            加载更多（{{ sessions.length }}/{{ sessionTotal }}）
          </el-button>
        </div>
      </aside>

      <section class="ai-body">
        <div v-if="messages.length === 0" class="ai-empty">
          <el-icon class="empty-icon"><ChatLineRound /></el-icon>
          <p class="empty-title">可以这样问</p>
          <div class="examples">
            <div v-for="item in examples" :key="item" class="example" @click="askExample(item)">
              {{ item }}
            </div>
          </div>
        </div>

        <div v-else class="messages">
          <div
            v-for="(message, index) in messages"
            :key="index"
            class="message"
            :class="message.role"
          >
            <div class="bubble">
              <div v-if="message.steps?.length" class="thinking">
                <el-icon class="is-loading"><Loading /></el-icon>{{ message.steps[message.steps.length - 1] }}
              </div>

              <div v-if="message.role === 'user'" class="plain">{{ message.content }}</div>
              <div v-else-if="message.streaming" class="plain">{{ message.content }}</div>
              <div v-else class="md" v-html="renderMarkdown(message.content)"></div>

              <div v-if="message.toolCalls?.length" class="tool-calls">
                <el-collapse>
                  <el-collapse-item :title="`工具调用 ${message.toolCalls.length} 次`">
                    <div
                      v-for="(call, callIndex) in message.toolCalls"
                      :key="callIndex"
                      class="tool-call"
                    >
                      <div class="tool-name">{{ call.name }}</div>
                      <pre v-if="call.arguments" class="tool-args">{{ call.arguments }}</pre>
                    </div>
                  </el-collapse-item>
                </el-collapse>
              </div>

              <div v-if="message.role === 'assistant' && !message.streaming && message.content" class="bubble-meta">
                <span class="meta-text">{{ formatDuration(message.durationMs) }}</span>
                <div class="meta-actions">
                  <el-button link size="small" @click="copyAnswer(message.content)">复制</el-button>
                  <el-button v-if="index === messages.length - 1" link size="small" @click="regenerate">重新生成</el-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>
    </div>

    <footer class="ai-input">
      <el-input
        v-model="question"
        type="textarea"
        :rows="3"
        resize="none"
        maxlength="2000"
        placeholder="输入问题，Enter 发送，Shift+Enter 换行"
        :disabled="loading"
        @keydown.enter.exact.prevent="send"
      />
      <div class="input-actions">
        <span class="hint">{{ question.length }} / 2000</span>
        <el-button v-if="loading" @click="stop">停止</el-button>
        <el-button type="primary" :loading="loading" :disabled="!canSend" @click="send">发送</el-button>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, computed, nextTick, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotRound, ChatLineRound, Loading, RefreshRight, Expand, Fold, ArrowLeft, Edit, Delete, Star, StarFilled } from '@element-plus/icons-vue'
import { askAssistantStream, cancelAssistant, deleteSession, getSessionMessages, listSessions, pinSession, renameSession } from '@/api/ai/assistant'
import type { AiChatVO } from '@/types/ai/assistant'
import { renderMarkdown } from '@/utils/markdown'

interface ToolCall {
  name: string
  arguments?: string
}

interface Message {
  role: 'user' | 'assistant'
  content: string
  toolCalls?: ToolCall[]
  /** 流式过程中的进度提示（工具步骤） */
  steps?: string[]
  /** 是否仍在流式输出 */
  streaming?: boolean
  /** 本次提问耗时（毫秒） */
  durationMs?: number
}

const SESSION_KEY = 'ai_session_id'
const COLLAPSE_KEY = 'ai_sessions_collapsed'

const examples = [
  '现在系统里一共有多少个用户？',
  '最近 7 天有多少条操作日志？',
  '按状态统计一下用户数量',
  '有哪些紧急或置顶的公告？',
  '当前有哪些用户在线？'
]

const ERROR_TEXT: Record<string, string> = {
  REPEAT_LIMIT: '该数据已查询多次，请换个条件再问',
  UNKNOWN_FILTER: '过滤字段不存在，请换个字段试试',
  UNKNOWN_AGGREGATE: '没找到对应的数据类别',
  NEEDS_FILTERS: '查询历史版本需要带上过滤条件',
  INVALID_ARGUMENTS: '参数格式不正确，请换个问法',
  QUERY_FAILED: '查询执行失败，请稍后重试',
  TIMEOUT: '响应超时，请重试',
  '504': '响应超时，请重试',
  '502': 'AI 服务暂时不可用'
}

const messages = ref<Message[]>([])
const sessions = ref<AiChatVO.SessionVO[]>([])
const sessionTotal = ref(0)
const sessionPage = ref(1)
const sessionSize = 20
const sessionKeyword = ref('')
const question = ref('')
const loading = ref(false)
const sessionId = ref('')
const sessionsCollapsed = ref(false)
const streamingMessage = ref<Message | null>(null)
let abortController: AbortController | null = null
let titleRefreshTimer: ReturnType<typeof setTimeout> | null = null

const toggleSessions = () => {
  sessionsCollapsed.value = !sessionsCollapsed.value
  localStorage.setItem(COLLAPSE_KEY, sessionsCollapsed.value ? '1' : '0')
}

const canSend = computed(() => !loading.value && question.value.trim().length > 0)

const scrollToBottom = async () => {
  await nextTick()
  const el = document.querySelector('.ai-body')
  if (el) el.scrollTop = el.scrollHeight
}

const persistSession = (value: string) => {
  sessionId.value = value
  if (value) sessionStorage.setItem(SESSION_KEY, value)
  else sessionStorage.removeItem(SESSION_KEY)
}

const sessionLabel = (item: AiChatVO.SessionVO) =>
  item.title || item.firstQuestion || '（未命名会话）'

/** 重命名会话（留空恢复默认首问标题） */
const rename = async (item: AiChatVO.SessionVO) => {
  try {
    const { value } = await ElMessageBox.prompt('输入会话名称（留空恢复默认）', '重命名会话', {
      inputValue: item.title ?? '',
      inputPlaceholder: item.firstQuestion ?? '会话名称',
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputValidator: (input: string) => (input ?? '').length <= 40 || '最多 40 个字'
    })

    await renameSession(item.sessionId, (value ?? '').trim())
    await refreshSessions()
  } catch {
    // 取消输入
  }
}

/** 删除（归档）会话：对话记录保留 */
const remove = async (item: AiChatVO.SessionVO) => {
  try {
    await ElMessageBox.confirm(
      `删除会话「${sessionLabel(item)}」？对话记录仍会保留，仅从列表隐藏。`,
      '删除会话',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }

  await deleteSession(item.sessionId)
  if (item.sessionId === sessionId.value) resetChat()
  await refreshSessions()
}

const refreshSessions = async (reset = true) => {
  if (reset) sessionPage.value = 1

  try {
    const result = await listSessions({
      page: sessionPage.value,
      size: sessionSize,
      keyword: sessionKeyword.value.trim() || undefined
    })
    sessions.value = reset ? result.records : [...sessions.value, ...result.records]
    sessionTotal.value = result.total
  } catch {
    if (reset) {
      sessions.value = []
      sessionTotal.value = 0
    }
  }
}

let searchTimer: ReturnType<typeof setTimeout> | null = null

/** 搜索防抖 300ms */
const onSessionSearch = () => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => void refreshSessions(true), 300)
}

const loadMoreSessions = async () => {
  sessionPage.value += 1
  await refreshSessions(false)
}

/** 置顶 / 取消置顶 */
const togglePin = async (item: AiChatVO.SessionVO) => {
  try {
    await pinSession(item.sessionId, !item.pinned)
    await refreshSessions(true)
  } catch {
    ElMessage.warning('操作失败')
  }
}

/** 轮询会话列表，直到目标会话出现标题（自动标题为后台生成，可能较慢） */
const scheduleTitlePolling = (targetSessionId: string) => {
  if (titleRefreshTimer) clearTimeout(titleRefreshTimer)
  if (!targetSessionId) return

  let attempts = 0
  const tick = async () => {
    attempts++
    await refreshSessions(true)
    const target = sessions.value.find((item) => item.sessionId === targetSessionId)
    if (target?.title || attempts >= 10) return
    titleRefreshTimer = setTimeout(tick, 3000)
  }

  titleRefreshTimer = setTimeout(tick, 3000)
}

const send = async () => {
  const text = question.value.trim()
  if (!text || loading.value) return

  // 无会话时用最近消息兜底（服务端只做兜底，已有会话以库中记录为准）
  const history = messages.value
    .filter((item) => item.content.trim().length > 0)
    .slice(-6)
    .map((item) => ({ role: item.role, content: item.content.slice(0, 800) }))

  messages.value.push({ role: 'user', content: text })
  question.value = ''
  loading.value = true

  const assistant = reactive<Message>({ role: 'assistant', content: '', steps: [], streaming: true })
  messages.value.push(assistant)
  streamingMessage.value = assistant
  await scrollToBottom()

  abortController = new AbortController()
  let failed = ''
  let completed = false

  try {
    await askAssistantStream(
      { question: text, sessionId: sessionId.value || undefined, history },
      (event) => {
        if (event.type === 'session' && event.sessionId) {
          persistSession(event.sessionId)
        } else if (event.type === 'queued') {
          // 通道池满：服务端在排队，先给用户一个明确反馈
          assistant.steps = ['通道繁忙，正在排队等待…']
          void scrollToBottom()
        } else if (event.type === 'step') {
          const steps = (assistant.steps ?? []).filter((item) => !item.startsWith('通道繁忙'))
          assistant.steps = [...steps, `正在查询：${event.name}…`]
          void scrollToBottom()
        } else if (event.type === 'delta' && event.text) {
          assistant.content += event.text
          void scrollToBottom()
        } else if (event.type === 'done') {
          assistant.content = event.answer ?? assistant.content
          assistant.toolCalls = event.toolCalls ?? undefined
          assistant.durationMs = event.durationMs
          assistant.steps = []
          assistant.streaming = false
          if (event.sessionId) persistSession(event.sessionId)
          completed = true
          void scrollToBottom()
          void refreshSessions()
          // 自动标题由后台生成（可能 10s+），轮询刷新直到标题出现（最多 ~30s）
          scheduleTitlePolling(sessionId.value)
        } else if (event.type === 'error') {
          failed = ERROR_TEXT[event.code ?? ''] ?? event.message ?? '请求失败'
          completed = true
          // 必须在这里收尾：否则气泡一直停在“思考中”，错误只在右上角闪一下
          assistant.steps = []
          assistant.streaming = false
          if (!assistant.content) assistant.content = `请求失败：${failed}`
        }
      },
      abortController.signal
    )
  } catch (error) {
    const name = (error as Error)?.name
    if (name === 'AbortError') failed = '已停止生成'
    else failed = error instanceof Error ? error.message : '请求失败'
  } finally {
    if (!completed) {
      assistant.steps = []
      assistant.streaming = false
      if (!assistant.content) assistant.content = failed ? `请求失败：${failed}` : '（未返回内容）'
    }
    if (failed) ElMessage.warning(failed)
    loading.value = false
    streamingMessage.value = null
    abortController = null
    // 中止/超时也会在服务端落一条记录（可能新建会话），刷新列表以免遗漏
    if (!completed) void refreshSessions()
    await scrollToBottom()
  }
}

const stop = () => {
  // 同步 Servlet 无法可靠感知断开，先显式通知服务端停止
  if (sessionId.value) void cancelAssistant(sessionId.value)
  abortController?.abort()
}

const copyAnswer = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制')
  } catch {
    ElMessage.warning('复制失败，请手动选择')
  }
}

const regenerate = () => {
  if (loading.value) return
  const index = messages.value.map((item) => item.role).lastIndexOf('user')
  if (index < 0) return

  const target = messages.value[index]
  if (!target) return

  question.value = target.content
  messages.value = messages.value.slice(0, index)
  void send()
}

const openSession = async (id: string) => {
  if (loading.value) return
  const rows = await getSessionMessages(id)
  persistSession(id)
  messages.value = rows.map((row) => ({
    role: row.role,
    content: row.content,
    streaming: false,
    durationMs: row.durationMs
  }))
  // 窄屏下选中会话后自动收起，让出对话空间
  if (window.innerWidth < 1200) sessionsCollapsed.value = true
  await scrollToBottom()
}

const askExample = (text: string) => {
  question.value = text
  void send()
}

const resetChat = () => {
  abortController?.abort()
  messages.value = []
  question.value = ''
  persistSession('')
}

const formatTime = (value: string) => {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return `${date.getMonth() + 1}/${date.getDate()} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

/** 耗时展示：<60s 显示一位小数的秒，否则显示分秒 */
const formatDuration = (ms?: number) => {
  if (!ms || ms < 0) return ''
  if (ms < 60000) return `耗时 ${(ms / 1000).toFixed(1)} 秒`
  const minutes = Math.floor(ms / 60000)
  const seconds = Math.round((ms % 60000) / 1000)
  return `耗时 ${minutes} 分 ${seconds} 秒`
}

onMounted(() => {
  const stored = sessionStorage.getItem(SESSION_KEY)
  if (stored) sessionId.value = stored

  // 折叠状态：记住上次选择；首次进入按窗口宽度决定
  const collapsed = localStorage.getItem(COLLAPSE_KEY)
  sessionsCollapsed.value = collapsed === null ? window.innerWidth < 1200 : collapsed === '1'

  void refreshSessions()
})

onUnmounted(() => {
  abortController?.abort()
  if (titleRefreshTimer) clearTimeout(titleRefreshTimer)
  if (searchTimer) clearTimeout(searchTimer)
})
</script>

<style lang="scss" scoped>
.ai-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ai-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 20px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color);
  border-radius: 8px;

  .header-left {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }

  .history-toggle {
    .toggle-text {
      margin-left: 4px;
    }
  }

  .header-icon {
    font-size: 22px;
    color: var(--el-color-primary);
  }

  .page-title {
    font-size: 18px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .page-desc {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }
}

.ai-main {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 0;
}

.ai-sessions {
  width: 230px;
  margin-right: 12px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color);
  border-radius: 8px;
  overflow: hidden;
  transition: width 0.2s ease, margin-right 0.2s ease, opacity 0.2s ease;

  &.collapsed {
    width: 0;
    margin-right: 0;
    border-width: 0;
    opacity: 0;
  }

  .sessions-title {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 10px 10px 10px 14px;
    font-size: 13px;
    font-weight: 600;
    color: var(--el-text-color-secondary);
    border-bottom: 1px solid var(--el-border-color-lighter);
  }

  .collapse-btn {
    padding: 2px 4px;
    color: var(--el-text-color-secondary);
  }

  .sessions-search {
    padding: 8px 10px;
    border-bottom: 1px solid var(--el-border-color-lighter);
  }

  .session-title {
    display: flex;
    align-items: center;
    gap: 4px;
  }

  .pin-mark {
    flex-shrink: 0;
    color: var(--el-color-warning);
  }

  .load-more {
    display: block;
    width: 100%;
    margin-top: 6px;
    font-size: 12px;
  }

  .session-list {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    padding: 6px;
  }

  .session {
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 8px 10px;
    border-radius: 6px;
    cursor: pointer;
    transition: background 0.2s ease;

    &:hover {
      background: var(--el-fill-color-light);

      .session-actions {
        display: flex;
      }
    }

    &.active {
      background: var(--el-color-primary-light-9);
    }

    .session-main {
      flex: 1;
      min-width: 0;
    }

    .session-title {
      font-size: 13px;
      color: var(--el-text-color-primary);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .session-meta {
      margin-top: 2px;
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }

    .session-actions {
      display: none;
      align-items: center;
      flex-shrink: 0;
    }
  }

  .sessions-empty {
    padding: 12px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    text-align: center;
  }
}

.ai-body {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  padding: 20px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color);
  border-radius: 8px;
}

.ai-empty {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;

  .empty-icon {
    font-size: 44px;
    color: var(--el-text-color-placeholder);
  }

  .empty-title {
    margin: 0;
    font-size: 14px;
    color: var(--el-text-color-secondary);
  }

  .examples {
    display: flex;
    flex-direction: column;
    gap: 8px;
    width: min(520px, 100%);
  }

  .example {
    padding: 10px 14px;
    font-size: 13px;
    color: var(--el-text-color-regular);
    background: var(--el-fill-color-light);
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 6px;
    cursor: pointer;
    transition: background 0.2s ease;

    &:hover {
      background: var(--el-fill-color);
      border-color: var(--el-color-primary-light-5);
    }
  }
}

.messages {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.message {
  display: flex;

  &.user {
    justify-content: flex-end;

    .bubble {
      background: var(--el-color-primary);
      color: var(--el-color-white);
      border-top-right-radius: 2px;
    }
  }

  &.assistant {
    justify-content: flex-start;

    .bubble {
      background: var(--el-fill-color-light);
      color: var(--el-text-color-primary);
      border-top-left-radius: 2px;
    }
  }

  .bubble {
    max-width: 78%;
    padding: 10px 14px;
    font-size: 14px;
    line-height: 1.6;
    border-radius: 8px;
  }

  .plain {
    white-space: pre-wrap;
    word-break: break-word;
  }

  .md {
    word-break: break-word;

    :deep(p) {
      margin: 0 0 8px;
    }

    :deep(p:last-child) {
      margin-bottom: 0;
    }

    :deep(table) {
      border-collapse: collapse;
      margin: 8px 0;
      font-size: 13px;
    }

    :deep(th),
    :deep(td) {
      border: 1px solid var(--el-border-color);
      padding: 4px 8px;
      text-align: left;
    }

    :deep(th) {
      background: var(--el-fill-color);
      font-weight: 600;
    }

    :deep(code) {
      padding: 1px 4px;
      font-size: 12px;
      background: var(--el-fill-color);
      border-radius: 3px;
    }

    :deep(pre) {
      padding: 8px;
      overflow-x: auto;
      background: var(--el-fill-color);
      border-radius: 4px;
    }

    :deep(ul),
    :deep(ol) {
      margin: 4px 0;
      padding-left: 20px;
    }
  }

  .thinking {
    display: flex;
    align-items: center;
    gap: 6px;
    margin-bottom: 6px;
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .bubble-meta {
    margin-top: 8px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    font-size: 12px;
    color: var(--el-text-color-secondary);

    .meta-actions {
      display: flex;
      align-items: center;
    }
  }
}

.tool-calls {
  margin-top: 8px;
  white-space: normal;

  :deep(.el-collapse) {
    border-top: 1px solid var(--el-border-color-lighter);
    border-bottom: none;
  }

  :deep(.el-collapse-item__header) {
    height: 32px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    background: transparent;
  }

  :deep(.el-collapse-item__wrap) {
    background: transparent;
  }

  .tool-call + .tool-call {
    margin-top: 8px;
  }

  .tool-name {
    font-size: 12px;
    font-weight: 600;
    color: var(--el-color-primary);
  }

  .tool-args {
    margin: 4px 0 0;
    padding: 8px;
    font-size: 12px;
    line-height: 1.5;
    color: var(--el-text-color-regular);
    background: var(--el-fill-color-light);
    border-radius: 4px;
    overflow-x: auto;
  }
}

.ai-input {
  padding: 14px 20px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color);
  border-radius: 8px;

  .input-actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 12px;
    margin-top: 10px;
  }

  .hint {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }
}
</style>
