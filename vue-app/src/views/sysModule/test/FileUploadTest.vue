<template>
  <div class="file-upload-test">
    <el-card shadow="never" class="header-card">
      <template #header>
        <div class="card-header">
          <h2>文件上传功能测试</h2>
          <p class="subtitle">测试图片上传、通用文件上传、错误场景验证、文件下载与预览功能</p>
        </div>
      </template>
    </el-card>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card shadow="hover" class="test-card">
          <template #header>
            <div class="card-header">
              <span>单张图片上传测试</span>
              <el-tag type="info" size="small">ImageUpload</el-tag>
            </div>
          </template>
          <ImageUpload
            v-model="singleImageUrl"
            :limit="1"
            :max-size="10"
            accept="image/jpeg,image/png,image/jpg"
            tip="支持 JPG、PNG 格式，最大 10MB"
          />
          <div class="result-display">
            <el-divider />
            <p><strong>上传结果：</strong></p>
            <el-input
              v-model="singleImageUrl"
              placeholder="未上传"
              clearable
              readonly
              size="small"
            >
              <template #append>
                <el-button
                  v-if="singleImageUrl"
                  :icon="Download"
                  @click="handleDownload(singleImageUrl)"
                />
              </template>
            </el-input>
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="hover" class="test-card">
          <template #header>
            <div class="card-header">
              <span>多张图片上传测试</span>
              <el-tag type="info" size="small">最多5张</el-tag>
            </div>
          </template>
          <ImageUpload
            v-model="multiImageUrls"
            :limit="5"
            :max-size="5"
            tip="最多上传5张图片，每张最大 5MB"
          />
          <div class="result-display">
            <el-divider />
            <p><strong>已上传数量：</strong>{{ multiImageUrls.length }} 张</p>
            <el-tag v-for="(url, index) in multiImageUrls" :key="index" class="url-tag">
              图片{{ index + 1 }}
            </el-tag>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card shadow="hover" class="test-card">
          <template #header>
            <div class="card-header">
              <span>通用文件上传输入框测试</span>
              <el-tag type="success" size="small">GeneralFileUpload</el-tag>
            </div>
          </template>
          <div class="url-input-test-area">
            <p class="test-tip">外观与普通输入框一致，右侧提供上传按钮，点击可下拉查看文件列表：</p>
            <el-form label-width="100px">
              <el-form-item label="多文件">
                <GeneralFileUpload
                  v-model="urlInputMultiValue"
                  :max-size="5120"
                  placeholder="点击上传，可上传多个文件"
                />
              </el-form-item>
              <el-form-item label="限定类型">
                <GeneralFileUpload
                  v-model="urlInputPdfValue"
                  accept=".pdf,.xlsx,.xls,.docx,.doc"
                  :max-size="50"
                  placeholder="仅允许上传文档"
                />
              </el-form-item>
              <el-form-item label="单文件">
                <GeneralFileUpload
                  v-model="urlInputSingleValue"
                  single-file
                  :max-size="50"
                  placeholder="仅允许上传单个文件"
                />
              </el-form-item>
              <el-form-item label="只读模式">
                <GeneralFileUpload
                  v-model="urlInputReadonlyValue"
                  readonly
                  placeholder="只读模式，不可上传和删除"
                />
              </el-form-item>
            </el-form>
          </div>
          <div class="result-display">
            <el-divider />
            <p><strong>多文件值：</strong>{{ displayFileNames(urlInputMultiValue) }}</p>
            <p><strong>限定类型值：</strong>{{ displayFileNames(urlInputPdfValue) }}</p>
            <p><strong>单文件值：</strong>{{ displaySingleFileName(urlInputSingleValue) }}</p>
            <p><strong>只读模式值：</strong>{{ displayFileNames(urlInputReadonlyValue) }}</p>
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="hover" class="test-card">
          <template #header>
            <div class="card-header">
              <span>错误场景验证</span>
              <el-tag type="danger" size="small">真实测试</el-tag>
            </div>
          </template>
          <div class="error-test-area">
            <p class="test-tip">请准备以下测试文件进行真实上传：</p>
            <el-space direction="vertical" :size="10">
              <el-alert
                title="超大文件测试"
                type="warning"
                :closable="false"
              >
                准备一个 >50MB 的文件（如视频文件），尝试上传验证大小限制提示
              </el-alert>
              <el-alert
                title="错误类型测试"
                type="warning"
                :closable="false"
              >
                准备一个 .exe 或 .bat 文件，尝试上传验证类型限制提示
              </el-alert>
              <el-alert
                title="数量超限测试"
                type="warning"
                :closable="false"
              >
                在单张图片上传区域尝试上传多张图片，验证数量限制提示
              </el-alert>
            </el-space>
          </div>
          <div class="result-display">
            <el-divider />
            <p><strong>测试日志：</strong></p>
            <el-input
              v-model="errorTestLog"
              type="textarea"
              :rows="3"
              placeholder="测试过程中观察错误提示信息并记录..."
              size="small"
            />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="hover" class="file-list-card">
      <template #header>
        <div class="card-header">
          <span>已上传文件列表</span>
          <el-button
            type="primary"
            size="small"
            :icon="Refresh"
            @click="loadUploadedFiles"
          >
            刷新列表
          </el-button>
        </div>
      </template>
      <el-table
        v-loading="loading"
        :data="uploadedFiles"
        stripe
        border
        style="width: 100%"
      >
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="文件名" min-width="200">
          <template #default="{ row }">
            <el-tooltip :content="row.name" placement="top">
              <span class="file-name">{{ row.name }}</span>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column prop="fileSizeDisplay" label="大小" width="100" />
        <el-table-column prop="fileType" label="类型" width="80">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.fileType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="上传时间" width="180" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-space>
              <el-button
                type="success"
                size="small"
                :icon="View"
                @click="handleViewFile(row.url)"
              >
                查看
              </el-button>
              <el-button
                type="primary"
                size="small"
                :icon="Download"
                @click="handleDownloadFile(row)"
              >
                下载
              </el-button>
              <el-button
                v-if="isTextFile(row.fileType)"
                type="info"
                size="small"
                :icon="Document"
                @click="handlePreviewFile(row.url)"
              >
                预览
              </el-button>
              <el-button
                type="danger"
                size="small"
                :icon="Delete"
                @click="handleDeleteFile(row.code)"
              >
                删除
              </el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadUploadedFiles"
          @current-change="loadUploadedFiles"
        />
      </div>
    </el-card>


  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download, View, Delete, Refresh, Document } from '@element-plus/icons-vue'
