<template>
  <div class="icon-selector">
    <!-- 图标类型选择 -->
    <el-radio-group v-model="iconType" class="icon-type-group" @change="handleTypeChange">
      <el-radio-button label="element">Element图标</el-radio-button>
      <el-radio-button label="url">图片链接</el-radio-button>
      <el-radio-button label="base64">Base64</el-radio-button>
      <el-radio-button label="upload">本地上传</el-radio-button>
    </el-radio-group>

    <!-- Element Plus 图标选择 -->
    <div v-if="iconType === 'element'" class="icon-select-section">
      <el-select-v2
        v-model="selectedIcon"
        :options="iconOptions"
        :placeholder="'请选择图标'"
        clearable
        filterable
        :filter-method="filterIcons"
        style="width: 100%"
        @change="handleIconChange"
      >
        <template #default="{ item }">
          <div class="icon-option">
            <el-icon class="option-icon">
              <component :is="item.value" />
            </el-icon>
            <span class="option-label">{{ item.label }}</span>
          </div>
        </template>
        <template #prefix>
          <el-icon v-if="selectedIcon" class="selected-icon-preview">
            <component :is="selectedIcon" />
          </el-icon>
        </template>
      </el-select-v2>
    </div>

    <!-- 图片链接输入 -->
    <div v-else-if="iconType === 'url'" class="icon-input-section">
      <el-input
        v-model="iconUrl"
        :placeholder="'请输入图片URL，如：https://example.com/icon.png'"
        clearable
        @change="handleUrlChange"
      >
        <template #prefix>
          <el-icon><Link /></el-icon>
        </template>
      </el-input>
      <div v-if="iconUrl && isValidUrl(iconUrl)" class="icon-preview">
        <img :src="iconUrl" alt="图标预览" class="preview-img" />
      </div>
    </div>

    <!-- Base64 输入 -->
    <div v-else-if="iconType === 'base64'" class="icon-input-section">
      <el-input
        v-model="iconBase64"
        type="textarea"
        :rows="3"
        :placeholder="'请输入Base64编码的图片数据，如：data:image/png;base64,iVBORw0KG...'"
        @change="handleBase64Change"
      />
      <div v-if="iconBase64 && isValidBase64(iconBase64)" class="icon-preview">
        <img :src="iconBase64" alt="图标预览" class="preview-img" />
      </div>
    </div>

    <!-- 本地上传 -->
    <div v-else-if="iconType === 'upload'" class="icon-upload-section">
      <el-upload
        class="icon-uploader"
        action="#"
        :auto-upload="false"
        :show-file-list="false"
        :on-change="handleFileChange"
        accept="image/*"
      >
        <el-button type="primary">
          <el-icon><Upload /></el-icon>
          选择图片
        </el-button>
        <template #tip>
          <div class="upload-tip">
            支持 JPG、PNG、GIF、SVG 格式，文件大小不超过 200KB
          </div>
        </template>
      </el-upload>
      <div v-if="uploadedBase64" class="icon-preview">
        <img :src="uploadedBase64" alt="上传预览" class="preview-img" />
        <el-button type="danger" link size="small" @click="clearUploadedIcon">
          <el-icon><Delete /></el-icon>
          清除
        </el-button>
      </div>
    </div>

    <!-- 当前值显示 -->
    <div v-if="modelValue && iconType !== 'upload'" class="current-value">
      <el-tag type="info" size="small" class="value-tag">
        当前值: {{ truncateValue(modelValue) }}
      </el-tag>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Link, Upload, Delete } from '@element-plus/icons-vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

// 定义组件属性
const props = defineProps<{
  modelValue?: string
}>()

// 定义事件
const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

// 图标类型
 type IconType = 'element' | 'url' | 'base64' | 'upload'
const iconType = ref<IconType>('element')

// Element Plus 图标相关
const selectedIcon = ref('')
const iconOptions = ref<Array<{ value: string; label: string }>>([])
const allIcons = ref<Array<{ value: string; label: string }>>([])

// URL 相关
const iconUrl = ref('')

// Base64 相关
const iconBase64 = ref('')

// 上传相关
const uploadedBase64 = ref('')

// 初始化图标列表
const initIconList = () => {
  const icons = Object.keys(ElementPlusIconsVue)
    .filter(key => key !== 'default')
    .map(key => ({
      value: key,
      label: key
    }))
  allIcons.value = icons
  iconOptions.value = icons
}

// 过滤图标
const filterIcons = (query: string) => {
  if (!query) {
    iconOptions.value = allIcons.value
    return
  }
  iconOptions.value = allIcons.value.filter(icon =>
    icon.label.toLowerCase().includes(query.toLowerCase())
  )
}

