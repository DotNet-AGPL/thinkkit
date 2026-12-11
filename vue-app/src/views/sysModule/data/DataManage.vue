<template>
  <div class="data-manage">
    <el-tabs v-model="activeTab" class="data-tabs">
      <!-- ==================== 表浏览 ==================== -->
      <el-tab-pane label="表浏览" name="browse">
        <div class="browse-layout">
          <el-card class="table-list-card" shadow="never">
            <div class="table-list-header">
              <el-input
                v-model="tableKeyword"
                size="small"
                placeholder="搜索表名 / 说明"
                clearable
                :prefix-icon="Search"
              />
              <el-button size="small" :icon="RefreshRight" circle @click="loadTables" />
            </div>

            <el-scrollbar class="table-list-scroll">
              <div
                v-for="table in filteredTables"
                :key="table.name"
                class="table-item"
                :class="{ active: table.name === selectedTable }"
                @click="selectTable(table.name)"
              >
                <div class="table-item-main">
                  <span class="mono table-name">{{ table.name }}</span>
                  <el-tag v-if="table.isScd2" size="small" type="warning" effect="plain">SCD2</el-tag>
                </div>
                <div class="table-item-sub">
                  <span class="ellipsis">{{ table.comment || '-' }}</span>
                  <span class="row-count">{{ table.rowCount }} 行</span>
                </div>
              </div>
              <el-empty v-if="filteredTables.length === 0" description="没有匹配的表" :image-size="60" />
            </el-scrollbar>
          </el-card>

          <el-card class="table-data-card" shadow="never">
            <div class="data-toolbar">
              <div class="toolbar-title">
                <span class="mono">{{ selectedTable || '未选择表' }}</span>
                <el-tag v-if="tableDetail?.isScd2" size="small" type="warning" effect="plain">拉链表</el-tag>
                <span v-if="tableDetail?.comment" class="table-comment">{{ tableDetail.comment }}</span>
              </div>
              <div class="toolbar-actions">
                <el-input
                  v-model="rowKeyword"
                  size="small"
                  placeholder="关键字（文本列）"
                  clearable
                  class="keyword-input"
                  @keyup.enter="loadRows(true)"
                  @clear="loadRows(true)"
                />
                <el-switch
                  v-if="tableDetail?.isScd2"
                  v-model="includeHistory"
                  size="small"
                  active-text="含历史版本"
                  @change="loadRows(true)"
                />
                <el-button size="small" :icon="RefreshRight" @click="loadRows(false)">刷新</el-button>
                <el-button size="small" @click="showColumns = !showColumns">
                  {{ showColumns ? '隐藏字段' : '字段' }}
                </el-button>
              </div>
            </div>

            <el-table
              v-loading="rowsLoading"
              :data="rowsData.rows"
              border
              stripe
              size="small"
              height="520"
              class="data-table"
            >
              <el-table-column
                v-for="col in rowsData.columns"
                :key="col"
                :prop="col"
                :label="col"
                min-width="150"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  <span v-if="row[col] === null || row[col] === undefined" class="null-value">NULL</span>
                  <span v-else>{{ row[col] }}</span>
                </template>
              </el-table-column>
              <template #empty>
                <el-empty description="暂无数据" :image-size="60" />
              </template>
            </el-table>

            <div class="data-footer">
              <span class="meta-text">
                共 {{ rowsData.total }} 行 · {{ rowsData.durationMs }} ms
                <template v-if="includeHistory"> · 含历史版本</template>
              </span>
              <el-pagination
                v-model:current-page="page"
                v-model:page-size="pageSize"
                :page-sizes="[20, 50, 100, 200]"
                :total="rowsData.total"
                layout="sizes, prev, pager, next"
                small
                @current-change="loadRows(false)"
                @size-change="loadRows(true)"
              />
            </div>
          </el-card>

          <el-card v-if="showColumns" class="column-card" shadow="never">
            <template #header>
              <div class="card-header">
                <span>字段信息</span>
                <span v-if="tableDetail" class="meta-text">{{ tableDetail.columns.length }} 列</span>
              </div>
            </template>

            <el-scrollbar class="column-scroll">
              <div v-if="tableDetail" class="column-list">
                <div v-for="column in tableDetail.columns" :key="column.name" class="column-item">
                  <div class="column-main">
                    <span class="mono column-name">{{ column.name }}</span>
                    <el-tag v-if="column.isPrimaryKey" size="small" type="success" effect="plain">PK</el-tag>
                    <el-tag v-if="column.isSensitive" size="small" type="danger" effect="plain">脱敏</el-tag>
                  </div>
                  <div class="column-sub">
                    <span class="mono">{{ column.dataType || '-' }}</span>
                    <span class="ellipsis">{{ column.comment || '-' }}</span>
                  </div>
                </div>

                <div v-if="tableDetail.indexes.length" class="ddl-block">
                  <div class="ddl-title">索引</div>
                  <div v-for="index in tableDetail.indexes" :key="index.name" class="index-row">
                    <span class="mono ellipsis">{{ index.name }}</span>
                    <el-tag v-if="index.unique" size="small" type="success" effect="plain">UNIQUE</el-tag>
                    <span class="index-columns mono">{{ index.columns.join(', ') }}</span>
                  </div>
                </div>

                <div class="ddl-block">
                  <div class="ddl-title">建表语句</div>
                  <pre class="ddl-text">{{ tableDetail.ddl }}</pre>
                </div>
              </div>
              <el-empty v-else description="未选择表" :image-size="60" />
            </el-scrollbar>
          </el-card>
        </div>
      </el-tab-pane>

      <!-- ==================== SQL 操作台 ==================== -->
      <el-tab-pane label="SQL 操作台" name="console">
        <div class="console-layout">
          <div class="console-editor">
            <div class="editor-toolbar">
              <span class="editor-title">SQL 编辑器</span>
              <div class="editor-actions">
                <el-button size="small" :icon="Clock" @click="openHistory">历史</el-button>
                <el-button size="small" :icon="Document" @click="fillExample">示例</el-button>
                <el-button
                  type="primary"
                  size="small"
                  :icon="VideoPlay"
                  :loading="running"
                  @click="runSql"
                >
                  执行
                </el-button>
              </div>
            </div>

            <el-input
              v-model="editorSql"
              type="textarea"
              :rows="8"
              class="sql-editor"
              spellcheck="false"
              placeholder="SELECT * FROM sys_user LIMIT 20"
              @keydown.ctrl.enter.prevent="runSql"
            />

            <div class="editor-hint">
              仅支持单条语句；写操作需 <code>sys:data:write</code>，UPDATE 填表名、DELETE 填 DELETE 确认；DDL 已禁用。
            </div>
          </div>

          <div v-if="result" class="console-result">
            <div class="result-meta">
              <el-tag :type="result.kind === 'Dml' ? 'warning' : 'success'" size="small">
                {{ result.keyword }}
              </el-tag>
              <span class="meta-text">耗时 {{ result.durationMs }} ms</span>
              <span v-if="result.kind === 'Dml'" class="meta-text">影响 {{ result.affectedRows }} 行</span>
              <span v-else class="meta-text">返回 {{ result.rows.length }} 行</span>
              <el-tag v-if="result.isScd2Table" size="small" type="warning" effect="plain">拉链表</el-tag>
              <span v-if="result.backupFile" class="meta-text backup-text">备份：{{ result.backupFile }}</span>
            </div>

            <el-alert
              v-if="result.truncated"
              type="warning"
              :closable="false"
              show-icon
              title="结果超过 1000 行已截断，请加 WHERE 或 LIMIT 收窄"
              class="result-alert"
            />

            <el-table
              v-if="result.columns.length"
              :data="result.rows"
              border
              stripe
              size="small"
              height="360"
              class="data-table"
            >
              <el-table-column
                v-for="col in result.columns"
                :key="col"
                :prop="col"
                :label="col"
                min-width="150"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  <span v-if="row[col] === null || row[col] === undefined" class="null-value">NULL</span>
                  <span v-else>{{ row[col] }}</span>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <el-empty v-else description="执行 SQL 后在这里查看结果" :image-size="80" />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 写操作确认 -->
    <el-dialog v-model="confirmVisible" title="确认执行写操作" width="560px" append-to-body>
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="写操作会直接修改数据库"
        description="拉链（SCD2）表直接 UPDATE / DELETE 会绕过版本链；执行前会自动备份，本次操作会写入审计日志。"
      />
      <pre class="confirm-sql">{{ pendingSql }}</pre>
      <el-form label-width="90px">
        <el-form-item :label="confirmLabel">
          <el-input
            v-model="confirmText"
            :placeholder="`请输入「${confirmTarget}」`"
            @keyup.enter="confirmWrite"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="confirmVisible = false">取消</el-button>
        <el-button type="danger" :loading="running" @click="confirmWrite">确认执行</el-button>
      </template>
    </el-dialog>

    <!-- 执行历史 -->
    <el-drawer v-model="historyVisible" title="执行历史" size="640px">
      <el-table :data="history" size="small" border @row-click="onHistoryClick">
        <el-table-column prop="createTime" label="时间" width="160" />
        <el-table-column prop="statementType" label="类型" width="80" />
        <el-table-column prop="targetTable" label="表" width="120" show-overflow-tooltip />
        <el-table-column label="结果" width="80">
          <template #default="{ row }">
            <el-tag :type="row.success ? 'success' : 'danger'" size="small">
              {{ row.success ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="affectedRows" label="行数" width="70" />
        <el-table-column prop="durationMs" label="耗时(ms)" width="90" />
        <el-table-column prop="sqlText" label="SQL" show-overflow-tooltip />
      </el-table>
      <div class="history-footer">
        <el-pagination
          v-model:current-page="historyPage"
          :page-size="10"
          :total="historyTotal"
          layout="prev, pager, next"
          small
          @current-change="loadHistory"
        />
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, RefreshRight, VideoPlay, Clock, Document } from '@element-plus/icons-vue'
import {
  getDataTables,
  getDataTable,
  getDataTableRows,
  queryData,
  executeData,
  getDataHistory
} from '@/api/sysModule/dataAdmin'
import type {
  DataTableVo,
  DataTableDetailVo,
  DataTableRowsVo,
  DataExecuteVo,
  DataQueryLogVo
} from '@/types/sysModule/dataAdmin'
import { usePermissionStore } from '@/stores/permission'

const permissionStore = usePermissionStore()
const canWrite = computed(() => permissionStore.hasAnyPermission(['sys:data:write']))

const activeTab = ref('browse')

// ==================== 表浏览 ====================

const tables = ref<DataTableVo[]>([])
const tableKeyword = ref('')
const selectedTable = ref('')
const tableDetail = ref<DataTableDetailVo | null>(null)
const showColumns = ref(true)

const rowsData = ref<DataTableRowsVo>({
  table: '',
  columns: [],
  rows: [],
  total: 0,
  page: 1,
  size: 50,
  durationMs: 0,
  includeHistory: false
})
const page = ref(1)
const pageSize = ref(50)
const rowKeyword = ref('')
const includeHistory = ref(false)
const rowsLoading = ref(false)

const filteredTables = computed(() => {
  const keyword = tableKeyword.value.trim().toLowerCase()
  if (!keyword) return tables.value
  return tables.value.filter(
    (table) =>
      table.name.toLowerCase().includes(keyword) ||
      (table.comment || '').toLowerCase().includes(keyword)
  )
})

const loadTables = async () => {
  try {
    tables.value = await getDataTables()
    if (!selectedTable.value && tables.value.length > 0) {
      // 优先落到用户表，避免默认选中 Identity 关联表
      const preferred =
        tables.value.find((table) => table.name === 'sys_user') ||
        tables.value.find((table) => table.name === 'sys_menus') ||
        tables.value[0]
      await selectTable(preferred?.name || '')
    }
  } catch {
    // 错误提示由 request 拦截器统一处理
  }
}

const selectTable = async (name: string) => {
  if (!name) return
  selectedTable.value = name
  page.value = 1
  rowKeyword.value = ''
  includeHistory.value = false
  await Promise.all([loadDetail(name), loadRows(true)])
}

const loadDetail = async (name: string) => {
  try {
    tableDetail.value = await getDataTable(name)
  } catch {
    tableDetail.value = null
  }
}

const loadRows = async (resetPage: boolean) => {
  if (!selectedTable.value) return
  if (resetPage) page.value = 1

  rowsLoading.value = true
  try {
    rowsData.value = await getDataTableRows(selectedTable.value, {
      page: page.value,
      size: pageSize.value,
      keyword: rowKeyword.value.trim() || undefined,
      history: includeHistory.value,
      desc: true
    })
  } catch {
    // 错误提示由 request 拦截器统一处理
  } finally {
    rowsLoading.value = false
  }
}

// ==================== SQL 操作台 ====================

const editorSql = ref('SELECT * FROM sys_user LIMIT 20')
const result = ref<DataExecuteVo | null>(null)
const running = ref(false)

const confirmVisible = ref(false)
const pendingSql = ref('')
const confirmText = ref('')

const historyVisible = ref(false)
const history = ref<DataQueryLogVo[]>([])
const historyTotal = ref(0)
const historyPage = ref(1)

const writeKeywords = ['INSERT', 'UPDATE', 'DELETE']

const isWriteSql = (sql: string) => {
  const match = sql.trim().match(/^([A-Za-z]+)/)
  return match ? writeKeywords.includes((match[1] || '').toUpperCase()) : false
}

const confirmTarget = computed(() => {
  const update = pendingSql.value.match(/^\s*update\s+["`[]?([A-Za-z_][\w$]*)/i)
  if (update) return update[1] || ''
  return pendingSql.value.trim().toUpperCase().startsWith('DELETE') ? 'DELETE' : ''
})

const confirmLabel = computed(() => (confirmTarget.value === 'DELETE' ? '输入 DELETE' : '输入表名'))

const runSql = async () => {
  const sql = editorSql.value.trim()
  if (!sql) {
    ElMessage.warning('请输入 SQL')
    return
  }

  if (isWriteSql(sql)) {
    if (!canWrite.value) {
      ElMessage.error('没有写权限（sys:data:write）')
      return
    }
    pendingSql.value = sql
    confirmText.value = ''
    confirmVisible.value = true
    return
  }

  await doQuery(sql)
}

const doQuery = async (sql: string) => {
  running.value = true
  try {
    result.value = await queryData(sql)
  } catch {
    // 错误提示由 request 拦截器统一处理
  } finally {
    running.value = false
  }
}

const confirmWrite = async () => {
  if (!confirmText.value.trim()) {
    ElMessage.warning('请输入确认文本')
    return
  }

  running.value = true
  try {
    result.value = await executeData(pendingSql.value, confirmText.value.trim())
    confirmVisible.value = false
    ElMessage.success('执行完成')
    // 行数可能变化，刷新左树
    try {
      tables.value = await getDataTables()
    } catch {
      // 忽略刷新失败
    }
  } catch {
    // 错误提示由 request 拦截器统一处理
  } finally {
    running.value = false
  }
}

const fillExample = () => {
  editorSql.value = `SELECT * FROM sys_user LIMIT 20`
  ElMessage.info('已填入示例 SQL')
}

const openHistory = async () => {
  historyVisible.value = true
  historyPage.value = 1
  await loadHistory()
}

const loadHistory = async () => {
  try {
    const paged = await getDataHistory({ page: historyPage.value, size: 10 })
    history.value = paged.records || []
    historyTotal.value = paged.total || 0
  } catch {
    // 错误提示由 request 拦截器统一处理
  }
}

const onHistoryClick = (row: DataQueryLogVo) => {
  if (!row.sqlText) return
  editorSql.value = row.sqlText
  historyVisible.value = false
}

onMounted(loadTables)
</script>

<style scoped lang="scss">
.data-manage {
  padding: 0;
}

.data-tabs {
  :deep(.el-tabs__header) {
    margin-bottom: 12px;
  }
}

.mono {
  font-family: var(--app-font-mono, ui-monospace, SFMono-Regular, Menlo, Consolas, monospace);
}

.ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.meta-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.null-value {
  color: var(--el-text-color-placeholder);
  font-style: italic;
}

// ==================== 表浏览 ====================

.browse-layout {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr) 280px;
  gap: 12px;
  align-items: start;
}

.table-list-card,
.table-data-card,
.column-card {
  border-radius: 6px;

  :deep(.el-card__body) {
    padding: 0;
  }
}

.table-list-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.table-list-scroll {
  height: 600px;
}

.table-item {
  padding: 10px 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
  transition: background-color 0.15s;

  &:hover {
    background: var(--el-fill-color-light);
  }

  &.active {
    background: var(--el-color-primary-light-9);
    border-left: 3px solid var(--el-color-primary);
    padding-left: 9px;
  }
}

.table-item-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.table-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.table-item-sub {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-top: 4px;
  font-size: 12px;
  color: var(--el-text-color-secondary);

  .row-count {
    flex-shrink: 0;
  }
}

.data-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.toolbar-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.table-comment {
  font-weight: 400;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.toolbar-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;

  .keyword-input {
    width: 180px;
  }
}

.data-footer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 12px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
}

.column-scroll {
  height: 600px;
}

.column-list {
  padding: 8px 12px 16px;
}

.column-item {
  padding: 8px 0;
  border-bottom: 1px dashed var(--el-border-color-lighter);
}

.column-main {
  display: flex;
  align-items: center;
  gap: 6px;
}

.column-name {
  font-size: 13px;
  font-weight: 600;
}

.column-sub {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-top: 2px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.ddl-block {
  margin-top: 16px;
}

.ddl-title {
  margin-bottom: 6px;
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-regular);
}

.ddl-text {
  margin: 0;
  padding: 8px;
  max-height: 220px;
  overflow: auto;
  font-family: var(--app-font-mono, ui-monospace, SFMono-Regular, Menlo, Consolas, monospace);
  font-size: 12px;
  line-height: 1.5;
  color: var(--el-text-color-regular);
  background: var(--el-fill-color-lighter);
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-all;
}

.index-row {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 0;
  font-size: 12px;
  color: var(--el-text-color-secondary);

  .index-columns {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

// ==================== SQL 操作台 ====================

.console-layout {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.console-editor {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  overflow: hidden;
}

.editor-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 8px 12px;
  background: var(--el-fill-color-lighter);
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.editor-title {
  font-weight: 600;
  font-size: 13px;
}

.editor-actions {
  display: flex;
  gap: 8px;
}

.sql-editor {
  :deep(.el-textarea__inner) {
    font-family: var(--app-font-mono, ui-monospace, SFMono-Regular, Menlo, Consolas, monospace);
    font-size: 13px;
    line-height: 1.6;
    border-radius: 0;
    box-shadow: none;
    resize: vertical;
  }
}

.editor-hint {
  padding: 8px 12px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color-blank);
}

.console-result {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  overflow: hidden;
}

.result-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.backup-text {
  word-break: break-all;
}

.result-alert {
  margin: 8px 12px;
}

.confirm-sql {
  margin: 12px 0;
  padding: 8px;
  max-height: 160px;
  overflow: auto;
  font-family: var(--app-font-mono, ui-monospace, SFMono-Regular, Menlo, Consolas, monospace);
  font-size: 12px;
  line-height: 1.5;
  background: var(--el-fill-color-lighter);
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-all;
}

.history-footer {
  display: flex;
  justify-content: flex-end;
  padding-top: 12px;
}

// ==================== 响应式 ====================

@media screen and (max-width: 1400px) {
  .browse-layout {
    grid-template-columns: 220px minmax(0, 1fr) 240px;
  }
}

@media screen and (max-width: 1200px) {
  .browse-layout {
    grid-template-columns: 220px minmax(0, 1fr);
  }

  .column-card {
    display: none;
  }
}

@media screen and (max-width: 768px) {
  .browse-layout {
    display: block;
  }

  .table-list-card {
    margin-bottom: 12px;
  }

  .table-list-scroll {
    height: 200px;
  }

  .toolbar-actions {
    width: 100%;

    .keyword-input {
      width: 100%;
    }
  }

  .data-footer {
    flex-direction: column;
    align-items: flex-start;
  }

  .data-table {
    :deep(.el-table__body-wrapper) {
      overflow-x: auto;
    }
  }
}
</style>
