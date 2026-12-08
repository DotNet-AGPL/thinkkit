import { ref, computed, onMounted, onUnmounted } from 'vue'

/**
 * 响应式断点工具函数
 * 用于检测当前屏幕尺寸，实现移动端适配
 */
export function useResponsive() {
  const windowWidth = ref(window.innerWidth)
  const windowHeight = ref(window.innerHeight)

  const updateSize = () => {
    windowWidth.value = window.innerWidth
    windowHeight.value = window.innerHeight
  }

  onMounted(() => {
    window.addEventListener('resize', updateSize)
  })

  onUnmounted(() => {
    window.removeEventListener('resize', updateSize)
  })

  // 断点判断
  const isMobile = computed(() => windowWidth.value < 768)
  const isTablet = computed(() => windowWidth.value >= 768 && windowWidth.value < 992)
  const isDesktop = computed(() => windowWidth.value >= 992)
  const isLargeDesktop = computed(() => windowWidth.value >= 1200)

  // 当前断点名称
  const breakpoint = computed(() => {
    if (windowWidth.value < 768) return 'xs'
    if (windowWidth.value < 992) return 'sm'
    if (windowWidth.value < 1200) return 'md'
    return 'lg'
  })

  return {
    windowWidth,
    windowHeight,
    isMobile,
    isTablet,
    isDesktop,
    isLargeDesktop,
    breakpoint
  }
}
