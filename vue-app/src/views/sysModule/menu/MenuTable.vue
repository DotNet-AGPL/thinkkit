<template>
  <el-table
    v-loading="loading"
    :data="menuTreeData"
    row-key="code"
    border
    default-expand-all
    :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
  >
    <el-table-column prop="name" label="菜单名称" min-width="180">
      <template #default="{ row }">
        <span class="menu-name-cell">
          <template v-if="row.icon">
            <img
              v-if="row.icon.startsWith('data:image')"
              :src="row.icon"
              class="menu-icon-img"
              alt="icon"
            />
            <el-icon v-else class="menu-icon">
              <component :is="row.icon" />
            </el-icon>
          </template>
          <span>{{ row.name }}</span>
        </span>
      </template>
    </el-table-column>

    <el-table-column prop="code" label="菜单编码" width="150" show-overflow-tooltip />

    <el-table-column prop="menuType" label="菜单类型" width="100" align="center">
      <template #default="{ row }">
        <el-tag :type="getMenuTypeType(row.menuType)">
          {{ getMenuTypeText(row.menuType) }}
        </el-tag>
      </template>
    </el-table-column>

    <el-table-column prop="path" label="路由路径" min-width="180" show-overflow-tooltip>
      <template #default="{ row }">
        <a
          v-if="row.path"
          class="path-link"
          :href="row.path"
          target="_blank"
          @click.stop.prevent="openPath(row.path)"
        >
          {{ row.path }}
        </a>
      </template>
    </el-table-column>

    <el-table-column prop="permission" label="权限标识" min-width="150" show-overflow-tooltip />

    <el-table-column prop="sort" label="排序" width="80" align="center" />

    <el-table-column prop="status" label="状态" width="80" align="center">
      <template #default="{ row }">
        <el-switch
          v-model="row.status"
          @change="(val: boolean) => emit('statusChange', row, val)"
        />
      </template>
    </el-table-column>

    <el-table-column label="操作" width="250" fixed="right">
      <template #default="{ row }">
        <el-button type="primary" link @click="emit('addChild', row)">
          <el-icon><Plus /></el-icon>新增
        </el-button>
        <el-button type="primary" link @click="emit('edit', row)">
          <el-icon><Edit /></el-icon>编辑
        </el-button>
        <el-tooltip content="存在子菜单，请先删除子菜单" :disabled="!row.children?.length">
          <span>
            <el-button type="danger" link :disabled="!!row.children?.length" @click="emit('delete', row)">
              <el-icon><Delete /></el-icon>删除
            </el-button>
          </span>
        </el-tooltip>
      </template>
    </el-table-column>
  </el-table>
</template>

<script setup lang="ts">
import { Plus, Edit, Delete } from '@element-plus/icons-vue'
import type { MenuManageVo, MenuType } from '@/types/sysModule/menu'
import { appConfig } from '@/config'

defineProps<{
  loading: boolean
  menuTreeData: MenuManageVo.Menu[]
  getMenuTypeText: (type: MenuType) => string
  getMenuTypeType: (type: MenuType) => string
}>()

const emit = defineEmits<{
  addChild: [row: MenuManageVo.Menu]
  edit: [row: MenuManageVo.Menu]
  delete: [row: MenuManageVo.Menu]
  statusChange: [row: MenuManageVo.Menu, status: boolean]
}>()

const openPath = (path: string) => {
  if (/^https?:\/\//.test(path)) {
    window.open(path, '_blank')
    return
  }
  const fullPath = appConfig.appBase + path.replace(/^\//, '')
  window.open(fullPath, '_blank')
}
</script>

<style scoped lang="scss">
.path-link {
  color: var(--el-color-primary);
  text-decoration: none;
  cursor: pointer;

  &:hover {
    text-decoration: underline;
  }
}

.menu-name-cell {
  display: inline-flex;
  align-items: center;
}

.menu-icon {
  margin-right: 8px;
  font-size: 16px !important;
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}

.menu-icon-img {
  width: 16px;
  height: 16px;
  margin-right: 8px;
  flex-shrink: 0;
  object-fit: contain;
}
</style>
