<template>
  <el-popover
      v-model:visible="dropdownVisible"
      :width="popoverWidth"
    placement="bottom-start"
    :offset="4"
    trigger="manual"
      :show-arrow="false"
      :disabled="normalizedValue.length === 0"
      popper-class="general-file-upload-dropdown-popover"
  >
    <template #reference>
      <div
          ref="wrapperRef"
          class="general-file-upload-input-wrapper"
          @click="handleWrapperClick"
      >
        <el-input
            :model-value="displayValue"
            :placeholder="placeholder"
            :readonly="true"
            :clearable="false"
        >
          <template #suffix>
            <span v-if="acceptHint" class="general-file-upload-input-accept-hint">{{ acceptHint }}</span>
            <el-tooltip v-if="normalizedValue.length" content="展开文件列表" placement="top">
              <el-icon
                  class="general-file-upload-input-icon"
                  :class="{ 'is-rotated': dropdownVisible }"
                  @click.stop="toggleDropdown"
              >
                <ArrowDown />
              </el-icon>
            </el-tooltip>
            <el-tooltip v-if="!props.readonly && normalizedValue.length" content="清除" placement="top">
              <el-icon
                  class="general-file-upload-input-icon"
                  :class="{ 'general-file-upload-input-icon--hidden': !normalizedValue.length }"
                  @click.stop="handleClear()"
              >
                <CircleClose />
              </el-icon>
            </el-tooltip>
          </template>
          <template #append>
            <el-button
              :disabled="props.readonly || uploading"
              @click="triggerUpload"
            >
              <el-progress
                v-if="uploading"
                class="general-file-upload-progress"
                type="circle"
                :percentage="uploadProgress"
                :width="24"
                :stroke-width="2"
                :show-text="false"
              />
              <el-icon v-else><Upload /></el-icon>
            </el-button>
          </template>
        </el-input>
        <input
            ref="fileInputRef"
            type="file"
            :accept="accept"
            :multiple="!singleFile"
            class="general-file-upload-input-file-hidden"
            @change="handleFileChange"
        />
      </div>
    </template>
    <div class="general-file-upload-input-dropdown-list">
      <div
          v-for="(file, index) in normalizedValue"
          :key="index"
          class="general-file-upload-input-dropdown-item"
      >
        <el-link underline="never" @click="handleOpenUrl(file.url)">
          {{ file.name }}
        </el-link>
        <span v-if="file.size" class="general-file-upload-input-dropdown-size">{{ formatSize(file.size) }}</span>
        <el-icon class="general-file-upload-input-dropdown-action" @click="handleDownloadUrl(file)">
          <Download />
        </el-icon>
        <el-icon v-if="!props.readonly" class="general-file-upload-input-dropdown-remove" @click.stop="handleRemoveFile(index)">
          <Close />
        </el-icon>
      </div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Upload, CircleClose, ArrowDown, Close, Download } from '@element-plus/icons-vue'
import { buildApiUrl, buildHostUrl } from '@/utils/url'

/** 文件项 */
export interface FileItem {
  /** 文件编码 */
  code: string
  /** 原始文件名 */
  name: string
  /** 文件路径 */
  url: string
  /** 文件大小（字节） */
  size?: number
}

interface Props {
  /** JSON序列化的文件列表字符串 */
  modelValue?: string
  /** 输入框占位提示文字 */
  placeholder?: string
  /** 是否只读，只读时不可上传和删除，其他操作不受影响 */
  readonly?: boolean
  /** 单文件模式，为 true 时文件选择器禁止多选，上传只保留最后一个文件 */
  singleFile?: boolean
  /** 允许的文件类型，如 ".pdf,.xlsx,.docx"，为空则不限制 */
  accept?: string
  /** 文件大小上限(MB)，不设置则不限制 */
  maxSize?: number
  /** 上传接口地址 */
  uploadUrl?: string
  /** 文件预览器地址模板，含 {fileUrl} 占位符，如 "https://abc.com/{fileUrl}/view"；不设置则直接打开文件路径 */
  previewUrl?: string
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  placeholder: '上传文件',
  readonly: false,
  singleFile: false,
  accept: '',
  maxSize: undefined,
  uploadUrl: buildApiUrl('/sysFile/upload'),
  previewUrl: ''
})

const emit = defineEmits<{
  /** 更新时返回 JSON 字符串 */
  'update:modelValue': [value: string]
  /** 变化时返回 FileItem 数组（便于使用者监听变化） */
  'change': [value: FileItem[]]
}>()

