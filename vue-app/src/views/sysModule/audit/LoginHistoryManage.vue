<template>
  <div class="login-history-container list-page">
    <!-- 搜索表单 -->
    <el-card class="search-card" shadow="never">
      <el-form :model="queryForm" :inline="true" class="search-form">
        <el-form-item :label="'用户名'">
          <el-autocomplete
            v-model="queryForm.username"
            :fetch-suggestions="queryUsernameSearch"
            :placeholder="'请输入用户名'"
            clearable
            class="search-input"
          />
        </el-form-item>
        <el-form-item :label="'登录状态'">
          <el-select
            v-model="queryForm.loginStatus"
            :placeholder="'请选择'"
            clearable
            class="search-input"
          >
            <el-option :label="'成功'" :value="'SUCCESS'" />
            <el-option :label="'失败'" :value="'FAILED'" />
          </el-select>
        </el-form-item>
        <el-form-item :label="'设备类型'">
          <el-select
            v-model="queryForm.deviceType"
            :placeholder="'请选择'"
            clearable
            class="search-input"
          >
            <el-option :label="'PC'" value="PC" />
            <el-option :label="'手机'" value="MOBILE" />
            <el-option :label="'平板'" value="TABLET" />
            <el-option :label="'小程序'" value="MINI_PROGRAM" />
            <el-option :label="'APP'" value="APP" />
          </el-select>
        </el-form-item>
        <el-form-item :label="'手机号'">
          <el-input
            v-model="queryForm.phone"
            :placeholder="'请输入手机号'"
            clearable
            class="search-input"
          />
        </el-form-item>
        <el-form-item :label="'登录时间'">
          <el-date-picker
            v-model="queryForm.dateRange"
            type="datetimerange"
            :range-separator="'至'"
            :start-placeholder="'开始时间'"
            :end-placeholder="'结束时间'"
            value-format="YYYY-MM-DD HH:mm:ss"
            class="search-input"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="handleReset">
            <el-icon><RefreshRight /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 数据表格 - PC端 -->
    <el-card v-if="!isMobile" class="table-card" shadow="never">
      <el-table
        v-loading="loading"
        :data="tableData"
        border
        stripe
        highlight-current-row
      >
        <el-table-column type="index" :label="'序号'" width="60" align="center" />
        <el-table-column prop="username" :label="'用户名'" min-width="120" show-overflow-tooltip />
        <el-table-column prop="phone" :label="'手机号'" min-width="120" show-overflow-tooltip />
        <el-table-column prop="loginIp" :label="'登录IP'" min-width="140" show-overflow-tooltip />
        <el-table-column prop="loginLocation" :label="'登录地点'" min-width="150" show-overflow-tooltip />
        <el-table-column prop="deviceType" :label="'设备类型'" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getDeviceTypeType(row.deviceType)" size="small">
              {{ getDeviceTypeText(row.deviceType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="browser" :label="'浏览器'" min-width="120" show-overflow-tooltip />
        <el-table-column prop="operatingSystem" :label="'操作系统'" min-width="120" show-overflow-tooltip />
        <el-table-column prop="loginStatus" :label="'登录状态'" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.loginStatus === 'SUCCESS' ? 'success' : 'danger'" size="small">
              {{ row.loginStatus === 'SUCCESS' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="failReason" :label="'失败原因'" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.failReason" class="fail-reason">{{ row.failReason }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="loginTime" :label="'登录时间'" min-width="170" show-overflow-tooltip />
        <el-table-column prop="onlineDuration" :label="'在线时长'" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.onlineDuration">{{ row.onlineDuration }}分钟</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="'操作'" width="120" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              v-if="!row.logoutTime && row.loginStatus === 'SUCCESS'"
              type="danger"
              link
              size="small"
              @click="handleForceLogout(row)"
            >
              <el-icon><CircleClose /></el-icon>强制下线
            </el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 - PC端 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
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
        >
          <div class="card-header">
            <div class="card-title-row">
              <span class="card-title">{{ item.username }}</span>
              <el-tag
                :type="item.loginStatus === 'SUCCESS' ? 'success' : 'danger'"
                size="small"
              >
                {{ item.loginStatus === 'SUCCESS' ? '成功' : '失败' }}
              </el-tag>
            </div>
          </div>
          
          <div class="card-body">
            <div class="card-row">
              <span class="label">手机号：</span>
              <span class="value">{{ item.phone || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">登录IP：</span>
              <span class="value">{{ item.loginIp }}</span>
            </div>
            <div class="card-row">
              <span class="label">登录地点：</span>
              <span class="value">{{ item.loginLocation || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">设备类型：</span>
              <span class="value">
                <el-tag :type="getDeviceTypeType(item.deviceType)" size="small">
                  {{ getDeviceTypeText(item.deviceType) }}
                </el-tag>
              </span>
            </div>
            <div class="card-row">
              <span class="label">浏览器：</span>
              <span class="value">{{ item.browser || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">操作系统：</span>
              <span class="value">{{ item.operatingSystem || '-' }}</span>
            </div>
            <div v-if="item.failReason" class="card-row fail-row">
              <span class="label">失败原因：</span>
              <span class="value fail-reason">{{ item.failReason }}</span>
            </div>
            <div class="card-row">
              <span class="label">登录时间：</span>
              <span class="value">{{ item.loginTime }}</span>
            </div>
            <div class="card-row">
              <span class="label">在线时长：</span>
              <span class="value">
                {{ item.onlineDuration ? item.onlineDuration + '分钟' : '-' }}
              </span>
            </div>
          </div>
          
          <div v-if="!item.logoutTime && item.loginStatus === 'SUCCESS'" class="card-footer">
            <el-button type="danger" size="small" @click="handleForceLogout(item)">
              <el-icon><CircleClose /></el-icon>
              强制下线
            </el-button>
          </div>
        </el-card>

        <!-- 移动端简化分页 -->
        <div class="mobile-pagination">
          <el-pagination
            v-model:current-page="pagination.pageNum"
            v-model:page-size="pagination.pageSize"
            :total="pagination.total"
            layout="prev, pager, next"
            :small="true"
            @current-change="handlePageChange"
          />
          <div class="total-info">
            共 {{ pagination.total }} 条
          </div>
        </div>

        <!-- 空状态 -->
        <el-empty v-if="tableData.length === 0" :description="'暂无数据'" />
      </template>
    </div>

    <!-- 清理历史记录对话框 -->
    <el-dialog
      v-model="cleanupDialogVisible"
      :title="'清理历史登录记录'"
      :width="isMobile ? '100%' : '500px'"
      :fullscreen="isMobile"
      destroy-on-close
    >
      <el-form :label-position="isMobile ? 'top' : 'right'" :label-width="isMobile ? '100%' : '120px'">
        <el-form-item :label="'清理日期'">
          <el-date-picker
            v-model="cleanupDate"
            type="datetime"
            :placeholder="'请选择清理日期'"
            value-format="YYYY-MM-DD HH:mm:ss"
            class="full-width"
          />
        </el-form-item>
        <el-form-item>
          <el-alert
            :title="'警告：此操作不可恢复！'"
            :description="'清理后将无法恢复，请谨慎操作'"
            type="warning"
            :closable="false"
            show-icon
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="cleanupDialogVisible = false">取消</el-button>
          <el-button type="danger" :loading="cleanupLoading" @click="confirmCleanup">
            确认清理
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, RefreshRight, CircleClose, ArrowDown, ArrowUp, Loading } from '@element-plus/icons-vue'
import type {
  LoginHistoryManageVo,
  LoginHistoryManageDto,
  QueryFormState,
  DeviceType
} from '@/types/sysModule/loginHistory'
import {
  queryLoginHistoryPage,
  getTodayStatistics,
  forceLogout,
  cleanupOldRecords,
  getUsernameSuggestions
} from '@/api/sysModule/loginHistory'
import { useResponsive } from '@/composables/useResponsive'

const { isMobile } = useResponsive()

// 搜索展开状态
const searchExpanded = ref(false)

// 加载状态
const loading = ref(false)
const cleanupLoading = ref(false)

// 表格数据
const tableData = ref<LoginHistoryManageVo.Log[]>([])

// 统计数据
const statistics = ref<Partial<LoginHistoryManageVo.Statistics>>({})

// 分页信息
const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

// 查询表单
const queryForm = reactive<QueryFormState>({
  username: '',
  phone: '',
  loginStatus: '',
  deviceType: '',
  dateRange: null
})

// 清理对话框
const cleanupDialogVisible = ref(false)
const cleanupDate = ref('')

/**
 * 获取设备类型文本
 */
const getDeviceTypeText = (type: DeviceType): string => {
  const typeMap: Record<DeviceType, string> = {
    PC: 'PC',
    MOBILE: '手机',
    TABLET: '平板',
    MINI_PROGRAM: '小程序',
    APP: 'APP'
  }
  return typeMap[type] || type
}

/**
 * 获取设备类型标签样式
 */
const getDeviceTypeType = (type: DeviceType): string => {
  const typeMap: Record<DeviceType, string> = {
    PC: 'primary',
    MOBILE: 'success',
    TABLET: 'warning',
    MINI_PROGRAM: 'danger',
    APP: 'info'
  }
  return typeMap[type] || 'info'
}

/**
 * 加载统计数据
 */
const loadStatistics = async () => {
  try {
    const res = await getTodayStatistics()
    statistics.value = res || {}
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

/**
 * 加载表格数据
 */
const loadTableData = async () => {
  loading.value = true
  try {
    const request: LoginHistoryManageDto.Query = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      username: queryForm.username || undefined,
      phone: queryForm.phone || undefined,
      loginStatus: queryForm.loginStatus === '' ? undefined : queryForm.loginStatus,
      deviceType: queryForm.deviceType || undefined,
      startTime: queryForm.dateRange?.[0],
      endTime: queryForm.dateRange?.[1]
    }

    const res = await queryLoginHistoryPage(request)
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (error) {
    console.error('加载登录历史失败:', error)
  } finally {
    loading.value = false
  }
}

/**
 * 搜索
 */
const handleSearch = () => {
  pagination.pageNum = 1
  loadTableData()
}

/**
 * 用户名搜索建议
 */
const queryUsernameSearch = async (queryString: string, cb: (suggestions: { value: string }[]) => void) => {
  if (!queryString || queryString.length < 1) {
    cb([])
    return
  }
  try {
    const suggestions = await getUsernameSuggestions(queryString)
    cb(suggestions.map(name => ({ value: name })))
  } catch (error) {
    console.error('获取用户名建议失败:', error)
    cb([])
  }
}

/**
 * 重置查询条件
 */
const handleReset = () => {
  queryForm.username = ''
  queryForm.phone = ''
  queryForm.loginStatus = ''
  queryForm.deviceType = ''
  queryForm.dateRange = null
  pagination.pageNum = 1
  loadTableData()
}

/**
 * 分页大小变化
 */
const handleSizeChange = (size: number) => {
  pagination.pageSize = size
  pagination.pageNum = 1
  loadTableData()
}

/**
 * 页码变化
 */
const handlePageChange = (page: number) => {
  pagination.pageNum = page
  loadTableData()
}

/**
 * 强制下线
 */
const handleForceLogout = async (row: LoginHistoryManageVo.Log) => {
  try {
    await ElMessageBox.confirm(
      `确定要强制下线用户 "${row.username}" 吗？`,
      '强制下线',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await forceLogout(row.id)
    ElMessage.success('强制下线成功')
    loadTableData()
  } catch (error: unknown) {
    if (error !== 'cancel') {
      console.error('强制下线失败:', error)
    }
  }
}

/**
 * 确认清理
 */
const confirmCleanup = async () => {
  if (!cleanupDate.value) {
    ElMessage.warning('请选择清理日期')
    return
  }

  try {
    cleanupLoading.value = true
    const count = await cleanupOldRecords(cleanupDate.value)
    ElMessage.success(`清理成功，共清理 ${count} 条记录`)
    cleanupDialogVisible.value = false
    loadTableData()
    loadStatistics()
  } catch (error) {
    console.error('清理失败:', error)
  } finally {
    cleanupLoading.value = false
  }
}

// 页面加载时获取数据
onMounted(() => {
  loadStatistics()
  loadTableData()
})
</script>

<style scoped lang="scss">
.login-history-container {
  // 响应式容器
  @media screen and (max-width: 768px) {
    padding-bottom: 20px;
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

.search-buttons {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
  padding-bottom: 16px;
}

// 表格卡片


.fail-reason {
  color: var(--el-color-danger);
}

// 分页样式


// ============================================
// 移动端卡片列表样式
// ============================================
.mobile-card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 0 12px;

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
  .card-header {
    margin-bottom: 12px;

    .card-title-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }

    .card-title {
      font-weight: 600;
      font-size: 16px;
      color: var(--el-text-color-primary);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      flex: 1;
      margin-right: 8px;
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

      &.fail-row {
        background-color: var(--el-color-danger-light-9);
        margin: 8px -12px;
        padding: 8px 12px;
        border-radius: 4px;

        .fail-reason {
          color: var(--el-color-danger);
        }
      }
    }
  }

  .card-footer {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px solid var(--el-border-color-lighter);
  }
}

// 移动端分页（PC端隐藏，移动端由media query控制）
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

// 对话框底部按钮
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;

  @media screen and (max-width: 768px) {
    flex-direction: column;

    .el-button {
      width: 100%;
    }
  }
}

// ============================================
// 响应式断点样式
// ============================================
@media screen and (max-width: 768px) {
  .login-history-container {
    padding: 12px;
    padding-bottom: 80px; // 为底部留出空间
  }

  .search-card {
    margin-bottom: 12px;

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
        width: 0; // 触发flex收缩
      }
    }

    // 修复 el-row 在移动端的间距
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

  // 隐藏PC端表格卡片
  .table-card {
    display: none;
  }

  // 移动端卡片列表统一样式
  .mobile-card-list {
    padding: 0;
    padding-bottom: 16px;

    .mobile-card {
      margin-bottom: 12px;
    }
  }

  // 移动端分页固定在底部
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
}

@media screen and (min-width: 769px) {
  // 隐藏移动端卡片列表
  .mobile-card-list {
    display: none;
  }
}

// 统计卡片样式（保留备用）
.statistics-row {
  margin-bottom: 15px;

  .el-col {
    margin-bottom: 15px;
  }
}

.stat-card {
  text-align: center;
  transition: all 0.3s;

  &:hover {
    transform: translateY(-2px);
  }

  .stat-value {
    font-size: 28px;
    font-weight: 700;
    color: var(--el-color-primary);
    margin-bottom: 8px;
  }

  .stat-label {
    font-size: 14px;
    color: var(--el-text-color-regular);
  }

  &.success .stat-value {
    color: var(--el-color-success);
  }

  &.danger .stat-value {
    color: var(--el-color-danger);
  }

  &.warning .stat-value {
    color: var(--el-color-warning);
  }

  &.info .stat-value {
    color: var(--el-text-color-secondary);
  }
}
</style>