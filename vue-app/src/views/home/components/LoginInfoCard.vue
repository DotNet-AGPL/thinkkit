<template>
  <el-card class="my-info-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">
          <el-icon><User /></el-icon>
          我的信息
        </span>
        <el-icon class="edit-btn" title="编辑" @click="openEditDialog">
          <Edit />
        </el-icon>
      </div>
    </template>

    <div class="profile-head">
      <el-avatar :size="48" class="profile-avatar">{{ avatarText }}</el-avatar>
      <div class="profile-meta">
        <span class="profile-name">{{ displayName }}</span>
        <el-tag :type="isAdmin ? 'danger' : 'info'" size="small" effect="plain">
          {{ isAdmin ? '管理员' : '普通用户' }}
        </el-tag>
      </div>
    </div>

    <div class="group-title">基本资料</div>
    <ul class="info-list">
      <li class="info-row">
        <span class="info-label">账号</span>
        <span class="info-value">{{ profile?.code || '-' }}</span>
      </li>
      <li class="info-row">
        <span class="info-label">部门</span>
        <span class="info-value">{{ deptText }}</span>
      </li>
      <li class="info-row">
        <span class="info-label">岗位</span>
        <span class="info-value">{{ postText }}</span>
      </li>
      <li class="info-row">
        <span class="info-label">手机</span>
        <span class="info-value">{{ profile?.phone || '-' }}</span>
      </li>
      <li class="info-row">
        <span class="info-label">邮箱</span>
        <span class="info-value">{{ profile?.email || '-' }}</span>
      </li>
    </ul>

    <div class="group-title">当前会话</div>
    <ul class="info-list">
      <li class="info-row">
        <span class="info-label">登录时间</span>
        <span class="info-value">{{ formatDateTime(session?.loginTime) }}</span>
      </li>
      <li class="info-row">
        <span class="info-label">在线时长</span>
        <span class="info-value highlight">{{ loginDuration }}</span>
      </li>
      <li class="info-row">
        <span class="info-label">登录 IP</span>
        <span class="info-value">{{ session?.loginIp || '-' }}</span>
      </li>
      <li class="info-row">
        <span class="info-label">浏览器</span>
        <span class="info-value">{{ browserText }}</span>
      </li>
      <li class="info-row">
        <span class="info-label">设备类型</span>
        <span class="info-value">{{ deviceText }}</span>
      </li>
    </ul>

    <!-- 编辑弹窗（简介 / 密码） -->
    <el-dialog
      v-model="editDialogVisible"
      title="编辑信息"
      width="500px"
      center
      align-center
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-tabs v-model="editTab">
        <el-tab-pane label="个人简介" name="intro">
          <el-form ref="introFormRef" :model="introForm" :rules="introRules" label-width="80px">
            <el-form-item label="个人简介" prop="remarks">
              <el-input
                v-model="introForm.remarks"
                type="textarea"
                :rows="5"
                maxlength="200"
                show-word-limit
                placeholder="请输入个人简介"
              />
            </el-form-item>
            <div class="tab-actions">
              <el-button @click="editDialogVisible = false">取消</el-button>
              <el-button type="primary" :loading="introSaving" @click="saveIntro">保存</el-button>
            </div>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="修改密码" name="password">
          <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="80px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" placeholder="请输入原密码" clearable show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" placeholder="请输入新密码" clearable show-password />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="pwdForm.confirmPassword" type="password" placeholder="请再次输入新密码" clearable show-password />
            </el-form-item>
            <div class="tab-actions">
              <el-button @click="editDialogVisible = false">取消</el-button>
              <el-button type="primary" :loading="pwdSaving" @click="savePassword">确认修改</el-button>
            </div>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Edit } from '@element-plus/icons-vue'
import { updateCurrentUser, changePassword } from '@/api/sysModule/auth'
import type { ChangePasswordRequest } from '@/types/sysModule/auth'
import type { LoginHistoryManageVo, DeviceType } from '@/types/sysModule/loginHistory'
import type { UserManageVo } from '@/types/sysModule/sysUser'
import { clearAuthState } from '@/utils/auth'

const props = defineProps<{
  session: LoginHistoryManageVo.Log | null
  profile: UserManageVo.Detail | null
  loginDuration: string
}>()

const router = useRouter()

const DEVICE_LABEL: Record<DeviceType, string> = {
  PC: '电脑',
  MOBILE: '手机',
  TABLET: '平板',
  MINI_PROGRAM: '小程序',
  APP: 'APP'
}

const displayName = computed(() => props.profile?.nickname || props.profile?.username || '用户')

const avatarText = computed(() => displayName.value.charAt(0))

