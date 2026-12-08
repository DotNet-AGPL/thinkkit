<template>
  <div class="online-user-manage list-page">
    <!-- 搜索表单 -->
    <el-card class="search-card" shadow="never">
      <el-form :model="queryForm" :inline="true" class="search-form">
        <el-form-item label="用户名">
          <el-input
            v-model="queryForm.username"
            placeholder="请输入用户名"
            clearable
            class="search-input"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input
            v-model="queryForm.phone"
            placeholder="请输入手机号"
            clearable
            class="search-input"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="设备类型">
          <el-select
            v-model="queryForm.deviceType"
            placeholder="请选择"
            clearable
            class="search-input"
          >
            <el-option label="PC" value="PC" />
            <el-option label="手机" value="MOBILE" />
            <el-option label="平板" value="TABLET" />
            <el-option label="小程序" value="MINI_PROGRAM" />
            <el-option label="APP" value="APP" />
          </el-select>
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

    <!-- 数据表格 - PC端 -->
    <el-card v-if="!isMobile" class="table-card" shadow="never">
      <el-table
        v-loading="loading"
        :data="tableData"
        stripe
        border
        highlight-current-row
      >
        <el-table-column type="index" label="排序" width="60" align="center" />
        <el-table-column prop="username" label="用户名" min-width="100" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" min-width="120" show-overflow-tooltip />
        <el-table-column prop="loginIp" label="登录IP" min-width="130" show-overflow-tooltip />
        <el-table-column prop="loginLocation" label="登录地点" min-width="140" show-overflow-tooltip />
        <el-table-column prop="deviceType" label="设备类型" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getDeviceTypeType(row.deviceType)" size="small">
              {{ getDeviceTypeText(row.deviceType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="browser" label="浏览器" min-width="130" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.browser }} {{ row.browserVersion }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="operatingSystem" label="操作系统" min-width="120" show-overflow-tooltip />
        <el-table-column prop="loginTime" label="登录时间" min-width="170" show-overflow-tooltip />
        <el-table-column prop="onlineDuration" label="在线时长" width="110" align="center">
          <template #default="{ row }">
            <span :class="{ 'long-duration': row.onlineDuration > 60 }">
              {{ formatDuration(row.onlineDuration) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="tokenExpireTime" label="Token过期" width="110" align="center">
          <template #default="{ row }">
            <el-tooltip :content="row.tokenExpireTime" placement="top">
              <span :class="{ 'expire-warning': getRemainingMinutes(row.tokenExpireTime) < 30 }">
                {{ formatRemainingTime(row.tokenExpireTime) }}
              </span>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="danger" link size="small" @click="handleForceLogout(row)">
              <el-icon><CircleClose /></el-icon>强制下线
            </el-button>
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
          :key="item.tokenId"
          class="mobile-card"
          shadow="hover"
        >
          <div class="card-header">
            <div class="card-title-row">
              <span class="card-title">{{ item.username }}</span>
              <el-tag :type="getDeviceTypeType(item.deviceType)" size="small">
                {{ getDeviceTypeText(item.deviceType) }}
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
              <span class="label">浏览器：</span>
              <span class="value">{{ item.browser }} {{ item.browserVersion }}</span>
            </div>
            <div class="card-row">
              <span class="label">操作系统：</span>
              <span class="value">{{ item.operatingSystem || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">登录时间：</span>
              <span class="value">{{ item.loginTime }}</span>
            </div>
            <div class="card-row">
              <span class="label">在线时长：</span>
              <span class="value" :class="{ 'long-duration': item.onlineDuration > 60 }">
                {{ formatDuration(item.onlineDuration) }}
              </span>
            </div>
            <div class="card-row">
              <span class="label">Token过期：</span>
              <span class="value" :class="{ 'expire-warning': getRemainingMinutes(item.tokenExpireTime) < 30 }">
                {{ formatRemainingTime(item.tokenExpireTime) }}
              </span>
            </div>
          </div>

          <div class="card-footer">
            <el-button type="danger" size="small" @click="handleForceLogout(item)">
              <el-icon><CircleClose /></el-icon>强制下线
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
        <el-empty v-if="tableData.length === 0" description="暂无数据" />
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search,
  RefreshRight,
  CircleClose,
  Loading
} from '@element-plus/icons-vue'
import type {
  OnlineUserManageVo,
  OnlineUserManageDto,
  DeviceType
} from '@/types/sysModule/onlineUser'
import {
  queryOnlineUsers,
  getOnlineUserStatistics,
  forceLogout
} from '@/api/sysModule/onlineUser'
import { useResponsive } from '@/composables/useResponsive'

const { isMobile } = useResponsive()

const loading = ref(false)
const tableData = ref<OnlineUserManageVo.User[]>([])
const statistics = ref<OnlineUserManageVo.Statistics>({
  totalCount: 0,
  pcCount: 0,
  mobileCount: 0,
  tabletCount: 0
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

const queryForm = reactive({
  username: '',
  phone: '',
  deviceType: ''
})

let refreshTimer: ReturnType<typeof setInterval> | null = null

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

const formatDuration = (minutes: number): string => {
  if (!minutes && minutes !== 0) return '-'
  if (minutes < 60) {
    return `${minutes}分钟`
  }
  const hours = Math.floor(minutes / 60)
  const mins = minutes % 60
  return mins > 0 ? `${hours}小时${mins}分钟` : `${hours}小时`
}

const getRemainingMinutes = (expireTime: string): number => {
  if (!expireTime) return 0
  const expire = new Date(expireTime).getTime()
  const now = Date.now()
  const diff = expire - now
  return diff > 0 ? Math.floor(diff / (1000 * 60)) : 0
}

const formatRemainingTime = (expireTime: string): string => {
  const minutes = getRemainingMinutes(expireTime)
  if (minutes <= 0) {
    return '已过期'
  }
  if (minutes < 60) {
    return `${minutes}分钟`
  }
  const hours = Math.floor(minutes / 60)
  const mins = minutes % 60
  return mins > 0 ? `${hours}小时${mins}分钟` : `${hours}小时`
}

const loadStatistics = async () => {
  try {
    const res = await getOnlineUserStatistics()
    statistics.value = res || {
      totalCount: 0,
      pcCount: 0,
      mobileCount: 0,
      tabletCount: 0
    }
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

const loadTableData = async () => {
  loading.value = true
  try {
    const request: OnlineUserManageDto.Query = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      username: queryForm.username || undefined,
      phone: queryForm.phone || undefined,
      deviceType: queryForm.deviceType || undefined
    }

    const res = await queryOnlineUsers(request)
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (error) {
    console.error('加载在线用户列表失败:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.pageNum = 1
  loadTableData()
}

const handleReset = () => {
  queryForm.username = ''
  queryForm.phone = ''
  queryForm.deviceType = ''
  pagination.pageNum = 1
  loadTableData()
}

const handleSizeChange = (size: number) => {
  pagination.pageSize = size
  pagination.pageNum = 1
  loadTableData()
}

const handlePageChange = (page: number) => {
  pagination.pageNum = page
  loadTableData()
}

const handleForceLogout = async (row: OnlineUserManageVo.User) => {
  try {
    await ElMessageBox.confirm(
      `确定要强制下线用户 "${row.username}" 吗？该用户将被立即退出登录。`,
      '强制下线',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger'
      }
    )

    await forceLogout(row.tokenId)
    ElMessage.success('强制下线成功')
    loadStatistics()
    loadTableData()
  } catch (error: unknown) {
    if (error !== 'cancel') {
      console.error('强制下线失败:', error)
    }
  }
}

onMounted(() => {
  loadStatistics()
  loadTableData()
  refreshTimer = setInterval(() => {
    loadStatistics()
    loadTableData()
  }, 60000)
})

onUnmounted(() => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
})
</script>

<style scoped lang="scss">
.online-user-manage {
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

// 表格卡片


// 分页样式


.long-duration {
  color: var(--el-color-warning);
  font-weight: 500;
}

.expire-warning {
  color: var(--el-color-danger);
  font-weight: 500;
}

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

// 移动端分页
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

// ============================================
// 响应式断点样式
// ============================================
@media screen and (max-width: 768px) {
  .online-user-manage {
    padding: 12px;
    padding-bottom: 80px;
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
        width: 0;
      }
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
</style>