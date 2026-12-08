<template>
  <div class="image-upload-container">
    <el-upload
      :action="uploadUrl"
      :headers="headers"
      :multiple="limit > 1"
      :limit="limit"
      :file-list="fileList"
      :on-success="handleSuccess"
      :on-error="handleError"
      :on-exceed="handleExceed"
      :before-upload="beforeUpload"
      :on-remove="handleRemove"
      list-type="picture-card"
      :accept="accept"
    >
      <el-icon><Plus /></el-icon>
      <template #tip>
        <div v-if="tip" class="el-upload__tip">{{ tip }}</div>
      </template>
    </el-upload>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import type { UploadFile, UploadFiles, UploadProps } from 'element-plus'
import { buildApiUrl, buildHostUrl } from '@/utils/url'

interface UploadResponse {
  data?: {
    code?: string
    name?: string
    url?: string
    size?: number
  }
}

interface Props {
  modelValue?: string | string[]
  limit?: number
  maxSize?: number
  accept?: string
  tip?: string
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  limit: 1,
  maxSize: 10,
  accept: 'image/jpeg,image/png,image/jpg',
  tip: ''
})

const emit = defineEmits<{
  'update:modelValue': [value: string | string[]]
}>()

const uploadUrl = buildApiUrl('/sysFile/upload')
const headers = {
  Authorization: `Bearer ${localStorage.getItem('token') || ''}`
}

const fileList = ref<UploadFile[]>([])

const imageUrlList = computed(() => {
  if (Array.isArray(props.modelValue)) {
    return props.modelValue
  }
  if (typeof props.modelValue === 'string' && props.modelValue) {
    return [props.modelValue]
  }
  return []
})

const getFullUrl = (url: string) => {
  if (!url) return ''
  if (url.startsWith('http://') || url.startsWith('https://')) return url
  if (url.startsWith('/')) return buildHostUrl(url)
  return buildApiUrl(`/sysFile/download/${url}`)
}

watch(
  imageUrlList,
  (urls) => {
    fileList.value = urls.map((url, index) => ({
      name: url,
      url: getFullUrl(url),
      status: 'success',
      uid: -index
    }))
  },
  { immediate: true }
)

const beforeUpload: UploadProps['beforeUpload'] = (rawFile) => {
  const isImage = props.accept.split(',').some((type) => rawFile.type === type.trim())
  const isLtMaxSize = rawFile.size / 1024 / 1024 < props.maxSize

  if (!isImage) {
    ElMessage.error(`只能上传 ${props.accept} 格式的图片！`)
    return false
  }
  if (!isLtMaxSize) {
    ElMessage.error(`图片大小不能超过 ${props.maxSize}MB！`)
    return false
  }
  return true
}

const handleSuccess: UploadProps['onSuccess'] = (
  response: any,
  uploadFile: UploadFile,
  uploadFiles: UploadFiles
) => {
  if (response && response.data) {
    const code = response.data.code
    
    if (props.limit === 1) {
      emit('update:modelValue', code)
    } else {
      const codes = imageUrlList.value.slice(0, props.limit - 1)
      codes.push(code)
      emit('update:modelValue', codes)
    }
    
    ElMessage.success('图片上传成功')
  }
}

const handleError: UploadProps['onError'] = () => {
  ElMessage.error('图片上传失败，请重试')
}

const handleExceed: UploadProps['onExceed'] = (files) => {
  ElMessage.warning(`最多只能上传 ${props.limit} 张图片`)
}

const handleRemove: UploadProps['onRemove'] = (uploadFile: UploadFile, uploadFiles: UploadFiles) => {
  if (props.limit === 1) {
    emit('update:modelValue', '')
  } else {
    const remainingCodes = uploadFiles.map((file) => file.url || (file.response as UploadResponse)?.data?.code || '').filter(Boolean)
    emit('update:modelValue', remainingCodes)
  }
}
</script>

<style scoped lang="scss">
.image-upload-container {
  .el-upload__tip {
    color: var(--el-text-color-secondary);
    font-size: 12px;
    margin-top: 8px;
  }
}
</style>