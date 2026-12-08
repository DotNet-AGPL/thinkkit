<template>
  <div class="list-page">
    <!-- 搜索栏 -->
    <el-card class="search-card" shadow="never">
      <div class="search-form">
        <div class="search-left">
          <div class="search-form-items">
            <div class="search-item">
              <label>标题</label>
              <el-input
                v-model="queryParams.keyword"
                placeholder="请输入标题搜索"
                clearable
                @keyup.enter="handleSearch"
              />
            </div>
            <div class="search-item">
              <label>类型</label>
              <el-select v-model="queryParams.noticeType" placeholder="全部" clearable>
                <el-option
                  v-for="item in TYPE_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </div>
            <div class="search-item">
              <label>状态</label>
              <el-select v-model="queryParams.status" placeholder="全部" clearable>
                <el-option label="启用" :value="true" />
                <el-option label="禁用" :value="false" />
              </el-select>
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

        <div class="toolbar">
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>新增
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- 表格 -->
    <el-card class="table-card" shadow="never">
      <el-table v-loading="loading" :data="tableData" stripe style="width: 100%">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="TYPE_TAG[row.noticeType] || 'info'">
              {{ getLabel(TYPE_OPTIONS, row.noticeType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="级别" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="LEVEL_TAG[row.level] || 'info'">
              {{ getLabel(LEVEL_OPTIONS, row.level) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="置顶" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isTop" size="small" type="danger">置顶</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" align="center" />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              @change="(val: boolean) => handleStatusChange(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.publishTime) }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">
              <el-icon><Edit /></el-icon>编辑
            </el-button>
            <el-button link type="danger" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>删除
            </el-button>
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
          <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
            <el-row :gutter="20">
              <el-col :span="24">
                <el-form-item label="标题" prop="title">
                  <el-input v-model="formData.title" placeholder="请输入标题" clearable maxlength="200" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="公告类型" prop="noticeType">
                  <el-select v-model="formData.noticeType" placeholder="请选择" style="width: 100%">
                    <el-option
                      v-for="item in TYPE_OPTIONS"
                      :key="item.value"
                      :label="item.label"
                      :value="item.value"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="级别" prop="level">
                  <el-select v-model="formData.level" placeholder="请选择" style="width: 100%">
                    <el-option
                      v-for="item in LEVEL_OPTIONS"
                      :key="item.value"
                      :label="item.label"
                      :value="item.value"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="发布时间" prop="publishTime">
                  <el-date-picker
                    v-model="formData.publishTime"
                    type="datetime"
                    placeholder="为空表示立即"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="过期时间" prop="expireTime">
                  <el-date-picker
                    v-model="formData.expireTime"
                    type="datetime"
                    placeholder="为空表示永久"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="排序" prop="sort">
                  <el-input-number v-model="formData.sort" :min="0" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="置顶" prop="isTop">
                  <el-switch v-model="formData.isTop" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="状态" prop="status">
                  <el-switch v-model="formData.status" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="正文" prop="content">
              <el-input
                v-model="formData.content"
                type="textarea"
                :rows="6"
                placeholder="请输入正文"
              />
            </el-form-item>
          </el-form>
        </div>
      </div>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Search, RefreshRight, Plus, Edit, Delete } from '@element-plus/icons-vue'
import {
  getNoticePage,
  getNoticeByCode,
  createNotice,
  updateNotice,
  toggleNoticeStatus,
  deleteNotice
} from '@/api/sysModule/noticeManage'
import type {
  NoticeManageVO,
  NoticeManageDTO,
  NoticeQueryParams
} from '@/types/sysModule/noticeManage'

// ========== 选项与映射 ==========
const TYPE_OPTIONS = [
  { value: 'NOTICE', label: '通知' },
  { value: 'ANNOUNCEMENT', label: '公告' },
  { value: 'MAINTENANCE', label: '维护' },
  { value: 'URGENT', label: '紧急' }
]

const TYPE_TAG: Record<string, 'primary' | 'info' | 'warning' | 'danger'> = {
  NOTICE: 'primary',
  ANNOUNCEMENT: 'info',
  MAINTENANCE: 'warning',
  URGENT: 'danger'
}

const LEVEL_OPTIONS = [
  { value: 'NORMAL', label: '普通' },
  { value: 'IMPORTANT', label: '重要' }
]

const LEVEL_TAG: Record<string, 'info' | 'danger'> = {
  NORMAL: 'info',
  IMPORTANT: 'danger'
}

const getLabel = (options: Array<{ value: string; label: string }>, value?: string) =>
  options.find((o) => o.value === value)?.label || value || '-'

const formatDateTime = (value?: string) => {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 19)
}

// ========== 数据状态 ==========
const loading = ref(false)
const tableData = ref<NoticeManageVO.PageVO[]>([])
const total = ref(0)

const queryParams = reactive<NoticeQueryParams>({
  page: 1,
  size: 10,
  keyword: '',
  noticeType: undefined,
  status: undefined
})

// ========== 弹窗 ==========
const dialogVisible = ref(false)
const dialogTitle = computed(() => (formData.code ? '编辑系统公告' : '新增系统公告'))
const submitLoading = ref(false)
const formRef = ref<FormInstance>()

const formData = reactive<NoticeManageDTO.SaveDTO>({
  code: undefined,
  title: '',
  content: '',
  noticeType: 'NOTICE',
  level: 'NORMAL',
  isTop: false,
  sort: 0,
  status: true,
  publishTime: undefined,
  expireTime: undefined
})

const formRules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }]
}

// ========== 数据加载 ==========
const fetchData = async () => {
  loading.value = true
  try {
    const res = await getNoticePage(queryParams)
    tableData.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleReset = () => {
  queryParams.keyword = ''
  queryParams.noticeType = undefined
  queryParams.status = undefined
  handleSearch()
}

// ========== 弹窗操作 ==========
const handleAdd = () => {
  Object.assign(formData, {
    code: undefined,
    title: '',
    content: '',
    noticeType: 'NOTICE',
    level: 'NORMAL',
    isTop: false,
    sort: 0,
    status: true,
    publishTime: undefined,
    expireTime: undefined
  })
  dialogVisible.value = true
}

const handleEdit = async (row: NoticeManageVO.PageVO) => {
  try {
    const detail = await getNoticeByCode(row.code!)
    Object.assign(formData, {
      code: detail.code,
      title: detail.title || '',
      content: detail.content || '',
      noticeType: detail.noticeType || 'NOTICE',
      level: detail.level || 'NORMAL',
      isTop: detail.isTop,
      sort: detail.sort,
      status: detail.status,
      publishTime: detail.publishTime ? detail.publishTime.replace('T', ' ').slice(0, 19) : undefined,
      expireTime: detail.expireTime ? detail.expireTime.replace('T', ' ').slice(0, 19) : undefined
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
      await updateNotice(formData.code, formData)
      ElMessage.success('更新成功')
    } else {
      await createNotice(formData)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchData()
  } finally {
    submitLoading.value = false
  }
}

const handleStatusChange = async (row: NoticeManageVO.PageVO, status: boolean) => {
  try {
    await toggleNoticeStatus(row.code!, status)
    ElMessage.success('更新成功')
  } catch (error) {
    console.error('更新状态失败:', error)
    ElMessage.error('操作失败')
    row.status = !status
  }
}

const handleDelete = async (row: NoticeManageVO.PageVO) => {
  await ElMessageBox.confirm('确定删除该公告？', '提示', { type: 'warning' })
  await deleteNotice(row.code!)
  ElMessage.success('删除成功')
  fetchData()
}

onMounted(fetchData)
</script>

<style lang="scss" scoped>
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