const uploading = ref(false)
const uploadProgress = ref(0)
const fileInputRef = ref<HTMLInputElement | null>(null)
const wrapperRef = ref<HTMLElement | null>(null)
const dropdownVisible = ref(false)

const normalizedValue = computed<FileItem[]>(() => {
  const v = props.modelValue
  if (!v) return []
  try {
    const parsed = JSON.parse(v)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
})

const displayValue = computed(() => {
  const list = normalizedValue.value
  if (list.length === 0) return ''
  if (props.singleFile && list.length === 1) {
    return list[0]!.name
  }
  return `${list.length} 个文件`
})

const acceptHint = computed(() => {
  if (!props.accept) return ''
  return props.accept
      .split(',')
      .map((t) => t.trim())
      .join(' / ')
})

function formatSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

function emitValue(list: FileItem[]) {
  emit('update:modelValue', list.length > 0 ? JSON.stringify(list) : '')
  emit('change', list)
}

const popoverWidth = computed(() => {
  return wrapperRef.value?.offsetWidth || 'auto'
})

function toggleDropdown() {
  dropdownVisible.value = !dropdownVisible.value
}

function handleWrapperClick() {
  if (normalizedValue.value.length > 0) {
    dropdownVisible.value = !dropdownVisible.value
  }
}

function triggerUpload() {
  if (props.readonly) return
  fileInputRef.value?.click()
}

function handleClear() {
  if (props.readonly) return
  dropdownVisible.value = false
  emitValue([])
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}

function handleRemoveFile(index: number) {
  if (props.readonly) return
  const newList = [...normalizedValue.value]
  newList.splice(index, 1)
  emitValue(newList)
  if (newList.length === 0) {
    dropdownVisible.value = false
  }
}

function handleOpenUrl(url: string) {
  if (!url) return
  if (props.previewUrl) {
    const fileUrl = `${window.location.origin}${buildHostUrl(url)}`
    const openUrl = props.previewUrl.replace('{fileUrl}', encodeURIComponent(fileUrl))
    window.open(openUrl, '_blank')
    return
  }
  let openUrl = url
  if (!openUrl.startsWith('http://') && !openUrl.startsWith('https://')) {
    openUrl = buildHostUrl(openUrl)
  }
  window.open(openUrl, '_blank')
}

async function handleDownloadUrl(file: FileItem) {
  const code = file.code || file.url
  const token = localStorage.getItem('token') || ''
  try {
    const downloadUrl = buildApiUrl(`/sysFile/download/${code}`)
    const response = await fetch(downloadUrl, {
      headers: { Authorization: `Bearer ${token}` }
    })
    if (!response.ok) throw new Error('下载失败')
    const blob = await response.blob()
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = file.name
    a.style.display = 'none'
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(a.href)
  } catch {
    ElMessage.error('文件下载失败')
  }
}

function uploadFile(file: File, onProgress: (loaded: number) => void): Promise<any> {
  return new Promise((resolve, reject) => {
    const formData = new FormData()
    formData.append('file', file)
    const token = localStorage.getItem('token') || ''
    const xhr = new XMLHttpRequest()
    xhr.open('POST', props.uploadUrl, true)
    xhr.setRequestHeader('Authorization', `Bearer ${token}`)
    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable) onProgress(e.loaded)
    }
    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        try {
          resolve(JSON.parse(xhr.responseText))
        } catch {
          resolve(xhr.responseText)
        }
      } else {
        reject(new Error(`上传失败: ${xhr.status}`))
      }
    }
    xhr.onerror = () => reject(new Error('网络错误'))
    xhr.send(formData)
  })
}

