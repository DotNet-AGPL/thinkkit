<template>
  <div class="entity-meta-container list-page">
    <!-- 搜索表单 -->
    <el-card class="search-card" shadow="never">
      <el-form :inline="true" :model="query" class="search-form">
        <el-form-item label="实体名称">
          <el-input
            v-model="query.entityName"
            placeholder="请输入实体名称"
            clearable
            class="search-input"
            @clear="handleReset"
            @keyup.enter="handleSearch"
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
      <el-table v-loading="loading" :data="pagedData" border stripe>
        <el-table-column prop="entityClass" label="实体类全路径" min-width="220" show-overflow-tooltip />
        <el-table-column prop="entityName" label="实体类名" min-width="130" />
        <el-table-column prop="entityDesc" label="实体描述" min-width="140" show-overflow-tooltip />
        <el-table-column prop="tableName" label="数据库表名" min-width="140" />
        <el-table-column prop="fieldName" label="字段名" min-width="120" />
        <el-table-column prop="columnName" label="数据库列名" min-width="120" />
        <el-table-column prop="fieldDesc" label="字段描述" min-width="140" show-overflow-tooltip />
        <el-table-column prop="fieldType" label="字段类型" width="100" />
        <el-table-column label="主键" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isPrimaryKey" type="success" size="small">是</el-tag>
            <el-tag v-else type="info" size="small">否</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="逻辑删除" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isLogicDelete" type="warning" size="small">是</el-tag>
            <el-tag v-else type="info" size="small">否</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fillStrategy" label="填充策略" width="110" />
      </el-table>

      <!-- 分页 - PC端 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :page-sizes="pageSizes"
          :total="filteredData.length"
          layout="total, sizes, prev, pager, next, jumper"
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
          v-for="item in pagedData"
          :key="item.id"
          class="mobile-card"
          shadow="hover"
        >
          <div class="card-header">
            <div class="card-title-row">
              <span class="card-title">{{ item.entityName }}</span>
              <div class="card-tags">
                <el-tag v-if="item.isPrimaryKey" type="success" size="small">主键</el-tag>
                <el-tag v-if="item.isLogicDelete" type="warning" size="small">逻辑删除</el-tag>
              </div>
            </div>
          </div>

          <div class="card-body">
            <div class="card-row">
              <span class="label">实体类全路径：</span>
              <span class="value">{{ item.entityClass || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">实体描述：</span>
              <span class="value">{{ item.entityDesc || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">数据库表名：</span>
              <span class="value">{{ item.tableName || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">字段名：</span>
              <span class="value">{{ item.fieldName || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">数据库列名：</span>
              <span class="value">{{ item.columnName || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">字段描述：</span>
              <span class="value">{{ item.fieldDesc || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">字段类型：</span>
              <span class="value">{{ item.fieldType || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">填充策略：</span>
              <span class="value">{{ item.fillStrategy || '-' }}</span>
            </div>
          </div>
        </el-card>

        <!-- 移动端简化分页 -->
        <div class="mobile-pagination">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="filteredData.length"
            layout="prev, pager, next"
            :small="true"
          />
          <div class="total-info">
            共 {{ filteredData.length }} 条
          </div>
        </div>

        <!-- 空状态 -->
        <el-empty v-if="filteredData.length === 0" description="暂无数据" />
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, RefreshRight, Loading } from '@element-plus/icons-vue'
import type { EntityMetaVo } from '@/types/sysModule/entityMeta'
import { getAllEntityMeta } from '@/api/sysModule/entityMeta'
import { useResponsive } from '@/composables/useResponsive'

const { isMobile } = useResponsive()

const loading = ref(false)
const allData = ref<EntityMetaVo[]>([])
const query = reactive({ entityName: '' })

const filteredData = computed(() => {
  if (!query.entityName) return allData.value
  const keyword = query.entityName.toLowerCase()
  return allData.value.filter(item =>
    item.entityName?.toLowerCase().includes(keyword) ||
    item.entityClass?.toLowerCase().includes(keyword) ||
    item.tableName?.toLowerCase().includes(keyword)
  )
})

const page = ref(1)
const pageSize = ref(20)
const pageSizes = [10, 20, 50, 100]

const pagedData = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredData.value.slice(start, start + pageSize.value)
})

watch(filteredData, () => {
  const maxPage = Math.max(1, Math.ceil(filteredData.value.length / pageSize.value))
  if (page.value > maxPage) page.value = maxPage
})

// 搜索
const handleSearch = () => {
  page.value = 1
}

// 重置查询条件
const handleReset = () => {
  query.entityName = ''
  page.value = 1
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getAllEntityMeta()
    allData.value = Array.isArray(res) ? res : []
    page.value = 1
  } catch {
    ElMessage.error('加载实体元数据失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => loadData())
</script>

<style scoped lang="scss">
.entity-meta-container {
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

    .card-tags {
      display: flex;
      gap: 4px;
      flex-shrink: 0;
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
        min-width: 90px;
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
  .entity-meta-container {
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
