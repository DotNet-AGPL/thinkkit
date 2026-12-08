<template>
  <el-card class="notice-board" shadow="never">
    <template #header>
      <div class="board-header">
        <span class="board-title">
          <el-icon><Bell /></el-icon>
          系统公告
        </span>
        <div class="board-right">
          <el-button link type="primary" size="small" @click="allVisible = true">查看全部</el-button>
        </div>
      </div>
    </template>

    <div class="board-body">
      <el-skeleton v-if="loading" :rows="5" animated />

      <el-empty v-else-if="notices.length === 0" description="暂无公告" :image-size="80" />

      <ul v-else class="notice-list">
        <li
          v-for="notice in notices"
          :key="notice.id"
          class="notice-item"
          :class="{ 'is-important': notice.level === 'IMPORTANT', 'is-expanded': expandedId === notice.id }"
        >
          <div class="notice-row" @click="toggle(notice)">
            <div class="notice-main">
              <el-tag v-if="notice.isTop" size="small" effect="dark" type="danger" class="top-tag">
                置顶
              </el-tag>
              <el-tag size="small" :type="typeMeta(notice.noticeType).tag" class="type-tag">
                {{ typeMeta(notice.noticeType).label }}
              </el-tag>
              <span class="notice-title">{{ notice.title }}</span>
            </div>
            <div class="notice-right">
              <span class="notice-time">{{ formatNoticeTime(notice.publishTime) }}</span>
              <el-icon class="notice-caret"><ArrowDown /></el-icon>
            </div>
          </div>
          <div v-if="expandedId === notice.id" class="notice-detail">{{ notice.content }}</div>
        </li>
      </ul>
    </div>
  </el-card>

  <NoticeAllDialog v-model="allVisible" />
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Bell, ArrowDown } from '@element-plus/icons-vue'
import { getPublishedNotices } from '@/api/notice/noticePortal'
import type { PortalNotice } from '@/types/notice/noticePortal'
import { typeMeta, formatNoticeTime } from './noticeMeta'
import NoticeAllDialog from './NoticeAllDialog.vue'

const loading = ref(true)
const notices = ref<PortalNotice[]>([])

const expandedId = ref<number | null>(null)
const allVisible = ref(false)

const toggle = (notice: PortalNotice) => {
  expandedId.value = expandedId.value === notice.id ? null : notice.id
}

const loadNotices = async () => {
  loading.value = true
  try {
    notices.value = await getPublishedNotices(8)
  } catch (error) {
    console.error('加载公告失败:', error)
    notices.value = []
  } finally {
    loading.value = false
  }
}

onMounted(loadNotices)
</script>

<style scoped lang="scss">
@use '@/styles/variables.scss' as *;

.notice-board {
  height: 100%;

  :deep(.el-card__header) {
    padding: 16px 20px;
  }

  :deep(.el-card__body) {
    padding: 8px 20px 12px;
  }

  .board-header {
    display: flex;
    align-items: center;
    justify-content: space-between;

    .board-title {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      font-size: 16px;
      font-weight: 600;
      color: var(--el-text-color-primary);

      .el-icon {
        color: var(--el-color-primary);
      }
    }

    .board-right {
      display: flex;
      align-items: center;
      gap: 12px;
    }
  }

  .board-body {
    min-height: 120px;
  }

  .notice-list {
    margin: 0;
    padding: 0;
    list-style: none;

    .notice-item {
      border-bottom: 1px solid var(--app-bg-main);

      &:last-child {
        border-bottom: none;
      }

      .notice-row {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 16px;
        padding: 14px 4px;
        cursor: pointer;
        transition: background-color 0.2s ease;

        &:hover {
          background: var(--app-bg-soft);
        }
      }

      .notice-main {
        display: flex;
        align-items: center;
        gap: 8px;
        min-width: 0;
      }

      .notice-title {
        font-size: 14px;
        color: var(--el-text-color-primary);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      &.is-important .notice-title {
        font-weight: 600;
        color: var(--app-text-strong);
      }

      .notice-right {
        display: flex;
        align-items: center;
        gap: 8px;
        flex-shrink: 0;
      }

      .notice-time {
        font-size: 12px;
        color: var(--el-text-color-secondary);
        font-variant-numeric: tabular-nums;
      }

      .notice-caret {
        color: var(--el-text-color-placeholder);
        transition: transform 0.2s ease;
      }

      &.is-expanded .notice-caret {
        transform: rotate(180deg);
      }

      .notice-detail {
        max-height: 240px;
        overflow-y: auto;
        margin: 0 4px 12px;
        padding: 12px 14px;
        background: var(--app-bg-soft);
        border-radius: 8px;
        font-size: 13px;
        line-height: 1.8;
        color: var(--el-text-color-regular);
        white-space: pre-wrap;
        word-break: break-word;
        animation: notice-expand 0.2s ease;
      }
    }
  }
}

@keyframes notice-expand {
  from {
    opacity: 0;
    transform: translateY(-4px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media screen and (max-width: 768px) {
  .notice-list .notice-item {
    .notice-row {
      flex-direction: column;
      align-items: flex-start;
      gap: 6px;
    }

    .notice-main {
      width: 100%;
    }

    .notice-title {
      white-space: normal;
    }

    .notice-right {
      width: 100%;
      justify-content: space-between;
    }
  }
}
</style>
