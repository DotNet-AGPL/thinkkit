<template>
  <div class="list-page">
    <!-- 搜索栏 -->
    <el-card class="search-card" shadow="never">
      <div class="search-form">
        <div class="search-left">
          <div class="search-form-items">
            <div class="search-item">
              <label>备注</label>
              <el-input
                v-model="queryParams.keyword"
                placeholder="请输入备注搜索"
                clearable
                @keyup.enter="handleSearch"
              />
            </div>
          </div>

          <div class="search-form-actions">
            <el-button type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>搜索
            </el-button>
            <el-button @click="handleReset">
              <el-icon><RefreshRight /></el-icon>重置
            </el-button>
          </div>
        </div>

        <div v-if="isAdmin" class="toolbar">
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>新增
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- 表格 -->
    <el-card class="table-card" shadow="never">
      <el-table
        :data="tableData"
        v-loading="loading"
        stripe
        style="width: 100%"
      >
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column label="文件名" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ parseFileName(row.fileData) }}</template>
        </el-table-column>
        <el-table-column label="大小" width="120">
          <template #default="{ row }">{{ parseFileSize(row.fileData) }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" :width="isAdmin ? 220 : 100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleDownload(row)">
              <el-icon><Download /></el-icon>下载
            </el-button>
            <template v-if="isAdmin">
              <el-button link type="primary" @click="handleEdit(row)">
                <el-icon><Edit /></el-icon>编辑
              </el-button>
              <el-button link type="danger" @click="handleDelete(row)">
                <el-icon><Delete /></el-icon>删除
              </el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="fetchData"
          @current-change="fetchData"
        />
      </div>
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="70%"
      destroy-on-close
      :close-on-click-modal="false"
      center
      align-center
    >
      <div class="dialog-scroll-outer">
        <div class="dialog-scroll-inner">
          <el-form
            ref="formRef"
            :model="formData"
            :rules="formRules"
            label-width="100px"
          >
            <el-form-item label="文件" prop="fileData">
              <GeneralFileUpload v-model="formData.fileData" single-file placeholder="请上传文件" />
            </el-form-item>
            <el-form-item label="备注" prop="remark">
              <el-input
                v-model="formData.remark"
                type="textarea"
                :rows="3"
                placeholder="请输入备注"
              />
            </el-form-item>
          </el-form>
        </div>
      </div>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Search, RefreshRight, Plus, Delete, Edit, Download } from '@element-plus/icons-vue'
import {
  getBusinessFilePage,
  getBusinessFileByCode,
  createBusinessFile,
  updateBusinessFile,
  deleteBusinessFile
} from '@/api/file/businessFileManage'
import type {
  BusinessFileManageVO,
  BusinessFileManageDTO,
  BusinessFileQueryParams
} from '@/types/file/businessFileManage'
import GeneralFileUpload from '@/components/GeneralFileUpload.vue'
import type { FileItem } from '@/components/GeneralFileUpload.vue'
import { buildApiUrl } from '@/utils/url'

// ========== 数据状态 ==========
const loading = ref(false)
const tableData = ref<BusinessFileManageVO.PageVO[]>([])
const total = ref(0)
const isAdmin = ref(false)

// ========== 查询参数 ==========
const queryParams = reactive<BusinessFileQueryParams>({
  page: 1,
  size: 10,
  keyword: ''
})

// ========== 弹窗状态 ==========
const dialogVisible = ref(false)
const dialogTitle = computed(() => (formData.code ? '编辑业务文件' : '新增业务文件'))
const submitLoading = ref(false)
const formRef = ref<FormInstance>()

// ========== 表单数据 ==========
const formData = reactive<BusinessFileManageDTO.SaveDTO>({
  code: undefined,
  fileData: '',
  remark: ''
})

// ========== 表单校验 ==========
const formRules: FormRules = {
  fileData: [{ required: true, message: '请上传文件', trigger: 'change' }]
}

// ========== 文件解析 ==========
const parseFile = (fileData?: string): FileItem | null => {
  if (!fileData) return null
  try {
    const parsed = JSON.parse(fileData)
    return Array.isArray(parsed) && parsed.length > 0 ? parsed[0] : null
  } catch {
    return null
  }
}

