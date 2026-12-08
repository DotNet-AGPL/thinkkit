<template>
  <div v-loading="loading" class="mobile-menu-list">
    <template v-if="flatMenuList.length > 0">
      <div
        v-for="item in flatMenuList"
        :key="item.code"
        class="mobile-menu-card"
        :style="{ marginLeft: item._level * 12 + 'px' }"
      >
        <!-- 层级连接线 -->
        <div v-if="item._level > 0" class="level-line" :style="{ left: -12 + 'px' }"></div>

        <!-- 卡片头部 -->
        <div class="card-header-row">
          <!-- 展开/折叠按钮 -->
          <div
            v-if="item._hasChildren"
            class="expand-btn"
            @click="emit('toggleExpand', item)"
          >
            <el-icon :class="{ 'is-expanded': item._expanded }">
              <ArrowRight />
            </el-icon>
          </div>
          <div v-else class="expand-placeholder"></div>

          <!-- 菜单图标 -->
          <template v-if="item.icon">
            <div class="menu-icon-wrapper">
              <img
                v-if="item.icon.startsWith('data:image')"
                :src="item.icon"
                class="menu-icon-img"
                alt="icon"
              />
              <el-icon v-else class="menu-icon">
                <component :is="item.icon" />
              </el-icon>
            </div>
          </template>

          <!-- 菜单名称 -->
          <div class="menu-name">{{ item.name }}</div>

          <!-- 类型标签 -->
          <el-tag :type="getMenuTypeType(item.menuType)" size="small">
            {{ getMenuTypeText(item.menuType) }}
          </el-tag>

          <!-- 操作按钮 -->
          <div class="card-actions">
            <el-button type="primary" size="small" circle @click.stop="emit('addChild', item)">
              <el-icon><Plus /></el-icon>
            </el-button>
            <el-button type="primary" size="small" circle @click.stop="emit('edit', item)">
              <el-icon><Edit /></el-icon>
            </el-button>
            <el-button
              type="danger"
              size="small"
              circle
              :disabled="!!item._hasChildren"
              @click.stop="emit('delete', item)"
            >
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </div>

        <!-- 卡片详情 -->
        <div class="card-detail">
          <div class="detail-row">
            <span class="detail-label">菜单编码：</span>
            <span class="detail-value">{{ item.code || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">路由路径：</span>
            <span class="detail-value">{{ item.path || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">权限标识：</span>
            <span class="detail-value">{{ item.permission || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">排序：</span>
            <span class="detail-value">{{ item.sort }}</span>
          </div>
        </div>

        <!-- 卡片底部 -->
        <div class="card-footer-row">
          <span class="status-label">状态：</span>
          <el-switch
            v-model="item.status"
            size="small"
            @change="(val: boolean) => emit('statusChange', item, val)"
          />
          <span :class="['status-text', item.status ? 'enabled' : 'disabled']">
            {{ item.status ? '启用' : '禁用' }}
          </span>
        </div>
      </div>
    </template>

    <el-empty v-else description="暂无数据" />
  </div>
</template>

<script setup lang="ts">
import { Plus, Edit, Delete, ArrowRight } from '@element-plus/icons-vue'
import type { MenuManageVo, MenuType } from '@/types/sysModule/menu'
import type { FlatMenuItem } from '@/composables/useMenuManage'

defineProps<{
  loading: boolean
  flatMenuList: FlatMenuItem[]
  getMenuTypeText: (type: MenuType) => string
  getMenuTypeType: (type: MenuType) => string
}>()

const emit = defineEmits<{
  toggleExpand: [item: FlatMenuItem]
  addChild: [row: MenuManageVo.Menu]
  edit: [row: MenuManageVo.Menu]
  delete: [row: MenuManageVo.Menu]
  statusChange: [row: MenuManageVo.Menu, status: boolean]
}>()
</script>

<style scoped lang="scss">
.mobile-menu-list {
  padding: 12px;
}

.mobile-menu-card {
  position: relative;
  background: var(--el-color-white);
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
  margin-bottom: 10px;
  overflow: hidden;

  .level-line {
    position: absolute;
    top: 0;
    bottom: 0;
    width: 1px;
    background: var(--el-border-color);
  }
}

.card-header-row {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  background: var(--el-fill-color-lighter);
  border-bottom: 1px solid var(--el-fill-color-light);
  gap: 8px;
}

.expand-btn {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;

  .el-icon {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    transition: transform 0.2s;

    &.is-expanded {
      transform: rotate(90deg);
    }
  }
}

.expand-placeholder {
  width: 20px;
  flex-shrink: 0;
}

.menu-icon-wrapper {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  .menu-icon {
    font-size: 16px;
    color: var(--el-text-color-regular);
  }

  .menu-icon-img {
    width: 16px;
    height: 16px;
    object-fit: contain;
  }

  .menu-icon-empty {
    width: 16px;
    height: 16px;
  }
}

.menu-name {
  flex: 1;
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-actions {
  display: flex;
  gap: 4px;
  flex-shrink: 0;

  .el-button.is-circle {
    width: 26px;
    height: 26px;
    padding: 0;
  }
}

.card-detail {
  padding: 10px 12px;
  background: var(--el-color-white);
}

.detail-row {
  display: flex;
  align-items: flex-start;
  margin-bottom: 6px;
  font-size: 13px;
  line-height: 1.5;

  &:last-child {
    margin-bottom: 0;
  }

  .detail-label {
    color: var(--el-text-color-secondary);
    flex-shrink: 0;
    min-width: 70px;
  }

  .detail-value {
    color: var(--el-text-color-primary);
    word-break: break-all;
    flex: 1;
  }
}

.card-footer-row {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  background: var(--el-fill-color-lighter);
  border-top: 1px solid var(--el-fill-color-light);
  gap: 8px;

  .status-label {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .status-text {
    font-size: 13px;

    &.enabled {
      color: var(--el-color-success);
    }

    &.disabled {
      color: var(--el-text-color-secondary);
    }
  }
}
</style>
