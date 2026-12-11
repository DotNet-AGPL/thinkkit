<template>
  <el-header class="dashboard-header">
    <div class="header-left">
      <!-- 移动端菜单按钮 -->
      <div
        v-if="isMobile"
        class="mobile-menu-btn"
        @click="handleMobileMenuToggle"
      >
        <el-icon><Fold /></el-icon>
      </div>
      <h2 class="logo">{{ appTitle }}</h2>
    </div>
    <div class="header-right">
      <!-- 用户下拉菜单 -->
      <el-dropdown trigger="click" @command="handleCommand" popper-class="user-dropdown-popper">
        <span class="user-info">
          <el-avatar :size="32" class="user-avatar">
            {{ avatarText }}
          </el-avatar>
          <span class="username">{{ username }}</span>
          <el-icon><ArrowDown /></el-icon>
        </span>
        <template #dropdown>
          <div class="user-dropdown-panel">
            <!-- 用户信息头部 -->
            <div class="dropdown-header">
              <div class="header-left-info">
                <el-avatar :size="36" class="user-avatar">
                  {{ avatarText }}
                </el-avatar>
                <span class="header-username">{{ username }}</span>
              </div>
              <div class="logout-btn" @click="handleLogout">
                <span>退出登录</span>
                <el-icon><Right /></el-icon>
              </div>
            </div>
          </div>
        </template>
      </el-dropdown>
    </div>
  </el-header>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Fold, Right } from '@element-plus/icons-vue'
import { clearAuthState } from '@/utils/auth'

const appTitle = import.meta.env.VITE_APP_TITLE

defineProps<{
  isMobile?: boolean
}>()

const emit = defineEmits<{
  (e: 'command', command: string): void
  (e: 'toggleMobileMenu'): void
}>()

const router = useRouter()

// 显示名（优先昵称）
const username = ref('用户')

// 头像文字（只显示第一个字）
const avatarText = computed(() => {
  const name = username.value
  if (name && name !== '用户') {
    return name.charAt(0)
  }
  return '用'
})

// 从 localStorage 获取用户信息
onMounted(async () => {
  const userInfoStr = localStorage.getItem('userInfo')
  if (userInfoStr) {
    try {
      const userInfo = JSON.parse(userInfoStr)
      username.value = userInfo.nickname || userInfo.username || userInfo.code || '用户'
    } catch {
      username.value = '用户'
    }
  }
})

// 退出登录
async function handleLogout() {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    clearAuthState()
    router.push('/login')
    ElMessage.success('已退出登录')
  } catch {
    // 用户取消
  }
}

const handleCommand = (command: string) => {
  emit('command', command)
}

const handleMobileMenuToggle = () => {
  emit('toggleMobileMenu')
}
</script>

<style scoped lang="scss">
@use 'sass:color';
@use '@/styles/variables.scss' as *;

// 混合器
@mixin flex-center {
  display: flex;
  align-items: center;
}

@mixin flex-between {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

// 顶部导航
.dashboard-header {
  @include flex-between;
  height: $header-height;
  padding: 0 20px;
  background: var(--el-color-white);
  box-shadow: $header-shadow;
  z-index: 100;

  .header-left {
    @include flex-center;
    flex: 1;
    overflow: hidden;

    .logo {
      margin: 0 30px 0 0;
      font-size: 20px;
      font-weight: 600;
      color: var(--el-text-color-primary);
      white-space: nowrap;
      flex-shrink: 0;
    }
  }

  .header-right {
    @include flex-center;
    flex-shrink: 0;
    margin-left: 20px;
    gap: 16px;
  }
}

// 用户信息
.user-info {
  @include flex-center;
  cursor: pointer;
  padding: 6px 10px;
  border-radius: 20px;
  transition: background 0.3s;

  &:hover {
    background: var(--el-fill-color-light);
  }

  .user-avatar {
    background: $brand-gradient;
    color: var(--el-color-white);
    font-size: 14px;
    font-weight: 600;
  }

  .username {
    margin: 0 8px;
    font-size: 14px;
    color: var(--el-text-color-primary);
    font-weight: 500;
  }
}

// 移动端菜单按钮
.mobile-menu-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  margin-right: 12px;
  background: $primary-color;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;

  &:hover {
    background: color.adjust($primary-color, $lightness: -10%);
  }

  .el-icon {
    font-size: 20px;
    color: var(--el-color-white);
  }
}

// 响应式适配
@media screen and (max-width: 768px) {
  .dashboard-header {
    padding: 0 12px;

    .header-left {
      .logo {
        font-size: 16px;
        margin-right: 0;
      }
    }

    .header-right {
      margin-left: 12px;
      gap: 8px;

      .user-info {
        padding: 4px 6px;

        .username {
          display: none;
        }
      }
    }
  }
}
</style>

<!-- 全局样式 - 下拉面板 -->
<style lang="scss">
@use '@/styles/variables.scss' as *;

.user-dropdown-popper {
  padding: 0 !important;
  border-radius: 12px !important;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.12) !important;
  border: 1px solid var(--el-border-color-lighter) !important;
  min-width: 280px !important;
  
  .el-dropdown__popper-self {
    padding: 0 !important;
  }
}

.user-dropdown-panel {
  padding: 0;
  
  // 下拉头部
  .dropdown-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 16px 12px;
    border-bottom: 1px solid var(--el-fill-color-light);
    
    .header-left-info {
      display: flex;
      align-items: center;
      gap: 10px;
      
      .user-avatar {
        background: $brand-gradient;
        color: var(--el-color-white);
        font-size: 14px;
        font-weight: 600;
      }
      
      .header-username {
        font-size: 16px;
        font-weight: 500;
        color: var(--el-text-color-primary);
      }
    }
    
    .logout-btn {
      display: flex;
      align-items: center;
      gap: 4px;
      padding: 6px 12px;
      font-size: 13px;
      color: var(--el-text-color-secondary);
      cursor: pointer;
      border-radius: 4px;
      transition: all 0.2s;
      
      &:hover {
        color: $primary-color;
        background: var(--el-fill-color-light);
      }
    }
  }
  
  // 功能菜单
  .menu-section {
    padding: 8px 0;
    
    .menu-item {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 10px 16px;
      font-size: 14px;
      color: var(--el-text-color-regular);
      cursor: pointer;
      transition: all 0.2s;
      
      &:hover {
        background: var(--el-fill-color-light);
        color: $primary-color;
      }
      
      .el-icon {
        font-size: 16px;
        color: var(--el-text-color-secondary);
      }
    }
  }
}
</style>
