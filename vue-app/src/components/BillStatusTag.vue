<template>
  <el-tag :type="meta.tag" size="small" disable-transitions>
    {{ meta.label }}
  </el-tag>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { BillStatusMap, type BillStatus, type BillStatusMeta } from '@/types/common/billStatus'

defineOptions({ name: 'BillStatusTag' })

const props = defineProps<{
  /** 单据状态；为空时显示占位符 */
  status?: BillStatus | null
  /** 状态为空时的占位文案 */
  placeholder?: string
}>()

const meta = computed<BillStatusMeta>(() => {
  if (props.status && BillStatusMap[props.status]) {
    return BillStatusMap[props.status]
  }
  return { label: props.placeholder ?? '-', tag: 'info' }
})
</script>
