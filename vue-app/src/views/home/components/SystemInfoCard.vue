<template>
  <div class="server-info-entry" @click="openDialog">
    <div class="entry-icon">
      <el-icon><Monitor /></el-icon>
    </div>
    <div class="entry-text">
      <span class="entry-title">服务端信息</span>
      <span class="entry-desc">查看服务器运行状态与环境（仅管理员）</span>
    </div>
    <el-icon class="entry-arrow"><ArrowRight /></el-icon>
  </div>

  <el-dialog
    v-model="detailVisible"
    title="服务端信息"
    width="70%"
    center
    align-center
    :close-on-click-modal="false"
    destroy-on-close
  >
    <div class="dialog-scroll-outer">
      <div class="dialog-scroll-inner">
        <el-skeleton v-if="loading" :rows="6" animated />

        <el-alert
          v-else-if="error"
          :title="error"
          type="error"
          show-icon
          :closable="false"
        />

        <template v-else-if="system">
          <div class="info-group">
            <div class="group-title">主机信息</div>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="机器名称">{{ system.machineName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="操作系统">{{ system.osVersion || '-' }}</el-descriptions-item>
              <el-descriptions-item label="系统架构">{{ system.osArchitecture || '-' }}</el-descriptions-item>
              <el-descriptions-item label="处理器标识">{{ system.processorIdentifier || '-' }}</el-descriptions-item>
              <el-descriptions-item label="处理器核心">{{ system.processorCount }}</el-descriptions-item>
              <el-descriptions-item label="时区">{{ system.timeZone || '-' }}</el-descriptions-item>
              <el-descriptions-item label="主机启动时间">{{ formatDateTime(system.hostBootTime) }}</el-descriptions-item>
              <el-descriptions-item label="主机运行时长">{{ formatSeconds(system.hostUptimeSeconds) }}</el-descriptions-item>
            </el-descriptions>
          </div>

          <div class="info-group">
            <div class="group-title">磁盘信息</div>
            <el-empty v-if="!system.disks || system.disks.length === 0" description="未获取到磁盘信息" :image-size="60" />
            <el-table v-else :data="system.disks" border size="small" class="disk-table">
              <el-table-column prop="name" label="盘符" width="80" />
              <el-table-column prop="volumeLabel" label="卷标" min-width="100">
                <template #default="{ row }">{{ row.volumeLabel || '-' }}</template>
              </el-table-column>
              <el-table-column prop="driveFormat" label="文件系统" width="100" />
              <el-table-column label="总容量" width="100">
                <template #default="{ row }">{{ formatBytes(row.totalBytes) }}</template>
              </el-table-column>
              <el-table-column label="已用" width="100">
                <template #default="{ row }">{{ formatBytes(row.usedBytes) }}</template>
              </el-table-column>
              <el-table-column label="可用" width="100">
                <template #default="{ row }">{{ formatBytes(row.freeBytes) }}</template>
              </el-table-column>
              <el-table-column label="使用率" min-width="160">
                <template #default="{ row }">
                  <el-progress :percentage="row.usagePercent" :stroke-width="10" />
                </template>
              </el-table-column>
            </el-table>
          </div>

          <div class="info-group">
            <div class="group-title">应用信息</div>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="应用版本">{{ system.appVersion || '-' }}</el-descriptions-item>
              <el-descriptions-item label="运行环境">{{ system.environmentName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="运行时版本">{{ system.runtimeVersion || '-' }}</el-descriptions-item>
              <el-descriptions-item label="运行时描述">{{ system.frameworkDescription || '-' }}</el-descriptions-item>
              <el-descriptions-item label="进程架构">{{ system.processArchitecture || '-' }}</el-descriptions-item>
              <el-descriptions-item label="进程启动时间">{{ formatDateTime(system.processStartTime) }}</el-descriptions-item>
              <el-descriptions-item label="进程运行时长">{{ formatSeconds(system.processUptimeSeconds) }}</el-descriptions-item>
              <el-descriptions-item label="线程数">{{ system.threadCount }}</el-descriptions-item>
              <el-descriptions-item label="工作集内存（含共享）">{{ formatBytes(system.workingSet) }}</el-descriptions-item>
              <el-descriptions-item label="私有内存（提交）">{{ formatBytes(system.privateMemory) }}</el-descriptions-item>
              <el-descriptions-item label="托管堆内存">{{ formatBytes(system.managedMemory) }}</el-descriptions-item>
              <el-descriptions-item label="可用内存上限（GC）">{{ formatBytes(system.gcAvailableMemory) }}</el-descriptions-item>
              <el-descriptions-item label="数据库">{{ system.dbProvider || '-' }}</el-descriptions-item>
              <el-descriptions-item label="应用根目录">{{ system.baseDirectory || '-' }}</el-descriptions-item>
              <el-descriptions-item label="文件存储目录">{{ system.storagePath || '-' }}</el-descriptions-item>
            </el-descriptions>
          </div>

          <div v-if="containerEnvItems.length" class="info-group">
            <div class="group-title">运行参数</div>
            <el-descriptions :column="2" border>
              <el-descriptions-item
                v-for="item in containerEnvItems"
                :key="item.label"
                :label="item.label"
              >
                {{ item.value }}
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </template>
      </div>
    </div>

    <template #footer>
      <el-button :loading="loading" @click="loadSystemInfo">
        <el-icon><Refresh /></el-icon>
        刷新
      </el-button>
      <el-button type="primary" @click="detailVisible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ArrowRight, Monitor, Refresh } from '@element-plus/icons-vue'
import { getSystemInfo, type SystemInfoVo } from '@/api/sysModule/systemInfo'

const detailVisible = ref(false)
const loading = ref(false)
const error = ref('')
const system = ref<SystemInfoVo | null>(null)

// 运行参数：白名单环境变量，按 key-value 展示，仅显示有值项
const containerEnvItems = computed(() =>
  Object.entries(system.value?.containerEnv ?? {})
    .filter(([, value]) => value != null && value !== '')
    .map(([label, value]) => ({ label, value: value as string }))
)

const formatDateTime = (value?: string | null) => {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 19)
}

const formatSeconds = (seconds?: number | null) => {
  if (seconds == null || seconds < 0) return '-'
  const d = Math.floor(seconds / 86400)
  const h = Math.floor((seconds % 86400) / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  const s = seconds % 60

  if (d > 0) return `${d}天 ${h}小时 ${m}分`
  if (h > 0) return `${h}小时 ${m}分`
  if (m > 0) return `${m}分 ${s}秒`
  return `${s}秒`
}

const formatBytes = (bytes?: number) => {
  if (bytes == null || bytes <= 0) return '0 MB'
  const gb = bytes / 1024 / 1024 / 1024
  if (gb >= 1) return `${gb.toFixed(2)} GB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

const loadSystemInfo = async () => {
  loading.value = true
  error.value = ''
  try {
    system.value = await getSystemInfo()
  } catch (e) {
    console.error('加载系统信息失败:', e)
    system.value = null
    error.value = '加载服务端信息失败，可能登录状态已过期，请重新登录后重试。'
  } finally {
    loading.value = false
  }
}

const openDialog = () => {
  detailVisible.value = true
  if (!system.value) {
    loadSystemInfo()
  }
}
</script>

<style scoped lang="scss">
@use '@/styles/variables.scss' as *;

.server-info-entry {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  background: var(--el-color-white);
  border-radius: 12px;
  border: 1px solid var(--app-menu-border);
  box-shadow: $card-shadow;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 20px rgba(0, 0, 0, 0.1);
  }

  .entry-icon {
    flex-shrink: 0;
    width: 44px;
    height: 44px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: $brand-gradient;
    color: var(--el-color-white);
    font-size: 22px;
  }

  .entry-text {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;

    .entry-title {
      font-size: 15px;
      font-weight: 600;
      color: var(--el-text-color-primary);
    }

    .entry-desc {
      font-size: 12px;
      color: var(--el-text-color-secondary);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .entry-arrow {
    flex-shrink: 0;
    color: var(--el-text-color-placeholder);
  }
}

.dialog-scroll-outer {
  max-height: 60vh;
  overflow-y: auto;
  overflow-x: hidden;

  .dialog-scroll-inner {
    padding-right: 8px;
  }
}

.info-group {
  margin-bottom: 20px;

  &:last-child {
    margin-bottom: 0;
  }

  .group-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--el-text-color-primary);
    padding-left: 10px;
    border-left: 3px solid var(--el-color-primary);
    margin-bottom: 12px;
  }

  .disk-table {
    width: 100%;
  }
}
</style>