import type { FileItem } from '@/components/GeneralFileUpload.vue'
import type { SysFileVo, FileQueryParams } from '@/types/sysModule/file'
import {
  getFilePage,
  downloadFileByCode,
  deleteFile
} from '@/api/sysModule/file'
import ImageUpload from '@/components/ImageUpload.vue'
import GeneralFileUpload from '@/components/GeneralFileUpload.vue'

function parseFileList(val: string): FileItem[] {
  if (!val) return []
  try { return JSON.parse(val) as FileItem[] } catch { return [] }
}

function displayFileNames(val: string) {
  const list = parseFileList(val)
  return list.length ? list.map(f => f.name).join(', ') : '未填写'
}

function displaySingleFileName(val: string) {
  const list = parseFileList(val)
  return list.length > 0 && list[0] ? list[0].name : '未填写'
}

const singleImageUrl = ref('')
const multiImageUrls = ref<string[]>([])
const urlInputMultiValue = ref('')
const urlInputPdfValue = ref('')
const urlInputSingleValue = ref('')
const urlInputReadonlyValue = ref('[{"code":"test-001","name":"示例文件.pdf","url":"test.pdf","size":102400}]')
const errorTestLog = ref('')

const loading = ref(false)
const uploadedFiles = ref<SysFileVo[]>([])
const total = ref(0)