const formatSize = (bytes?: number) => {
  if (!bytes) return '-'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

const parseFileName = (fileData?: string) => parseFile(fileData)?.name || '-'

const parseFileSize = (fileData?: string) => formatSize(parseFile(fileData)?.size)

// ========== 数据加载 ==========
const fetchData = async () => {
  loading.value = true
  try {
    const res = await getBusinessFilePage(queryParams)
    tableData.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

// ========== 搜索操作 ==========
const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleReset = () => {
  queryParams.keyword = ''
  handleSearch()
}

// ========== 弹窗操作 ==========
const handleAdd = () => {
  Object.assign(formData, {
    code: undefined,
    fileData: '',
    remark: ''
  })
  dialogVisible.value = true
}

const handleEdit = async (row: BusinessFileManageVO.PageVO) => {
  try {
    const detail = await getBusinessFileByCode(row.code!)
    Object.assign(formData, {
      code: detail.code,
      fileData: detail.fileData || '',
      remark: detail.remark || ''
    })
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error('加载数据失败')
  }
}

const handleSubmit = async () => {
  const valid = await formRef.value?.validate()
  if (!valid) return

  submitLoading.value = true
  try {
    if (formData.code) {
      await updateBusinessFile(formData.code, formData)
      ElMessage.success('更新成功')
    } else {
      await createBusinessFile(formData)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchData()
  } finally {
    submitLoading.value = false
  }
}

// ========== 删除操作 ==========
const handleDelete = async (row: BusinessFileManageVO.PageVO) => {
  await ElMessageBox.confirm('确定删除该业务文件？', '提示', { type: 'warning' })
  await deleteBusinessFile(row.code!)
  ElMessage.success('删除成功')
  fetchData()
}

// ========== 下载 ==========
const handleDownload = async (row: BusinessFileManageVO.PageVO) => {
  const file = parseFile(row.fileData)
  const code = file?.code || ''
  if (!code) {
    ElMessage.warning('文件不存在')
    return
  }

  const token = localStorage.getItem('token') || ''
  try {
    const response = await fetch(buildApiUrl(`/sysFile/download/${code}`), {
      headers: { Authorization: `Bearer ${token}` }
    })
    if (!response.ok) throw new Error('下载失败')
    const blob = await response.blob()
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = file?.name || 'file'
    a.style.display = 'none'
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(a.href)
  } catch {
    ElMessage.error('文件下载失败')
  }
}

// ========== 初始化 ==========
onMounted(() => {
  const userInfoStr = localStorage.getItem('userInfo')
  if (userInfoStr) {
    try {
      isAdmin.value = !!JSON.parse(userInfoStr).isAdmin
    } catch {
      isAdmin.value = false
    }
  }
  fetchData()
})
</script>

<style lang="scss" scoped>
// 说明：卡片合并 / 间距 / 内边距 / 分页对齐 / 安全区 均由全局提供
// （src/styles/list-page.scss + 布局 .page-container），此处不得重复声明。

// 搜索表单样式
.search-form {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;

  .search-left {
    display: flex;
    align-items: flex-start;
    gap: 16px;
    flex: 1;
    flex-wrap: wrap;
  }

  .search-form-items {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
  }

  .search-item {
    display: flex;
    align-items: center;
    gap: 8px;

    label {
      flex-shrink: 0;
      font-size: 14px;
      color: var(--el-text-color-regular);
      white-space: nowrap;
    }

    .el-input,
    .el-select {
      width: 180px;
    }
  }

  .search-form-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }
}

// 工具栏样式（位于搜索卡内右侧，不单独成卡）
.toolbar {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

// 双层滚动容器：外层裁剪溢出，内层滚动条通过负 margin 推到裁剪区外
.dialog-scroll-outer {
  max-height: 70vh;
  overflow: hidden;
}

.dialog-scroll-inner {
  max-height: 70vh;
  overflow-y: auto;
  margin-right: -17px;
  padding-right: 17px;
}
</style>
