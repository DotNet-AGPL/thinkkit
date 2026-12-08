<template>
  <div class="ops-page">
    <header class="ops-header">
      <div class="header-left">
        <el-icon class="header-icon"><Monitor /></el-icon>
        <span class="page-title">AI 运维</span>
        <span class="page-desc">对话记录、调用统计与可用工具清单</span>
      </div>
      <div class="header-right">
        <el-select v-model="days" class="days-select" @change="loadStats">
          <el-option :value="7" label="近 7 天" />
          <el-option :value="30" label="近 30 天" />
          <el-option :value="90" label="近 90 天" />
        </el-select>
        <el-button :loading="exporting" @click="exportCsv">导出 CSV</el-button>
        <el-button :loading="loading" @click="reload">刷新</el-button>
      </div>
    </header>

    <section class="stats">
      <div class="stat-card">
        <div class="stat-label">总调用</div>
        <div class="stat-value">{{ stats.total }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">成功率</div>
        <div class="stat-value">{{ successRate }}%</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">平均耗时</div>
        <div class="stat-value">{{ (stats.avgDurationMs / 1000).toFixed(1) }}s</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">首字延迟</div>
        <div class="stat-value">{{ (stats.avgFirstTokenMs / 1000).toFixed(2) }}s</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">P95 耗时</div>
        <div class="stat-value">{{ (stats.p95DurationMs / 1000).toFixed(1) }}s</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">缓存命中率</div>
        <div class="stat-value">{{ (stats.cacheRate * 100).toFixed(1) }}%</div>
      </div>
      <div class="stat-card wide">
        <div class="stat-label">错误码 Top</div>
        <div class="stat-codes">
          <el-tag
            v-for="item in stats.errorCodes.slice(0, 5)"
            :key="item.code"
            size="small"
            type="warning"
            class="code-tag"
          >
            {{ item.code }} · {{ item.count }}
          </el-tag>
          <span v-if="stats.errorCodes.length === 0" class="empty-text">暂无</span>
        </div>
      </div>
    </section>

    <section class="content">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="对话记录" name="logs">
          <div class="filters">
            <el-input v-model="query.userCode" placeholder="用户编码" clearable class="w-140" @keyup.enter="search" />
            <el-select v-model="query.status" placeholder="状态" clearable class="w-140">
              <el-option v-for="item in statusOptions" :key="item" :value="item" :label="item" />
            </el-select>
            <el-input v-model="query.errorCode" placeholder="错误码" clearable class="w-160" @keyup.enter="search" />
            <el-input v-model="query.keyword" placeholder="问题关键词" clearable class="w-200" @keyup.enter="search" />
            <el-date-picker
              v-model="range"
              type="datetimerange"
              value-format="YYYY-MM-DDTHH:mm:ss"
              start-placeholder="开始时间"
              end-placeholder="结束时间"
              class="range"
            />
            <el-button type="primary" @click="search">查询</el-button>
            <el-button @click="reset">重置</el-button>
          </div>

          <el-table :data="logs" v-loading="loading" class="log-table" size="small" @row-click="openDetail">
            <el-table-column prop="createTime" label="时间" width="160">
              <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column prop="userCode" label="用户" width="120" />
            <el-table-column label="问题" min-width="260">
              <template #default="{ row }">
                <el-tooltip :content="row.question || ''" placement="top" :show-after="300">
                  <span class="ellipsis">{{ row.question }}</span>
                </el-tooltip>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="errorCode" label="错误码" width="140">
              <template #default="{ row }">
                <span class="error-code">{{ row.errorCode || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="耗时" width="90">
              <template #default="{ row }">{{ (row.durationMs / 1000).toFixed(1) }}s</template>
            </el-table-column>
            <el-table-column label="Tokens" width="150">
              <template #default="{ row }">
                {{ row.promptTokens ?? 0 }} / {{ row.cachedTokens ?? 0 }}
              </template>
            </el-table-column>
            <el-table-column prop="model" label="模型" width="160" />
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="query.page"
              v-model:page-size="query.size"
              :total="total"
              :page-sizes="[20, 50, 100]"
              layout="total, sizes, prev, pager, next"
              @change="loadLogs"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="工具清单" name="tools">
          <div class="tool-hint">
            模型只能调用以下只读聚合（当前常驻工具：search_tools + query_aggregate）。
          </div>
          <el-table :data="tools" v-loading="loading" size="small">
            <el-table-column prop="name" label="聚合名" width="160" />
            <el-table-column prop="summary" label="摘要" width="180" />
            <el-table-column prop="description" label="字段与过滤" min-width="420">
              <template #default="{ row }">
                <span class="tool-desc">{{ row.description }}</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </section>

    <el-dialog v-model="detailVisible" title="对话记录 - 详情" width="900px" destroy-on-close>
      <div v-if="detail" class="detail-body">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="时间">{{ formatTime(detail.log.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="用户">{{ detail.log.userCode || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusType(detail.log.status)" size="small">{{ detail.log.status }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="错误码">{{ detail.log.errorCode || '-' }}</el-descriptions-item>
          <el-descriptions-item label="模型">{{ detail.log.model || '-' }}</el-descriptions-item>
          <el-descriptions-item label="通道">{{ detail.log.providerCode || '-' }}</el-descriptions-item>
          <el-descriptions-item label="会话">{{ detail.log.sessionId || '-' }}</el-descriptions-item>
          <el-descriptions-item label="Token（输入/缓存/输出）">
            {{ detail.log.promptTokens ?? 0 }} / {{ detail.log.cachedTokens ?? 0 }} / {{ detail.log.completionTokens ?? 0 }}
          </el-descriptions-item>
          <el-descriptions-item label="总耗时">{{ (detail.log.durationMs / 1000).toFixed(1) }}s</el-descriptions-item>
          <el-descriptions-item label="首字延迟">
            {{ detail.log.firstTokenMs ? (detail.log.firstTokenMs / 1000).toFixed(2) + 's' : '-' }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="detail-block">
          <div class="block-title">问题</div>
          <div class="plain-text">{{ detail.log.question }}</div>
        </div>

        <div class="detail-block">
          <div class="block-title">回答</div>
          <div class="md" v-html="renderMarkdown(detail.answer || '')"></div>
        </div>

        <div v-if="detail.toolCalls" class="detail-block">
          <div class="block-title">工具调用</div>
          <pre class="tool-json">{{ prettyToolCalls(detail.toolCalls) }}</pre>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Monitor } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { exportLogs, getLogDetail, getLogs, getLogStats, getTools } from '@/api/ai/ops'
import type { AiOpsVO } from '@/types/ai/ops'
import { renderMarkdown } from '@/utils/markdown'

const days = ref(7)
const loading = ref(false)
const exporting = ref(false)
const activeTab = ref<'logs' | 'tools'>('logs')

const detailVisible = ref(false)
const detail = ref<AiOpsVO.LogDetailVO | null>(null)

const stats = ref<AiOpsVO.LogStatsVO>({
  total: 0, ok: 0, error: 0, timeout: 0, maxCalls: 0, canceled: 0,
  avgDurationMs: 0, avgFirstTokenMs: 0, p50DurationMs: 0, p95DurationMs: 0,
  cacheRate: 0, errorCodes: []
})

const logs = ref<AiOpsVO.LogVO[]>([])
const tools = ref<AiOpsVO.ToolVO[]>([])
const total = ref(0)
const range = ref<[string, string] | null>(null)

const query = reactive<AiOpsVO.LogQuery>({
  page: 1,
  size: 20,
  userCode: '',
  status: '',
  errorCode: '',
  keyword: ''
})

const statusOptions = ['OK', 'ERROR', 'TIMEOUT', 'MAX_CALLS', 'CANCELED']

const successRate = computed(() =>
  stats.value.total === 0 ? '0.0' : ((stats.value.ok / stats.value.total) * 100).toFixed(1)
)

const statusType = (status?: string) => {
  switch (status) {
    case 'OK': return 'success'
    case 'ERROR': return 'danger'
    case 'TIMEOUT':
    case 'MAX_CALLS': return 'warning'
    default: return 'info'
  }
}

const formatTime = (value: string) => {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}:${String(date.getSeconds()).padStart(2, '0')}`
}

const loadStats = async () => {
  stats.value = await getLogStats(days.value)
}

const loadLogs = async () => {
  const params: AiOpsVO.LogQuery = { ...query }
  if (range.value) {
    params.from = range.value[0]
    params.to = range.value[1]
  }
  const result = await getLogs(params)
  logs.value = result.records
  total.value = result.total
}

const loadTools = async () => {
  tools.value = await getTools()
}

const reload = async () => {
  loading.value = true
  try {
    await Promise.all([loadStats(), loadLogs(), loadTools()])
  } finally {
    loading.value = false
  }
}

const search = async () => {
  query.page = 1
  loading.value = true
  try {
    await loadLogs()
  } finally {
    loading.value = false
  }
}

const reset = async () => {
  query.userCode = ''
  query.status = ''
  query.errorCode = ''
  query.keyword = ''
  query.page = 1
  range.value = null
  await search()
}

/** 打开详情弹窗 */
const openDetail = async (row: AiOpsVO.LogVO) => {
  detail.value = null
  detailVisible.value = true
  try {
    detail.value = await getLogDetail(row.id)
  } catch {
    ElMessage.error('加载详情失败')
    detailVisible.value = false
  }
}

/** 工具调用 JSON 美化 */
const prettyToolCalls = (text: string) => {
  try {
    return JSON.stringify(JSON.parse(text), null, 2)
  } catch {
    return text
  }
}

/** 按当前筛选导出 CSV */
const exportCsv = async () => {
  exporting.value = true
  try {
    const params: Omit<AiOpsVO.LogQuery, 'page' | 'size'> = {
      userCode: query.userCode || undefined,
      status: query.status || undefined,
      errorCode: query.errorCode || undefined,
      keyword: query.keyword || undefined
    }
    if (range.value) {
      params.from = range.value[0]
      params.to = range.value[1]
    }
    await exportLogs(params)
    ElMessage.success('已开始下载')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '导出失败')
  } finally {
    exporting.value = false
  }
}

onMounted(reload)
</script>

<style lang="scss" scoped>
.ops-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ops-header {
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
  }

  .days-select {
    width: 120px;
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

.stats {
  display: flex;
  gap: 12px;

  .stat-card {
    flex: 1;
    padding: 14px 18px;
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color);
    border-radius: 8px;

    &.wide {
      flex: 1.6;
    }
  }

  .stat-label {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .stat-value {
    margin-top: 6px;
    font-size: 22px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .stat-codes {
    margin-top: 8px;
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }

  .code-tag {
    font-family: var(--el-font-family);
  }

  .empty-text {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }
}

.content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px 20px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color);
  border-radius: 8px;
}

.filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;

  .w-140 { width: 140px; }
  .w-160 { width: 160px; }
  .w-200 { width: 200px; }
  .range { width: 360px; }
}

.log-table {
  width: 100%;

  :deep(.el-table__body tr) {
    cursor: pointer;
  }
}

.detail-body {
  .detail-block {
    margin-top: 14px;
  }

  .block-title {
    margin-bottom: 6px;
    font-size: 13px;
    font-weight: 600;
    color: var(--el-text-color-secondary);
  }

  .plain-text {
    font-size: 14px;
    line-height: 1.6;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .md {
    font-size: 14px;
    line-height: 1.6;
    word-break: break-word;

    :deep(p) {
      margin: 0 0 8px;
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

  .tool-json {
    margin: 0;
    padding: 8px;
    max-height: 240px;
    overflow: auto;
    font-size: 12px;
    line-height: 1.5;
    background: var(--el-fill-color-light);
    border-radius: 4px;
  }
}

.ellipsis {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.error-code {
  font-size: 12px;
  color: var(--el-color-warning);
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.tool-hint {
  margin-bottom: 12px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.tool-desc {
  font-size: 12px;
  color: var(--el-text-color-regular);
  white-space: normal;
  word-break: break-word;
}
</style>
