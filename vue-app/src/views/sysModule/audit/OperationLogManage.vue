<template>
  <div class="operation-log-container list-page">
    <!-- 搜索表单 -->
    <el-card class="search-card" shadow="never">
      <el-form :model="queryForm" :inline="true" class="search-form">
        <el-form-item label="操作类型">
          <el-select
            v-model="queryForm.operationType"
            placeholder="请选择"
            clearable
            class="search-input"
          >
            <el-option
              v-for="item in operationTypes"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="搜索">
          <el-input
            v-model="queryForm.keyword"
            placeholder="操作人/表名/描述"
            clearable
            class="search-input"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="操作时间">
          <el-date-picker
            v-model="queryForm.dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            class="search-input"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>搜索
          </el-button>
          <el-button @click="handleReset">
            <el-icon><RefreshRight /></el-icon>重置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- PC端表格 -->
    <el-card v-if="!isMobile" class="table-card" shadow="never">
      <el-table
        v-loading="loading"
        :data="tableData"
        border
        stripe
        highlight-current-row
        @row-click="handleRowClick"
      >
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column label="操作类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getOperationTypeType(row.operationType)" size="small">
              {{ getOperationTypeLabel(row.operationType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operationDesc" label="操作描述" min-width="150" show-overflow-tooltip />
        <el-table-column prop="targetTable" label="目标表" min-width="120" show-overflow-tooltip />
        <el-table-column prop="targetRecordName" label="目标记录" min-width="120" show-overflow-tooltip />
        <el-table-column prop="operatorName" label="操作人" width="100" />
        <el-table-column prop="ipAddress" label="IP地址" width="130" />
        <el-table-column label="执行时长" width="100" align="center">
          <template #default="{ row }">
            <el-tag
              :type="getExecutionTimeType(row.executionTime)"
              size="small"
              effect="plain"
            >
              {{ row.executionTime }}毫秒
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="操作时间" width="170" />
        <el-table-column label="操作" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click.stop="handleViewDetail(row)">
              <el-icon><View /></el-icon>详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- PC端分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <!-- 移动端卡片列表 -->
    <div v-else class="mobile-card-list">
      <div v-if="loading" class="loading-wrapper">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>加载中...</span>
      </div>
      
      <template v-else>
        <el-card
          v-for="item in tableData"
          :key="item.id"
          class="mobile-card"
          shadow="hover"
          @click="handleViewDetail(item)"
        >
          <div class="card-header">
            <div class="card-title-row">
              <el-tag :type="getOperationTypeType(item.operationType)" size="small">
                {{ getOperationTypeLabel(item.operationType) }}
              </el-tag>
            </div>
          </div>
          
          <div class="card-body">
            <div class="card-row">
              <span class="label">操作描述：</span>
              <span class="value">{{ item.operationDesc || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">目标表：</span>
              <span class="value">{{ item.targetTable || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">目标记录：</span>
              <span class="value">{{ item.targetRecordName || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">操作人：</span>
              <span class="value">{{ item.operatorName || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">IP地址：</span>
              <span class="value">{{ item.ipAddress || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">执行时长：</span>
              <span class="value">
                <el-tag :type="getExecutionTimeType(item.executionTime)" size="small" effect="plain">
                  {{ item.executionTime }}毫秒
                </el-tag>
              </span>
            </div>
            <div class="card-row">
              <span class="label">操作时间：</span>
              <span class="value">{{ item.createTime }}</span>
            </div>
          </div>
        </el-card>

        <!-- 移动端分页 -->
        <div class="mobile-pagination">
          <el-pagination
            v-model:current-page="pagination.current"
            :page-size="pagination.size"
            :total="pagination.total"
            layout="prev, pager, next"
            :small="true"
            @current-change="handlePageChange"
          />
          <div class="total-info">总计 {{ pagination.total }} 条记录</div>
        </div>

        <!-- 空状态 -->
        <el-empty v-if="tableData.length === 0" description="暂无数据" />
      </template>
    </div>

    <!-- 详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="操作记录 - 详情"
      :width="isMobile ? '100%' : '900px'"
      :fullscreen="isMobile"
      destroy-on-close
      class="detail-dialog"
    >
      <div v-if="currentLog" class="detail-content">
        <!-- 基本信息 -->
        <el-descriptions title="基本信息" :column="isMobile ? 1 : 3" border size="small">
          <el-descriptions-item label="操作类型">
            <el-tag :type="getOperationTypeType(currentLog.operationType)" size="small">
              {{ getOperationTypeLabel(currentLog.operationType) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="执行时长">
            <el-tag :type="getExecutionTimeType(currentLog.executionTime)" size="small" effect="plain">
              {{ currentLog.executionTime }}毫秒
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="操作描述" :span="isMobile ? 1 : 3">{{ currentLog.operationDesc || '-' }}</el-descriptions-item>
          <el-descriptions-item label="目标表">{{ currentLog.targetTable || '-' }}</el-descriptions-item>
          <el-descriptions-item label="目标记录ID">{{ currentLog.targetRecordId || '-' }}</el-descriptions-item>
          <el-descriptions-item label="目标记录名称">{{ currentLog.targetRecordName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="操作人">{{ currentLog.operatorName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="所属部门">{{ currentLog.operatorDeptName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="操作时间">{{ currentLog.createTime }}</el-descriptions-item>
        </el-descriptions>

        <!-- 请求信息 -->
        <el-descriptions title="请求信息" :column="isMobile ? 1 : 2" border size="small" class="mt-4">
          <el-descriptions-item label="请求方法">
            <el-tag :type="getMethodType(currentLog.requestMethod)" size="small">
              {{ currentLog.requestMethod }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="响应状态码">{{ currentLog.responseCode }}</el-descriptions-item>
          <el-descriptions-item label="请求URL" :span="isMobile ? 1 : 2">{{ currentLog.requestUrl }}</el-descriptions-item>
          <el-descriptions-item label="IP地址">{{ currentLog.ipAddress }}</el-descriptions-item>
          <el-descriptions-item label="操作位置">{{ currentLog.location || '-' }}</el-descriptions-item>
          <el-descriptions-item label="变更数量">{{ currentLog.changeCount || 0 }}</el-descriptions-item>
        </el-descriptions>

        <!-- 请求参数 -->
        <div v-if="currentLog.requestParams" class="detail-section">
          <div class="section-title">请求参数</div>
          <pre class="code-block">{{ formatJson(currentLog.requestParams) }}</pre>
        </div>

        <!-- 请求体 -->
        <div v-if="currentLog.requestBody" class="detail-section">
          <div class="section-title">请求体</div>
          <pre class="code-block">{{ formatJson(currentLog.requestBody) }}</pre>
        </div>

        <!-- 响应消息 -->
        <div v-if="currentLog.responseMsg" class="detail-section">
          <div class="section-title">响应消息</div>
          <pre class="code-block">{{ currentLog.responseMsg }}</pre>
        </div>

        <!-- SQL语句 -->
        <div v-if="currentLog.sqlStatement" class="detail-section">
          <div class="section-title">执行SQL</div>
          <pre class="code-block sql">{{ currentLog.sqlStatement }}</pre>
        </div>

        <!-- 变更详情 -->
        <div v-if="changeDetails.length > 0" class="detail-section">
          <div class="section-title">数据变更详情</div>
          <el-table :data="changeDetails" border size="small">
            <el-table-column prop="fieldName" label="字段名" width="120" />
            <el-table-column prop="fieldDesc" label="字段描述" width="120" />
            <el-table-column prop="oldValue" label="变更前" min-width="200" show-overflow-tooltip>
              <template #default="{ row }">
                <span class="old-value">{{ formatDateTime(row.oldValueDisplay || row.oldValue) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="newValue" label="变更后" min-width="200" show-overflow-tooltip>
              <template #default="{ row }">
                <span class="new-value">{{ formatDateTime(row.newValueDisplay || row.newValue) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="变更类型" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="getChangeTypeType(row.changeType)" size="small">
                  {{ getChangeTypeLabel(row.changeType) }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="detailDialogVisible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, RefreshRight, View, ArrowDown, ArrowUp, Loading } from '@element-plus/icons-vue'
import type {
  OperationLogManageVo,
  OperationLogQueryForm
} from '@/types/sysModule/operationLog'
import {
  getOperationLogPage,
  getOperationLogDetail,
  getOperationTypes
} from '@/api/sysModule/operationLog'
import { useResponsive } from '@/composables/useResponsive'

const { isMobile } = useResponsive()

// 搜索展开状态
const searchExpanded = ref(false)

// 加载状态
const loading = ref(false)

// 表格数据
const tableData = ref<OperationLogManageVo.Log[]>([])

// 分页信息
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

// 查询表单
const queryForm = reactive<OperationLogQueryForm>({
  operationType: '',
  targetTable: '',
  dateRange: null,
  keyword: ''
})

// 选项数据
const operationTypes = ref<OperationLogManageVo.TypeOption[]>([])

// 详情对话框
const detailDialogVisible = ref(false)
const currentLog = ref<OperationLogManageVo.Log | null>(null)
const changeDetails = ref<OperationLogManageVo.Detail[]>([])

/**
 * 获取操作类型标签
 */
const getOperationTypeLabel = (type: string): string => {
  const labelMap: Record<string, string> = {
    INSERT: '新增',
    UPDATE: '更新',
    DELETE: '删除',
    QUERY: '查询',
    IMPORT: '导入',
    EXPORT: '导出',
    LOGIN: '登录',
    LOGOUT: '登出',
    OTHER: '其他'
  }
  return labelMap[type] || type
}

/**
 * 获取操作类型标签样式
 */
const getOperationTypeType = (type: string): string => {
  const typeMap: Record<string, string> = {
    INSERT: 'success',
    UPDATE: 'primary',
    DELETE: 'danger',
    QUERY: 'info',
    IMPORT: 'warning',
    EXPORT: 'warning',
    LOGIN: 'success',
    LOGOUT: 'info',
    OTHER: ''
  }
  return typeMap[type] || ''
}

/**
 * 获取请求方法标签样式
 */
const getMethodType = (method: string): string => {
  const typeMap: Record<string, string> = {
    GET: 'success',
    POST: 'primary',
    PUT: 'warning',
    DELETE: 'danger',
    PATCH: 'info'
  }
  return typeMap[method?.toUpperCase()] || ''
}

/**
 * 获取执行时长标签样式
 */
const getExecutionTimeType = (time: number): string => {
  if (time < 100) return 'success'
  if (time < 500) return 'warning'
  return 'danger'
}

/**
 * 获取变更类型标签
 */
const getChangeTypeLabel = (type: number): string => {
  const labelMap: Record<number, string> = {
    1: '新增',
    2: '修改',
    3: '删除'
  }
  return labelMap[type] || String(type)
}

/**
 * 获取变更类型标签样式
 */
const getChangeTypeType = (type: number): string => {
  const typeMap: Record<number, string> = {
    1: 'success',
    2: 'primary',
    3: 'danger'
  }
  return typeMap[type] || ''
}

/**
 * 格式化JSON
 */
const formatJson = (json: string): string => {
  try {
    return JSON.stringify(JSON.parse(json), null, 2)
  } catch {
    return json
  }
}

/**
 * 格式化日期时间（将 ISO 8601 格式转换为友好格式）
 */
const formatDateTime = (value: string | null | undefined): string => {
  if (!value) return '-'
  // 检查是否是 ISO 8601 格式 (包含 T)
  if (value.includes('T')) {
    // 移除毫秒部分，替换 T 为空格
    return value.replace('T', ' ').replace(/\.\d+$/, '').slice(0, 19)
  }
  return value
}

/**
 * 加载表格数据
 */
const loadTableData = async () => {
  loading.value = true
  try {
    const params = {
      current: pagination.current,
      size: pagination.size,
      operationType: queryForm.operationType || undefined,
      targetTable: queryForm.targetTable || undefined,
      keyword: queryForm.keyword || undefined,
      startTime: queryForm.dateRange?.[0],
      endTime: queryForm.dateRange?.[1]
    }

    const res = await getOperationLogPage(params)
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (error) {
    console.error('加载操作记录失败:', error)
    ElMessage.error('加载操作记录失败')
  } finally {
    loading.value = false
  }
}

/**
 * 加载选项数据
 */
const loadOptions = async () => {
  try {
    const typesRes = await getOperationTypes()
    operationTypes.value = typesRes || []
  } catch (error) {
    console.error('加载选项数据失败:', error)
  }
}

/**
 * 搜索
 */
const handleSearch = () => {
  pagination.current = 1
  loadTableData()
}

/**
 * 重置查询条件
 */
const handleReset = () => {
  queryForm.operationType = ''
  queryForm.targetTable = ''
  queryForm.dateRange = null
  queryForm.keyword = ''
  searchExpanded.value = false
  pagination.current = 1
  loadTableData()
}

/**
 * 分页大小变化
 */
const handleSizeChange = (size: number) => {
  pagination.size = size
  pagination.current = 1
  loadTableData()
}

/**
 * 页码变化
 */
const handlePageChange = (page: number) => {
  pagination.current = page
  loadTableData()
}

/**
 * 行点击
 */
const handleRowClick = (row: OperationLogManageVo.Log) => {
  handleViewDetail(row)
}

/**
 * 查看详情
 */
const handleViewDetail = async (row: OperationLogManageVo.Log) => {
  try {
    const res = await getOperationLogDetail(row.code)
    currentLog.value = res.operationLog
    changeDetails.value = res.changeDetails || []
    detailDialogVisible.value = true
  } catch (error) {
    console.error('获取日志详情失败:', error)
    ElMessage.error('加载操作记录详情失败')
  }
}

// 页面加载时获取数据
onMounted(() => {
  loadOptions()
  loadTableData()
})
</script>

<style scoped lang="scss">
// 容器样式
.operation-log-container {
  @media screen and (max-width: 768px) {
    padding: 12px;
    padding-bottom: 80px;
  }
}

// 搜索表单样式


.search-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;

  .search-input {
    width: 180px;
  }

  :deep(.el-form-item) {
    margin-bottom: 16px;
    margin-right: 0;
  }

  :deep(.el-form-item__label) {
    min-width: 60px;
  }

  @media screen and (max-width: 768px) {
    .search-input {
      width: 100%;
    }
  }
}

// PC端表格卡片


// 分页样式


// ============================================
// 移动端卡片列表样式
// ============================================
.mobile-card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 0;
  padding-bottom: 16px;

  .loading-wrapper {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 40px 0;
    color: var(--el-text-color-secondary);

    .el-icon {
      font-size: 32px;
      margin-bottom: 8px;
    }
  }
}

.mobile-card {
  cursor: pointer;
  transition: all 0.3s;

  &:hover {
    transform: translateY(-2px);
  }

  .card-header {
    margin-bottom: 12px;

    .card-title-row {
      display: flex;
      align-items: center;
    }
  }

  .card-body {
    .card-row {
      display: flex;
      margin-bottom: 8px;
      font-size: 14px;
      line-height: 1.5;

      .label {
        color: var(--el-text-color-secondary);
        min-width: 80px;
        flex-shrink: 0;
      }

      .value {
        color: var(--el-text-color-primary);
        flex: 1;
        word-break: break-all;
      }
    }
  }
}

// 移动端分页样式
.mobile-pagination {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 16px 0;

  .total-info {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }
}

// 详情对话框
.detail-dialog {
  .detail-content {
    max-height: 600px;
    overflow-y: auto;

    @media screen and (max-width: 768px) {
      max-height: calc(100vh - 120px);
    }
  }

  .mt-4 {
    margin-top: 16px;
  }

  .detail-section {
    margin-top: 16px;

    .section-title {
      font-size: 16px;
      font-weight: 600;
      color: var(--el-text-color-primary);
      margin-bottom: 12px;
      padding-bottom: 8px;
      border-bottom: 1px solid var(--el-border-color-light);
    }

    .code-block {
      background-color: var(--el-fill-color-light);
      border: 1px solid var(--el-border-color-light);
      border-radius: 4px;
      padding: 12px;
      margin: 0;
      font-family: 'Consolas', 'Monaco', monospace;
      font-size: 13px;
      line-height: 1.5;
      white-space: pre-wrap;
      word-break: break-all;
      max-height: 300px;
      overflow-y: auto;

      &.sql {
        color: var(--el-color-primary);
      }
    }

    .old-value {
      color: var(--el-color-danger);
      text-decoration: line-through;
    }

    .new-value {
      color: var(--el-color-success);
      font-weight: 500;
    }
  }
}

// 对话框底部按钮
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

// ============================================
// 响应式断点样式
// ============================================
@media screen and (max-width: 768px) {
  .search-card {
    :deep(.el-card__body) {
      padding: 12px;
    }
  }

  .search-form {
    :deep(.el-form-item) {
      margin-bottom: 12px;
      width: 100%;
      display: flex;
      flex-direction: row;
      align-items: center;
      flex-wrap: nowrap;

      .el-form-item__label {
        flex-shrink: 0;
        width: auto !important;
        max-width: 80px;
        min-width: 60px;
        text-align: left;
        padding-right: 8px;
        line-height: 1.5;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .el-form-item__content {
        flex: 1;
        margin-left: 0 !important;
        width: 0;
      }
    }

    :deep(.el-row) {
      margin-left: 0 !important;
      margin-right: 0 !important;
    }

    :deep(.el-col) {
      padding-left: 0 !important;
      padding-right: 0 !important;
    }
  }

  .search-buttons {
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 8px;
    padding: 12px 0 0;
    margin-top: 8px;
    border-top: 1px solid var(--el-border-color-lighter);

    .el-button {
      flex: 1 1 auto;
      max-width: 120px;
    }
  }

  .table-card {
    display: none;
  }

  .mobile-pagination {
    position: fixed;
    bottom: 0;
    left: 0;
    right: 0;
    background: var(--el-color-white);
    padding: 12px 16px;
    box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.1);
    z-index: 100;
    display: flex;
    flex-direction: row;
    justify-content: space-between;
    align-items: center;

    .total-info {
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }
  }

  .dialog-footer {
    flex-direction: column;

    .el-button {
      width: 100%;
    }
  }
}

@media screen and (min-width: 769px) {
  .mobile-card-list {
    display: none;
  }
}
</style>