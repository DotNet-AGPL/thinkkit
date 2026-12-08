<template>
  <div class="dashboard-home">
    <HomeHero
      :username="username"
      :is-admin="isAdmin"
      :now="now"
      :login-duration="loginDuration"
      @logout="handleLogout"
    />

    <div class="quick-entries">
      <div class="quick-tile" @click="openFileDialog('business')">
        <div class="tile-icon business">
          <el-icon><Document /></el-icon>
        </div>
        <div class="tile-text">
          <span class="tile-title">业务文件</span>
          <span class="tile-desc">管理员维护 · 全员可见</span>
        </div>
        <el-icon class="tile-arrow"><ArrowRight /></el-icon>
      </div>
      <div class="quick-tile" @click="openFileDialog('personal')">
        <div class="tile-icon personal">
          <el-icon><Folder /></el-icon>
        </div>
        <div class="tile-text">
          <span class="tile-title">个人文件</span>
          <span class="tile-desc">个人维护 · 仅本人可见</span>
        </div>
        <el-icon class="tile-arrow"><ArrowRight /></el-icon>
      </div>
    </div>

    <el-row :gutter="20">
      <el-col :xs="24" :sm="24" :md="16">
        <NoticeBoard />
      </el-col>
      <el-col :xs="24" :sm="24" :md="8">
        <div class="side-column">
          <LoginInfoCard :session="session" :profile="profile" :login-duration="loginDuration" />
          <SystemInfoCard v-if="isAdmin" />
        </div>
      </el-col>
    </el-row>

    <!-- 文件列表弹窗 -->
    <el-dialog
      v-model="fileDialogVisible"
      :title="fileDialogTitle"
      width="80%"
      center
      align-center
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div class="file-dialog-body">
        <BusinessFileManage v-if="fileDialogType === 'business'" />
        <PersonalFileManage v-else-if="fileDialogType === 'personal'" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent, defineComponent, h, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, Folder, ArrowRight } from '@element-plus/icons-vue'
import { getMyActiveSession } from '@/api/sysModule/loginHistory'
import type { LoginHistoryManageVo } from '@/types/sysModule/loginHistory'
import { getCurrentUser } from '@/api/sysModule/auth'
import type { UserManageVo } from '@/types/sysModule/sysUser'
import { clearAuthState } from '@/utils/auth'
import HomeHero from '@/views/home/components/HomeHero.vue'
import NoticeBoard from '@/views/home/components/NoticeBoard.vue'
import LoginInfoCard from '@/views/home/components/LoginInfoCard.vue'
import SystemInfoCard from '@/views/home/components/SystemInfoCard.vue'

// 文件列表页（异步加载，首次点击才拉取对应 chunk）
const LoadingPlaceholder = defineComponent({
  render: () => h('div', { style: 'padding:32px;text-align:center;color:var(--el-text-color-secondary);font-size:14px' }, '加载中…')
})

const BusinessFileManage = defineAsyncComponent({
  loader: () => import('@/views/file/BusinessFileManage.vue'),
  loadingComponent: LoadingPlaceholder,
  delay: 150
})

const PersonalFileManage = defineAsyncComponent({
  loader: () => import('@/views/file/PersonalFileManage.vue'),
  loadingComponent: LoadingPlaceholder,
  delay: 150
})

const router = useRouter()

// 用户信息
const username = ref('用户')
const isAdmin = ref(false)

// 实时时间（用于时钟与在线时长）
const now = ref(new Date())
let timer: number | null = null

// 当前会话
const session = ref<LoginHistoryManageVo.Log | null>(null)

// 当前用户资料
const profile = ref<UserManageVo.Detail | null>(null)

const loginDuration = computed(() => {
  const loginTime = session.value?.loginTime
  if (!loginTime) return '00:00:00'

  const start = new Date(loginTime).getTime()
  if (Number.isNaN(start)) return '00:00:00'

  const diff = Math.max(0, Math.floor((now.value.getTime() - start) / 1000))
  const h = Math.floor(diff / 3600)
  const m = Math.floor((diff % 3600) / 60)
  const s = diff % 60
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(h)}:${pad(m)}:${pad(s)}`
})

// 读取本地用户信息
const loadUserInfo = () => {
  const userInfoStr = localStorage.getItem('userInfo')
  if (!userInfoStr) return
  try {
    const userInfo = JSON.parse(userInfoStr)
    username.value = userInfo.nickname || userInfo.username || userInfo.code || '用户'
    isAdmin.value = !!userInfo.isAdmin
  } catch {
    // 使用默认值
  }
}

// 获取当前会话（登录时长）
const fetchSession = async () => {
  try {
    session.value = await getMyActiveSession()
  } catch (error) {
    console.error('获取登录信息失败:', error)
    session.value = null
  }
}

// 获取当前用户资料
const fetchProfile = async () => {
  try {
    profile.value = await getCurrentUser()
  } catch (error) {
    console.error('获取用户信息失败:', error)
    profile.value = null
  }
}

// 文件列表弹窗
const fileDialogVisible = ref(false)
const fileDialogType = ref<'business' | 'personal'>('business')
const fileDialogTitle = computed(() => (fileDialogType.value === 'business' ? '业务文件' : '个人文件'))

const openFileDialog = (type: 'business' | 'personal') => {
  fileDialogType.value = type
  fileDialogVisible.value = true
}

const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    clearAuthState()
    ElMessage.success('已退出登录')
    router.push('/login')
  }).catch(() => {
    // 取消退出
  })
}

onMounted(async () => {
  loadUserInfo()
  timer = window.setInterval(() => {
    now.value = new Date()
  }, 1000)
  await Promise.allSettled([fetchSession(), fetchProfile()])
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped lang="scss">
.dashboard-home {
  max-width: 1400px;
  margin: 0 auto;
}

.quick-entries {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
  margin-bottom: 20px;
}

.quick-tile {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  background: var(--el-color-white);
  border-radius: 12px;
  border: 1px solid var(--app-menu-border);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 20px rgba(0, 0, 0, 0.1);
  }

  .tile-icon {
    flex-shrink: 0;
    width: 44px;
    height: 44px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--el-color-white);
    font-size: 22px;

    &.business {
      background: var(--app-brand-gradient);
    }

    &.personal {
      background: var(--app-gradient-success);
    }
  }

  .tile-text {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;

    .tile-title {
      font-size: 15px;
      font-weight: 600;
      color: var(--el-text-color-primary);
    }

    .tile-desc {
      font-size: 12px;
      color: var(--el-text-color-secondary);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .tile-arrow {
    flex-shrink: 0;
    color: var(--el-text-color-placeholder);
  }
}

.side-column {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.file-dialog-body {
  max-height: 70vh;
  overflow-y: auto;
}

@media screen and (max-width: 768px) {
  .quick-entries {
    grid-template-columns: 1fr;
  }
}

@media screen and (max-width: 992px) {
  .side-column {
    margin-top: 20px;
  }
}
</style>
