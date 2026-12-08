<template>
  <div class="login-container">
    <!-- 左侧品牌区域 -->
    <div class="login-left">
      <div class="brand-content">
        <div class="brand-slogan">
          <h1>数字化世界新动能</h1>
          <p>高效，优质，稳定，安全</p>
        </div>
        <div class="brand-name">
          <h2>{{ appTitle }}</h2>
        </div>
      </div>
      <!-- 装饰性背景元素 -->
      <div class="decoration-circle circle-1"></div>
      <div class="decoration-circle circle-2"></div>
      <div class="decoration-circle circle-3"></div>
    </div>

    <!-- 右侧登录表单区域 -->
    <div class="login-right">
      <div class="login-form-wrapper">
        <div class="login-header">
          <h3>欢迎登录</h3>
          <p>请使用您的用户名和密码登录系统</p>
        </div>

        <el-form
            ref="loginFormRef"
            :model="loginForm"
            :rules="loginRules"
            class="login-form"
            @keyup.enter="handleLogin"
        >
          <el-form-item prop="loginName">
            <el-input
                v-model="loginForm.loginName"
                placeholder="请输入用户名"
                size="large"
                :prefix-icon="User"
                clearable
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
                v-model="loginForm.password"
                type="password"
                placeholder="请输入密码"
                size="large"
                :prefix-icon="Lock"
                show-password
                clearable
            />
          </el-form-item>

          <el-form-item>
            <el-button
                type="primary"
                size="large"
                class="login-button"
                :loading="loading"
                @click="handleLogin"
            >
              登录
            </el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { login } from '@/api/sysModule/auth'
import type { LoginRequest } from '@/types/sysModule/auth'
import { getUserHomeMenu } from '@/api/sysModule/role'
import { usePermissionStore } from '@/stores/permission'

const appTitle = import.meta.env.VITE_APP_TITLE

const router = useRouter()
const permissionStore = usePermissionStore()
const loginFormRef = ref<FormInstance>()
const loading = ref(false)

const loginForm = reactive<LoginRequest>({
  loginName: '',
  password: ''
})

const loginRules: FormRules = {
  loginName: [
    {required: true, message: '请输入用户名', trigger: 'blur'},
    {min: 3, max: 50, message: '长度在 3 到 50 个字符', trigger: 'blur'}
  ],
  password: [
    {required: true, message: '请输入密码', trigger: 'blur'},
    {min: 6, max: 20, message: '长度在 6 到 20 个字符', trigger: 'blur'}
  ]
}

const handleLogin = async () => {
  if (!loginFormRef.value) return

  try {
    const valid = await loginFormRef.value.validate()
    if (!valid) return

    loading.value = true

    // 调用登录 API
    const response = await login(loginForm)
    // 存储 token
    localStorage.setItem('token', response.token)
    // 存储用户信息
    localStorage.setItem('userInfo', JSON.stringify({
      userCode: response.userCode,
      username: response.username,
      nickname: response.nickname,
      isAdmin: response.isAdmin
    }))
    ElMessage.success('登录成功')

    // 加载用户权限
    try {
      await permissionStore.loadPermissions()
    } catch (error) {
      console.error('加载用户权限失败:', error)
    }

    // 获取用户主页菜单
    try {
      const homeMenu = await getUserHomeMenu(response.userCode)
      if (homeMenu && homeMenu.path) {
        // 有设置主页菜单，跳转到主页
        let targetPath = homeMenu.path
        // 确保路径是绝对路径
        if (!targetPath.startsWith('/')) {
          targetPath = `/${targetPath}`
        }
        router.push(targetPath)
      } else {
        // 没有设置主页菜单，跳转到默认首页
        router.push('/home')
      }
    } catch (error) {
      // 获取主页菜单失败，跳转到默认首页
      console.error('获取用户主页菜单失败:', error)
      router.push('/home')
    }
  } catch (error) {
    // 错误已在 request.ts 器中处理
    console.error('登录失败:', error)
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables.scss' as *;
// 变量定义（登录页主色，来自设计令牌）
$primary-gradient: var(--app-brand-gradient);
$primary-gradient-hover: var(--app-brand-gradient-hover);
$text-primary: var(--el-text-color-primary);
$text-secondary: var(--el-text-color-secondary);
$border-color: var(--el-border-color);
$border-color-hover: var(--el-text-color-placeholder);
$white: var(--el-color-white);
$bg-gray: var(--el-fill-color-light);

// 混合器
@mixin flex-center {
  display: flex;
  align-items: center;
  justify-content: center;
}

// 登录容器
.login-container {
  display: flex;
  width: 100%;
  min-height: 100vh;
  overflow: hidden;
}

// 左侧品牌区域
.login-left {
  position: relative;
  flex: 1;
  background: $primary-gradient;
  @include flex-center;
  overflow: hidden;
}

.brand-content {
  position: relative;
  z-index: 2;
  text-align: center;
  color: $white;
  padding: 40px;
}

.brand-slogan {
  h1 {
    font-size: 42px;
    font-weight: 600;
    margin-bottom: 16px;
    letter-spacing: 2px;
    text-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  }

  p {
    font-size: 20px;
    opacity: 0.9;
    margin-bottom: 60px;
    letter-spacing: 1px;
  }
}

.brand-name {
  h2 {
    font-size: 56px;
    font-weight: 700;
    letter-spacing: 8px;
    text-shadow: 0 4px 8px rgba(0, 0, 0, 0.2);
  }
}

// 装饰性圆圈
.decoration-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
}

.circle-1 {
  width: 400px;
  height: 400px;
  top: -100px;
  right: -100px;
}

.circle-2 {
  width: 300px;
  height: 300px;
  bottom: -50px;
  left: -50px;
}

.circle-3 {
  width: 200px;
  height: 200px;
  top: 50%;
  left: 30%;
  background: rgba(255, 255, 255, 0.05);
}

// 右侧登录表单区域
.login-right {
  flex: 1;
  @include flex-center;
  background: $bg-gray;
  padding: 20px;
}

.login-form-wrapper {
  width: 100%;
  max-width: 420px;
  padding: 50px;
  background: $white;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
}

.login-header {
  text-align: center;
  margin-bottom: 40px;

  h3 {
    font-size: 28px;
    font-weight: 600;
    color: $text-primary;
    margin-bottom: 12px;
  }

  p {
    font-size: 14px;
    color: $text-secondary;
  }
}

.login-form {
  margin-top: 30px;

  :deep(.el-input__wrapper) {
    border-radius: 8px;
    box-shadow: 0 0 0 1px $border-color inset;

    &:hover {
      box-shadow: 0 0 0 1px $border-color-hover inset;
    }

    &.is-focus {
      box-shadow: 0 0 0 1px var(--el-color-primary) inset;
    }
  }
}

.login-button {
  width: 100%;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 500;
  height: 48px;
  margin-top: 10px;
  background: $primary-gradient;
  border: none;

  &:hover {
    background: $primary-gradient-hover;
  }
}

// 响应式设计
@media (max-width: 992px) {
  .login-left {
    display: none;
  }

  .login-right {
    flex: 1;
    background: $primary-gradient;
  }

  .login-form-wrapper {
    max-width: 400px;
  }
}

@media (max-width: 576px) {
  .login-form-wrapper {
    padding: 30px 20px;
  }

  .login-header {
    h3 {
      font-size: 24px;
    }
  }
}
</style>
