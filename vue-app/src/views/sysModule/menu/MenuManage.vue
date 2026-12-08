<template>
  <div class="menu-manage-container">
    <el-card class="menu-table-card">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span class="card-title">菜单管理</span>
            <el-input
              v-model="searchKeyword"
              placeholder="搜索菜单名称/编码/权限标识/路由路径"
              prefix-icon="Search"
              clearable
              class="search-input"
              @input="handleSearch"
            />
            <el-select
              v-model="statusFilter"
              placeholder="状态筛选"
              clearable
              class="status-filter"
              @change="handleSearch"
            >
              <el-option label="启用" :value="true" />
              <el-option label="禁用" :value="false" />
            </el-select>
          </div>
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            <span v-if="!isMobile">新增菜单</span>
          </el-button>
        </div>
      </template>

      <!-- PC端表格 -->
      <MenuTable
        v-if="!isMobile"
        :loading="loading"
        :menu-tree-data="menuTreeData"
        :get-menu-type-text="getMenuTypeText"
        :get-menu-type-type="getMenuTypeType"
        @add-child="handleAddChild"
        @edit="handleEdit"
        @delete="handleDelete"
        @status-change="handleStatusChange"
      />

      <!-- 移动端卡片列表 -->
      <MenuMobileCard
        v-else
        :loading="loading"
        :flat-menu-list="flatMenuList"
        :get-menu-type-text="getMenuTypeText"
        :get-menu-type-type="getMenuTypeType"
        @toggle-expand="toggleExpand"
        @add-child="handleAddChild"
        @edit="handleEdit"
        @delete="handleDelete"
        @status-change="handleStatusChange"
      />
    </el-card>

    <!-- 新增/编辑对话框 -->
    <MenuFormDialog
      v-model:visible="dialogVisible"
      :dialog-title="dialogTitle"
      :form-data="formData"
      :form-rules="formRules"
      :menu-tree-options="menuTreeOptions"
      :submit-loading="submitLoading"
      :is-edit="isEdit"
      @cancel="dialogVisible = false"
      @submit="handleSubmit"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { useResponsive } from '@/composables/useResponsive'
import { useMenuManage } from '@/composables/useMenuManage'
import MenuTable from './MenuTable.vue'
import MenuMobileCard from './MenuMobileCard.vue'
import MenuFormDialog from './MenuFormDialog.vue'

const { isMobile } = useResponsive()

const {
  loading,
  submitLoading,
  menuTreeData,
  flatMenuList,
  dialogVisible,
  dialogTitle,
  formData,
  menuTreeOptions,
  formRules,
  searchKeyword,
  statusFilter,
  isEdit,
  loadMenuTree,
  toggleExpand,
  handleAdd,
  handleAddChild,
  handleEdit,
  handleDelete,
  handleStatusChange,
  handleSubmit,
  handleSearch,
  getMenuTypeText,
  getMenuTypeType
} = useMenuManage()

onMounted(() => {
  loadMenuTree()
})
</script>

<style scoped lang="scss">
.menu-manage-container {
  padding: 20px;

  @media screen and (max-width: 768px) {
    padding: 12px;
  }
}

.menu-table-card {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
    }

    .search-input {
      width: 300px;
      margin-left: 16px;
    }

    .status-filter {
      width: 120px;
      margin-left: 12px;
    }

    .card-title {
      font-size: 16px;
      font-weight: 600;
      color: var(--el-text-color-primary);

      @media screen and (max-width: 768px) {
        font-size: 15px;
      }
    }
  }

  :deep(.el-card__body) {
    padding: 0;
  }
}
</style>