// 判断是否为有效的 URL
const isValidUrl = (url: string): boolean => {
  return url.startsWith('http://') || url.startsWith('https://')
}

// 判断是否为有效的 Base64
const isValidBase64 = (str: string): boolean => {
  return str.startsWith('data:image/')
}

// 截断显示值
const truncateValue = (value: string | undefined): string => {
  if (!value) return ''
  if (value.length <= 50) return value
  return value.substring(0, 50) + '...'
}

// 处理图标类型变化
const handleTypeChange = (_type: IconType) => {
  // 清空所有值
  selectedIcon.value = ''
  iconUrl.value = ''
  iconBase64.value = ''
  uploadedBase64.value = ''
  emit('update:modelValue', '')
}

// 处理 Element 图标选择
const handleIconChange = (value: string) => {
  emit('update:modelValue', value || '')
}

// 处理 URL 变化
const handleUrlChange = (value: string) => {
  if (value && !isValidUrl(value)) {
    ElMessage.warning('请输入有效的图片URL（以http://或https://开头）')
    return
  }
  emit('update:modelValue', value)
}

// 处理 Base64 变化
const handleBase64Change = (value: string) => {
  if (value && !isValidBase64(value)) {
    ElMessage.warning('请输入有效的Base64图片数据（以data:image/开头）')
    return
  }
  emit('update:modelValue', value)
}

// 处理文件选择
const handleFileChange = (file: any) => {
  const rawFile = file.raw

  // 检查文件大小 (200KB = 200 * 1024 bytes)
  const maxSize = 200 * 1024
  if (rawFile.size > maxSize) {
    ElMessage.error('图片大小不能超过 200KB')
    return
  }

  // 检查文件类型
  const allowedTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/svg+xml']
  if (!allowedTypes.includes(rawFile.type)) {
    ElMessage.error('只支持 JPG、PNG、GIF、SVG 格式的图片')
    return
  }

  // 转换为 Base64
  const reader = new FileReader()
  reader.onload = (e) => {
    const base64 = e.target?.result as string
    uploadedBase64.value = base64
    emit('update:modelValue', base64)
    ElMessage.success('图片上传成功')
  }
  reader.onerror = () => {
    ElMessage.error('图片读取失败')
  }
  reader.readAsDataURL(rawFile)
}

// 清除上传的图标
const clearUploadedIcon = () => {
  uploadedBase64.value = ''
  emit('update:modelValue', '')
}

// 根据当前值判断图标类型
const detectIconType = (value: string | undefined): IconType => {
  if (!value) return 'element'
  if (value.startsWith('data:image/')) return 'base64'
  if (value.startsWith('http://') || value.startsWith('https://')) return 'url'
  // 检查是否是 Element Plus 图标
  if (allIcons.value.some(icon => icon.value === value)) return 'element'
  // 默认可能是 element 或 base64
  return 'element'
}

// 监听 modelValue 变化
watch(() => props.modelValue, (newValue) => {
  if (!newValue) {
    iconType.value = 'element'
    selectedIcon.value = ''
    iconUrl.value = ''
    iconBase64.value = ''
    uploadedBase64.value = ''
    return
  }

  const type = detectIconType(newValue)
  iconType.value = type

  switch (type) {
    case 'element':
      selectedIcon.value = newValue
      break
    case 'url':
      iconUrl.value = newValue
      break
    case 'base64':
      iconBase64.value = newValue
      uploadedBase64.value = newValue
      break
  }
}, { immediate: true })

// 组件挂载时初始化
onMounted(() => {
  initIconList()
})
</script>

<style scoped lang="scss">
.icon-selector {
  .icon-type-group {
    margin-bottom: 12px;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .icon-select-section,
  .icon-input-section,
  .icon-upload-section {
    width: 100%;
  }

  .icon-option {
    display: flex;
    align-items: center;
    padding: 4px 0;

    .option-icon {
      margin-right: 8px;
      font-size: 18px;
    }

    .option-label {
      font-size: 14px;
    }
  }

  .selected-icon-preview {
    font-size: 18px;
  }

  .icon-preview {
    margin-top: 12px;
    display: flex;
    align-items: center;
    gap: 12px;

    .preview-img {
      width: 32px;
      height: 32px;
      object-fit: contain;
      border: 1px solid var(--el-border-color);
      border-radius: 4px;
      padding: 4px;
      background-color: var(--el-fill-color-light);
    }
  }

  .icon-uploader {
    .upload-tip {
      margin-top: 8px;
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }
  }

  .current-value {
    margin-top: 12px;

    .value-tag {
      max-width: 100%;
      word-break: break-all;
    }
  }
}
</style>