const queryParams = reactive<FileQueryParams>({
  pageNum: 1,
  pageSize: 10
})



onMounted(() => {
  loadUploadedFiles()
})

async function loadUploadedFiles() {
  try {
    loading.value = true
    const result = await getFilePage(queryParams)
    uploadedFiles.value = result.records
    total.value = result.total
  } catch (error) {
    ElMessage.error('加载文件列表失败')
  } finally {
    loading.value = false
  }
}

function getFileNameFromResponse(response: Response): string {
  const disposition = response.headers.get('Content-Disposition') || ''
  // 优先 RFC 5987：filename*=UTF-8''%xx...
  const star = disposition.match(/filename\*\s*=\s*UTF-8''([^;\s]+)/i)
  if (star?.[1]) {
    try {
      return decodeURIComponent(star[1])
    } catch {
      // 解码失败则回退
    }
  }
  // 回退：filename="..."
  const plain = disposition.match(/filename\s*=\s*"?([^";]+)"?/i)
  return plain?.[1] ?? ''
}

async function downloadWithToken(code: string, fallbackName: string) {
  if (!code) return
  const token = localStorage.getItem('token') || ''
  try {
    const response = await fetch(downloadFileByCode(code), {
      headers: { Authorization: `Bearer ${token}` }
    })
    if (!response.ok) throw new Error('下载失败')
    const blob = await response.blob()
    const fileName = getFileNameFromResponse(response) || fallbackName
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = fileName
    a.style.display = 'none'
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(a.href)
  } catch {
    ElMessage.error('文件下载失败')
  }
}

function handleDownload(code: string) {
  downloadWithToken(code, code)
}

function handleViewFile(url: string) {
  if (!url) return
  window.open(url, '_blank')
}

function handleDownloadFile(row: SysFileVo) {
  downloadWithToken(row.code, row.name)
}

function handlePreviewFile(url: string) {
  if (!url) return
  window.open(url, '_blank')
}

async function handleDeleteFile(code: string) {
  try {
    await ElMessageBox.confirm('确定要删除此文件吗？', '删除确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await deleteFile(code)
    ElMessage.success('文件已删除')
    await loadUploadedFiles()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('文件删除失败')
    }
  }
}

function isTextFile(fileType: string): boolean {
  const textExtensions = [
    'txt',
    'log',
    'md',
    'json',
    'xml',
    'yaml',
    'yml',
    'properties',
    'conf',
    'ini',
    'csv',
    'sql',
    'js',
    'ts',
    'css',
    'html',
    'htm',
    'java',
    'py',
    'sh',
    'bat',
    'cmd'
  ]
  return textExtensions.includes(fileType.toLowerCase())
}
</script>

<style scoped lang="scss">
.file-upload-test {
  padding: 20px;

  .header-card {
    margin-bottom: 20px;

    .card-header {
      h2 {
        margin: 0;
        font-size: 24px;
        color: var(--el-text-color-primary);
      }

      .subtitle {
        margin: 10px 0 0;
        font-size: 14px;
        color: var(--el-text-color-secondary);
      }
    }
  }

  .test-card {
    margin-bottom: 20px;

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 16px;
      font-weight: bold;
    }

    .result-display {
      margin-top: 20px;

      p {
        margin: 10px 0;
        font-size: 14px;
        color: var(--el-text-color-regular);
      }

      .url-tag {
        margin-right: 8px;
      }
    }

    .url-input-test-area {
      .test-tip {
        font-size: 14px;
        color: var(--el-text-color-regular);
        margin-bottom: 10px;
      }
    }

    .error-test-area {
      padding: 10px 0;

      .test-tip {
        font-size: 14px;
        color: var(--el-text-color-regular);
        margin-bottom: 10px;
      }
    }
  }

  .file-list-card {
    margin-top: 20px;

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 16px;
      font-weight: bold;
    }

    .file-name {
      display: inline-block;
      max-width: 180px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .pagination-wrapper {
      margin-top: 20px;
      display: flex;
      justify-content: center;
    }
  }
}

</style>