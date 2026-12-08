<template>
  <div class="provider-page">
    <header class="provider-header">
      <div class="header-left">
        <el-icon class="header-icon"><Key /></el-icon>
        <span class="page-title">AI 模型配置</span>
        <span class="page-desc">模型通道（Key / 并发 / 命中权重）与运行状态</span>
      </div>
      <div class="header-right">
        <el-button :loading="reloading" @click="refreshCache">刷新缓存</el-button>
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button type="primary" @click="openCreate">新增通道</el-button>
      </div>
    </header>

    <section class="content">
      <el-table :data="rows" v-loading="loading" size="small" class="provider-table">
        <el-table-column prop="name" label="名称" min-width="120">
          <template #default="{ row }">
            <span>{{ row.name || '-' }}</span>
            <el-tag v-if="row.remark" size="small" type="info" class="remark-tag">{{ row.remark }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="会话头" width="130">
          <template #default="{ row }">{{ row.sessionHeader || '—' }}</template>
        </el-table-column>
        <el-table-column prop="model" label="模型" min-width="130" />
        <el-table-column prop="apiKey" label="Key" min-width="150" show-overflow-tooltip />
        <el-table-column label="并发" width="90" align="center">
          <template #default="{ row }">
            <span :class="{ 'busy-text': row.inflight >= row.maxConcurrency }">
              {{ row.inflight }} / {{ row.maxConcurrency }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="hitRate" label="命中" width="70" align="center" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tooltip :content="row.lastError || ''" :disabled="!row.lastError" placement="top">
              <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column label="上次使用" width="150">
          <template #default="{ row }">{{ formatTime(row.lastUsedTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link size="small" :loading="testingCode === row.code" @click="runTest(row)">
              测试
            </el-button>
            <el-button link size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link size="small" @click="toggle(row)">
              {{ row.enabled ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-box">
            还没有配置模型通道。新增后智能助手才能调用模型（多个通道会按命中权重分配）。
          </div>
        </template>
      </el-table>
    </section>

    <el-dialog
      v-model="dialogVisible"
      :title="editingCode ? '编辑通道' : '新增通道'"
      width="min(720px, 92vw)"
      destroy-on-close
    >
      <el-form :model="form" label-width="110px" class="provider-form">
        <el-form-item label="名称" required>
          <el-input v-model="form.name" placeholder="如：DeepSeek 官方 / OpenCode Go 个人版" maxlength="100" />
        </el-form-item>
        <el-form-item label="会话头">
          <el-input v-model="form.sessionHeader" placeholder="如 x-opencode-session，留空则不发送" maxlength="60" />
          <div class="field-hint">
            只填头名称，值由系统按当前会话自动填充。OpenCode Go 必填此头，DeepSeek 官方留空即可。
          </div>
        </el-form-item>
        <el-form-item label="端点" required>
          <el-input v-model="form.baseUrl" placeholder="https://api.deepseek.com" maxlength="300" />
        </el-form-item>
        <el-form-item label="模型" required>
          <el-input v-model="form.model" placeholder="deepseek-chat / deepseek-v4.1-flash" maxlength="100" />
        </el-form-item>
        <el-form-item label="API Key" required>
          <el-input v-model="form.apiKey" placeholder="sk-..." maxlength="500" />
        </el-form-item>
        <el-form-item label="并发上限">
          <el-input-number v-model="form.maxConcurrency" :min="1" :max="32" />
          <span class="field-hint">个人版网关通常填 1；官方 Key 可填较大值。池满时请求会排队等待。</span>
        </el-form-item>
        <el-form-item label="命中权重">
          <el-input-number v-model="form.hitRate" :min="1" :max="100" />
          <span class="field-hint">1-100，权重越高越容易被选中（有空位的通道之间加权随机）。</span>
        </el-form-item>
        <el-form-item label="输出 token">
          <el-input-number v-model="form.maxOutputTokens" :min="0" :max="8192" :step="256" />
          <span class="field-hint">留空用全局默认；推理模型建议不低于 256。</span>
        </el-form-item>
        <el-form-item label="冷却秒数">
          <el-input-number v-model="form.cooldownSeconds" :min="0" :max="3600" :step="30" />
          <span class="field-hint">429 / 配置错误后暂停使用的时长，留空用全局默认。</span>
        </el-form-item>
        <el-form-item label="额外请求头">
          <el-input
            v-model="form.extraHeaders"
            type="textarea"
            :rows="2"
            placeholder='可选，JSON 对象，如 {"x-foo":"bar"}'
          />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" placeholder="可选" maxlength="500" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import { Key } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import {
  createProvider,
  listProviders,
  reloadProviders,
  testProvider,
  toggleProvider,
  updateProvider
} from '@/api/ai/provider'
import type { AiProviderVO } from '@/types/ai/provider'

const rows = ref<AiProviderVO.ProviderVO[]>([])
const loading = ref(false)
const saving = ref(false)
const reloading = ref(false)
const testingCode = ref('')

const dialogVisible = ref(false)
const editingCode = ref('')

const emptyForm = (): AiProviderVO.SaveDTO => ({
  name: '',
  sessionHeader: '',
  baseUrl: '',
  model: '',
  apiKey: '',
  maxConcurrency: 1,
  hitRate: 50,
  maxOutputTokens: undefined,
  cooldownSeconds: undefined,
  extraHeaders: '',
  enabled: true,
  remark: ''
})

const form = reactive<AiProviderVO.SaveDTO>(emptyForm())

let timer: ReturnType<typeof setInterval> | null = null

const statusLabel = (status?: string) => {
  switch (status) {
    case 'COOLING': return '冷却中'
    case 'INVALID': return '凭据失效'
    case 'DISABLED': return '已停用'
    default: return '正常'
  }
}

const statusType = (status?: string) => {
  switch (status) {
    case 'COOLING': return 'warning'
    case 'INVALID': return 'danger'
    case 'DISABLED': return 'info'
    default: return 'success'
  }
}

const formatTime = (value?: string) => {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

const load = async () => {
  loading.value = true
  try {
    rows.value = await listProviders()
  } catch {
    rows.value = []
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  editingCode.value = ''
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

const openEdit = (row: AiProviderVO.ProviderVO) => {
  editingCode.value = row.code
  Object.assign(form, {
    name: row.name || '',
    sessionHeader: row.sessionHeader || '',
    baseUrl: row.baseUrl || '',
    model: row.model || '',
    apiKey: row.apiKey || '',
    maxConcurrency: row.maxConcurrency,
    hitRate: row.hitRate,
    maxOutputTokens: row.maxOutputTokens,
    cooldownSeconds: row.cooldownSeconds,
    extraHeaders: row.extraHeaders || '',
    enabled: row.enabled,
    remark: row.remark || ''
  })
  dialogVisible.value = true
}

const save = async () => {
  if (!form.baseUrl?.trim() || !form.model?.trim() || !form.apiKey?.trim()) {
    ElMessage.warning('端点、模型、API Key 不能为空')
    return
  }

  saving.value = true
  try {
    if (editingCode.value) {
      await updateProvider(editingCode.value, form)
      ElMessage.success('已保存')
    } else {
      await createProvider(form)
      ElMessage.success('已新增')
    }
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

const toggle = async (row: AiProviderVO.ProviderVO) => {
  try {
    await toggleProvider(row.code, !row.enabled)
    ElMessage.success(row.enabled ? '已停用' : '已启用')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '操作失败')
  }
}

const runTest = async (row: AiProviderVO.ProviderVO) => {
  testingCode.value = row.code
  try {
    const result = await testProvider(row.code)
    if (result.ok) {
      ElMessage.success(
        `连通正常（${result.durationMs} ms）${result.error ? '：' + result.error : ''}`
      )
    } else {
      ElMessage.error(`连通失败：${result.error || '未知错误'}`)
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '测试失败')
  } finally {
    testingCode.value = ''
  }
}

const refreshCache = async () => {
  reloading.value = true
  try {
    await reloadProviders()
    ElMessage.success('缓存已刷新')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '刷新失败')
  } finally {
    reloading.value = false
  }
}

onMounted(async () => {
  await load()
  // 在途数是运行态，定时刷新（不改数据，只看状态）
  timer = setInterval(() => void load(), 15000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.provider-page {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 16px;
  gap: 12px;
}

.provider-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.header-left {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.header-icon {
  align-self: center;
  color: var(--el-color-primary);
  font-size: 20px;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
}

.page-desc {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.header-right {
  display: flex;
  gap: 8px;
}

.content {
  flex: 1;
  min-height: 0;
  overflow: auto;
}

.provider-table {
  width: 100%;
}

.remark-tag {
  margin-left: 6px;
}

.busy-text {
  color: var(--el-color-warning);
  font-weight: 600;
}

.empty-box {
  padding: 24px 12px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  line-height: 1.7;
}

.full-width {
  width: 100%;
}

.field-hint {
  margin-left: 8px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