async function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const files = input.files
  if (!files || files.length === 0) return

  const validFiles: File[] = []
  let typeErrorCount = 0
  let sizeErrorCount = 0
  for (let i = 0; i < files.length; i++) {
    const file = files[i]

    if (props.accept) {
      const allowedTypes = props.accept.split(',').map((t) => t.trim())
      const fileExtension = '.' + file!.name.split('.').pop()?.toLowerCase()
      const isAllowed = allowedTypes.some((type) => {
        if (type.startsWith('.')) {
          return fileExtension === type.toLowerCase()
        }
        return file!.type === type
      })
      if (!isAllowed) {
        typeErrorCount++
        continue
      }
    }

    if (props.maxSize && file!.size / 1024 / 1024 > props.maxSize) {
      sizeErrorCount++
      continue
    }

    validFiles.push(file!)
  }

  if (typeErrorCount > 0) {
    ElMessage.warning(`${typeErrorCount} 个文件类型不符合要求，已忽略`)
  }

  if (sizeErrorCount > 0) {
    ElMessage.warning(`${sizeErrorCount} 个文件超过 ${props.maxSize}MB 大小限制，已忽略`)
  }

  if (validFiles.length === 0) {
    input.value = ''
    return
  }

  uploading.value = true
  uploadProgress.value = 0

  const totalBytes = validFiles.reduce((sum, f) => sum + (f!.size || 0), 0)
  const loadedBytes = new Array(validFiles.length).fill(0)
  const uploadTasks = validFiles.map((file, index) =>
    uploadFile(file!, (loaded) => {
      loadedBytes[index] = loaded
      const loadedSum = loadedBytes.reduce((a, b) => a + b, 0)
      uploadProgress.value = totalBytes > 0
        ? Math.round((loadedSum / totalBytes) * 100)
        : 0
    })
  )

  try {
    const results = await Promise.all(uploadTasks)
    const fileItems: FileItem[] = []
    let errorCount = 0

    for (const result of results) {
      if (result && result.data && result.data.url) {
        fileItems.push({
          code: result.data.code || '',
          name: result.data.name || '',
          url: result.data.url,
          size: result.data.size
        })
      } else {
        errorCount++
      }
    }

    if (props.singleFile && fileItems.length > 0) {
      emitValue([fileItems[0]!])
    } else {
      const current = [...normalizedValue.value, ...fileItems]
      emitValue(current)
    }

    if (errorCount === 0) {
      ElMessage.success('文件上传成功')
    } else if (fileItems.length > 0) {
      ElMessage.warning(`${fileItems.length} 个文件上传成功，${errorCount} 个失败`)
    } else {
      ElMessage.error('文件上传失败')
    }
  } catch {
    ElMessage.error('文件上传失败，请重试')
  } finally {
    uploading.value = false
    uploadProgress.value = 0
    input.value = ''
  }
}
</script>

<style scoped lang="scss">
.general-file-upload-input-wrapper {
  width: 100%;

  .general-file-upload-input-file-hidden {
    display: none;
  }

  .general-file-upload-input-accept-hint {
    color: var(--el-text-color-placeholder);
    font-size: 12px;
    margin-right: 4px;
    white-space: nowrap;
  }

  .general-file-upload-input-icon {
    cursor: pointer;
    color: var(--el-text-color-placeholder);
    font-size: 14px;
    margin-left: 4px;
    transition: color 0.2s, visibility 0s, transform 0.3s;

    &:hover {
      color: var(--el-color-primary);
    }

    &--hidden {
      visibility: hidden;
      cursor: default;
    }

    &.is-readonly {
      cursor: not-allowed;
      color: var(--el-text-color-placeholder);

      &:hover {
        color: var(--el-text-color-placeholder);
      }
    }

    &.is-rotated {
      transform: rotate(180deg);
    }
  }

  // append 按钮被 Element Plus 默认设为 inline-block，改为 flex 居中，避免进度圈偏移
  :deep(.el-input-group__append .el-button) {
    display: inline-flex;
    align-items: center;
    justify-content: center;
  }
}

// 进度圈居中：容器与圆均 flex 居中，消除基线间隙
.general-file-upload-progress {
  display: flex;
  align-items: center;
  justify-content: center;
  line-height: 0;

  :deep(.el-progress-circle) {
    display: flex;
    align-items: center;
    justify-content: center;
    line-height: 0;
  }
}

.general-file-upload-input-dropdown-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  font-size: 14px;
  color: var(--el-text-color-regular);
  cursor: pointer;
  transition: background-color 0.2s;

  &:hover {
    background-color: var(--el-fill-color-light);
  }

  .el-link {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 13px;
    text-align: left;
    justify-content: flex-start;
  }

  .general-file-upload-input-dropdown-size {
    flex-shrink: 0;
    margin-left: 8px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .general-file-upload-input-dropdown-action {
    flex-shrink: 0;
    margin-left: 8px;
    color: var(--el-text-color-secondary);
    font-size: 14px;
    cursor: pointer;

    &:hover {
      color: var(--el-color-primary);
    }
  }

  .general-file-upload-input-dropdown-remove {
    flex-shrink: 0;
    margin-left: 8px;
    color: var(--el-text-color-secondary);
    font-size: 14px;
    cursor: pointer;

    &:hover {
      color: var(--el-color-danger);
    }
  }
}
</style>

<style lang="scss">
.general-file-upload-dropdown-popover {
  padding: 0 !important;
  max-height: 200px;
  overflow-y: auto;
  border: 1px solid var(--el-border-color-light) !important;
  border-radius: 4px !important;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1) !important;
  font-size: 14px;
  line-height: 1.5;
}
</style>