const isAdmin = computed(() => !!props.profile?.isAdmin)

const mainDept = computed(() => {
  const list = props.profile?.departments
  if (!list || list.length === 0) return null
  return list.find((d) => d.isMain) || list[0] || null
})

const deptText = computed(() => mainDept.value?.deptName || '-')

const postText = computed(() => mainDept.value?.postName || '-')

const formatDateTime = (value?: string) => {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 19)
}

const browserText = computed(() => {
  const s = props.session
  if (!s?.browser) return '-'
  return s.browserVersion ? `${s.browser} ${s.browserVersion}` : s.browser
})

const deviceText = computed(() => {
  const type = props.session?.deviceType
  if (!type) return '-'
  return DEVICE_LABEL[type] ?? type
})

// ========== 编辑弹窗 ==========
const editDialogVisible = ref(false)
const editTab = ref('intro')

const openEditDialog = () => {
  introForm.remarks = props.profile?.remarks || ''
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  editTab.value = 'intro'
  editDialogVisible.value = true
}

// ========== 编辑简介 ==========
const introFormRef = ref<FormInstance>()
const introSaving = ref(false)
const introForm = reactive({ remarks: '' })
const introRules: FormRules = {
  remarks: [{ max: 200, message: '个人简介不能超过 200 个字符', trigger: 'blur' }]
}

const saveIntro = async () => {
  const valid = await introFormRef.value?.validate().catch(() => false)
  if (!valid) return

  introSaving.value = true
  try {
    await updateCurrentUser({ remarks: introForm.remarks })
    if (props.profile) {
      props.profile.remarks = introForm.remarks
    }
    editDialogVisible.value = false
    ElMessage.success('个人简介保存成功')
  } finally {
    introSaving.value = false
  }
}

// ========== 修改密码 ==========
const pwdFormRef = ref<FormInstance>()
const pwdSaving = ref(false)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPassword = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  if (value !== pwdForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const pwdRules: FormRules = {
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度在 6 到 20 个字符', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度在 6 到 20 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const savePassword = async () => {
  const valid = await pwdFormRef.value?.validate().catch(() => false)
  if (!valid) return

  pwdSaving.value = true
  try {
    const params: ChangePasswordRequest = {
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword,
      confirmPassword: pwdForm.confirmPassword
    }
    await changePassword(params)
    editDialogVisible.value = false
    ElMessage.success('密码修改成功，请重新登录')
    setTimeout(() => {
      clearAuthState()
      router.push('/login')
    }, 800)
  } catch (error) {
    console.error('修改密码失败:', error)
  } finally {
    pwdSaving.value = false
  }
}
</script>

<style scoped lang="scss">
.my-info-card {
  :deep(.el-card__header) {
    padding: 16px 20px;
  }

  :deep(.el-card__body) {
    padding: 8px 20px 12px;
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;

    .card-title {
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

    .edit-btn {
      cursor: pointer;
      font-size: 16px;
      color: var(--el-text-color-secondary);
      opacity: 0;
      transition: opacity 0.2s ease, color 0.2s ease;

      &:hover {
        color: var(--el-color-primary);
      }
    }
  }

  &:hover .card-header .edit-btn {
    opacity: 1;
  }

  .profile-head {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 8px 0 14px;

    .profile-avatar {
      flex-shrink: 0;
      background: var(--app-brand-gradient);
      color: var(--el-color-white);
      font-size: 20px;
      font-weight: 600;
    }

    .profile-meta {
      display: flex;
      align-items: center;
      gap: 8px;
      min-width: 0;

      .profile-name {
        font-size: 16px;
        font-weight: 600;
        color: var(--el-text-color-primary);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }

  .group-title {
    font-size: 13px;
    font-weight: 600;
    color: var(--el-text-color-secondary);
    margin: 6px 0 2px;
    padding-left: 8px;
    border-left: 3px solid var(--el-color-primary);
  }

  .info-list {
    margin: 0;
    padding: 0;
    list-style: none;

    .info-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      padding: 11px 0;
      border-bottom: 1px dashed var(--app-bg-main);

      &:last-child {
        border-bottom: none;
      }

      .info-label {
        flex-shrink: 0;
        font-size: 13px;
        color: var(--el-text-color-secondary);
      }

      .info-value {
        font-size: 13px;
        color: var(--el-text-color-primary);
        text-align: right;
        word-break: break-all;

        &.highlight {
          color: var(--el-color-primary);
          font-weight: 600;
          font-variant-numeric: tabular-nums;
        }
      }
    }
  }
}

.tab-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 4px;
}

@media screen and (max-width: 768px) {
  .my-info-card .card-header .edit-btn {
    opacity: 1;
  }
}
</style>
