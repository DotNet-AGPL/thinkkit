<template>
  <div class="home-hero">
    <div class="hero-main">
      <div class="hero-greeting">
        <h1>
          {{ greeting }}，{{ username }}
          <el-tag v-if="isAdmin" size="small" effect="dark" class="role-tag">管理员</el-tag>
        </h1>
        <p class="hero-date">{{ dateText }}</p>
      </div>

      <div class="hero-info">
        <div class="info-chip">
          <el-icon><Clock /></el-icon>
          <span>{{ clockText }}</span>
        </div>
        <div class="info-chip">
          <el-icon><Timer /></el-icon>
          <span>本次登录 {{ loginDuration }}</span>
        </div>
      </div>
    </div>

    <div class="hero-actions">
      <el-button class="action-btn" @click="emit('logout')">
        <el-icon><SwitchButton /></el-icon>
        退出登录
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Clock, Timer, SwitchButton } from '@element-plus/icons-vue'

const props = defineProps<{
  username: string
  isAdmin: boolean
  now: Date
  loginDuration: string
}>()

const emit = defineEmits<{
  (e: 'logout'): void
}>()

const pad = (n: number) => String(n).padStart(2, '0')

const greeting = computed(() => {
  const h = props.now.getHours()
  if (h < 6) return '凌晨好'
  if (h < 9) return '早上好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const dateText = computed(() => {
  const d = props.now
  const week = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'][d.getDay()]
  return `${d.getFullYear()}年${pad(d.getMonth() + 1)}月${pad(d.getDate())}日 ${week}`
})

const clockText = computed(() => {
  const d = props.now
  return `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
})
</script>

<style scoped lang="scss">
@use '@/styles/variables.scss' as *;

.home-hero {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  padding: 28px 32px;
  border-radius: 12px;
  background: $brand-gradient;
  color: var(--el-color-white);
  overflow: hidden;
  margin-bottom: 20px;

  // 柔光装饰
  &::after {
    content: '';
    position: absolute;
    right: -60px;
    top: -80px;
    width: 260px;
    height: 260px;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.12);
    pointer-events: none;
  }

  .hero-main {
    position: relative;
    z-index: 1;
    min-width: 0;
  }

  .hero-greeting {
    h1 {
      margin: 0 0 8px;
      font-size: 24px;
      font-weight: 600;
      display: flex;
      align-items: center;
      gap: 10px;
      flex-wrap: wrap;
    }

    .role-tag {
      background: rgba(255, 255, 255, 0.22);
      border-color: rgba(255, 255, 255, 0.4);
      color: var(--el-color-white);
    }

    .hero-date {
      margin: 0;
      font-size: 14px;
      opacity: 0.88;
    }
  }

  .hero-info {
    display: flex;
    gap: 12px;
    margin-top: 16px;
    flex-wrap: wrap;

    .info-chip {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 6px 14px;
      border-radius: 999px;
      background: rgba(255, 255, 255, 0.18);
      font-size: 13px;
      font-variant-numeric: tabular-nums;
    }
  }

  .hero-actions {
    position: relative;
    z-index: 1;
    display: flex;
    gap: 12px;

    .action-btn {
      background: rgba(255, 255, 255, 0.18);
      border-color: rgba(255, 255, 255, 0.45);
      color: var(--el-color-white);

      &:hover,
      &:focus {
        background: rgba(255, 255, 255, 0.3);
        border-color: var(--el-color-white);
        color: var(--el-color-white);
      }
    }
  }
}

@media screen and (max-width: 768px) {
  .home-hero {
    padding: 20px;

    .hero-greeting h1 {
      font-size: 20px;
    }

    .hero-actions {
      width: 100%;

      .action-btn {
        flex: 1;
        justify-content: center;
      }
    }
  }
}
</style>
