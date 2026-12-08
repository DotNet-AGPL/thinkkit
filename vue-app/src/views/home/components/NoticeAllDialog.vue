<template>
  <el-dialog
    :model-value="modelValue"
    title="全部公告"
    width="70%"
    center
    align-center
    :close-on-click-modal="false"
    destroy-on-close
    @update:model-value="onVisibleChange"
  >
    <div class="all-search">
      <div class="search-items">
        <div class="search-item">
          <label>标题</label>
          <el-input
            v-model="query.keyword"
            placeholder="请输入标题"
            clearable
            @keyup.enter="handleSearch"
          />
        </div>
        <div class="search-item">
          <label>类型</label>
          <el-select v-model="query.noticeType" placeholder="全部" clearable>
            <el-option
              v-for="item in typeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </div>
        <div class="search-item">
          <label>日期</label>
          <el-date-picker
            v-model="query.dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 260px"
          />
        </div>
      </div>
      <div class="search-actions">
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>搜索
        </el-button>
        <el-button @click="handleReset">
          <el-icon><RefreshRight /></el-icon>重置
        </el-button>
      </div>
    </div>

    <div class="all-body">
      <el-skeleton v-if="loading" :rows="6" animated />
      <el-empty v-else-if="list.length === 0" description="暂无公告" :image-size="80" />
      <ul v-else class="all-list">
        <li
          v-for="notice in list"
          :key="notice.id"
          class="all-item"
          :class="{ 'is-important': notice.level === 'IMPORTANT', 'is-expanded': expandedId === notice.id }"
        >
          <div class="all-row" @click="toggle(notice)">
            <div class="item-main">
              <el-tag v-if="notice.isTop" size="small" effect="dark" type="danger" class="top-tag">
                置顶
              </el-tag>
              <el-tag size="small" :type="typeMeta(notice.noticeType).tag" class="type-tag">
                {{ typeMeta(notice.noticeType).label }}
              </el-tag>
              <span class="item-title">{{ notice.title }}</span>
            </div>
            <div class="item-right">
              <span class="item-time">{{ formatNoticeTime(notice.publishTime) }}</span>
              <el-icon class="item-caret"><ArrowDown /></el-icon>
            </div>
          </div>
          <div v-if="expandedId === notice.id" class="item-detail">{{ notice.content }}</div>
        </li>
      </ul>
    </div>

    <div class="all-pagination">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="onSizeChange"
        @current-change="fetchData"
      />
    </div>
  </el-dialog>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { Search, RefreshRight, ArrowDown } from '@element-plus/icons-vue'
import { getPublishedNoticesPage } from '@/api/notice/noticePortal'
import type { PortalNotice } from '@/types/notice/noticePortal'
import { TYPE_META, typeMeta, formatNoticeTime } from './noticeMeta'

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const typeOptions = Object.entries(TYPE_META).map(([value, meta]) => ({ value, label: meta.label }))

const loading = ref(false)
const list = ref<PortalNotice[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const expandedId = ref<number | null>(null)

const query = reactive({
  keyword: '',
  noticeType: undefined as string | undefined,
  dateRange: null as [string, string] | null
})

const toggle = (notice: PortalNotice) => {
  expandedId.value = expandedId.value === notice.id ? null : notice.id
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getPublishedNoticesPage({
      page: page.value,
      size: size.value,
      keyword: query.keyword || undefined,
      noticeType: query.noticeType || undefined,
      startDate: query.dateRange?.[0],
      endDate: query.dateRange?.[1]
    })
    list.value = res.records
    total.value = res.total
    expandedId.value = null
  } catch (error) {
    console.error('加载公告失败:', error)
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  page.value = 1
  fetchData()
}

const handleReset = () => {
  query.keyword = ''
  query.noticeType = undefined
  query.dateRange = null
  handleSearch()
}

const onVisibleChange = (value: boolean) => {
  emit('update:modelValue', value)
}

const onSizeChange = () => {
  page.value = 1
  fetchData()
}

watch(
  () => props.modelValue,
  (value) => {
    if (value) {
      handleReset()
    }
  }
)
</script>

<style scoped lang="scss">
.all-search {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding-bottom: 16px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--app-bg-main);

  .search-items {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
  }

  .search-item {
    display: flex;
    align-items: center;
    gap: 8px;

    label {
      flex-shrink: 0;
      font-size: 14px;
      color: var(--el-text-color-regular);
      white-space: nowrap;
    }

    .el-input,
    .el-select {
      width: 180px;
    }
  }

  .search-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }
}

.all-body {
  min-height: 160px;
}

.all-list {
  margin: 0;
  padding: 0;
  list-style: none;

  .all-item {
    border-bottom: 1px solid var(--app-bg-main);

    &:last-child {
      border-bottom: none;
    }

    .all-row {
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

    .item-main {
      display: flex;
      align-items: center;
      gap: 8px;
      min-width: 0;
    }

    .item-title {
      font-size: 14px;
      color: var(--el-text-color-primary);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    &.is-important .item-title {
      font-weight: 600;
      color: var(--app-text-strong);
    }

    .item-right {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-shrink: 0;
    }

    .item-time {
      font-size: 12px;
      color: var(--el-text-color-secondary);
      font-variant-numeric: tabular-nums;
    }

    .item-caret {
      color: var(--el-text-color-placeholder);
      transition: transform 0.2s ease;
    }

    &.is-expanded .item-caret {
      transform: rotate(180deg);
    }

    .item-detail {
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

.all-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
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
  .all-list .all-item {
    .all-row {
      flex-direction: column;
      align-items: flex-start;
      gap: 6px;
    }

    .item-main {
      width: 100%;
    }

    .item-title {
      white-space: normal;
    }

    .item-right {
      width: 100%;
      justify-content: space-between;
    }
  }
}
</style>
