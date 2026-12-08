<template>
  <div class="operation-config-container list-page">
    <!-- 搜索表单 -->
    <el-card class="search-card" shadow="never">
      <el-form :inline="true" :model="searchParams" class="search-form">
        <el-form-item label="实体名称">
          <el-input
            v-model="searchParams.entityName"
            placeholder="请输入实体名称"
            clearable
            class="search-input"
            @clear="handleReset"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="handleReset">
            <el-icon><RefreshRight /></el-icon>
            重置
          </el-button>
        </el-form-item>
        <el-form-item class="search-actions-add">
          <el-button type="primary" v-auth authId="data-intercept-add" @click="handleAdd">
            <el-icon><Plus /></el-icon>新增配置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 数据表格 - PC端 -->
    <el-card v-if="!isMobile" class="table-card" shadow="never">
      <el-table :data="tableData" v-loading="loading" stripe border>
        <el-table-column prop="entityName" label="实体名称" min-width="150" />
        <el-table-column prop="tableName" label="表名" min-width="150" />
        <el-table-column prop="tableComment" label="表注释" min-width="150" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.interceptEnabled"
              @change="(val: boolean) => handleStatusChange(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="interceptOperations" label="操作" min-width="150">
          <template #default="{ row }">
            <el-tag v-for="op in parseColumns(row.interceptOperations)" :key="op" size="small" style="margin-right: 4px">
              {{ op }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="pkColumn" label="主键字段" min-width="120" />
        <el-table-column prop="bizKeyColumn" label="业务标识" min-width="120">
          <template #default="{ row }">
            <span>{{ row.bizKeyColumn || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link v-auth authId="data-intercept-edit" @click="handleEdit(row)">
              编辑
            </el-button>
            <el-button type="danger" link v-auth authId="data-intercept-delete" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 - PC端 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pageParams.page"
          v-model:page-size="pageParams.size"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <!-- 移动端卡片列表 -->
    <div v-else class="mobile-card-list">
      <div v-if="loading" class="loading-wrapper">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>加载中...</span>
      </div>

      <template v-else>
        <el-card
          v-for="item in tableData"
          :key="item.id"
          class="mobile-card"
          shadow="hover"
        >
          <div class="card-header">
            <div class="card-title-row">
              <span class="card-title">{{ item.tableName }}</span>
              <el-switch
                v-model="item.interceptEnabled"
                @change="(val: boolean) => handleStatusChange(item, val)"
              />
            </div>
          </div>

          <div class="card-body">
            <div class="card-row">
              <span class="label">表名：</span>
              <span class="value">{{ item.tableName || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">表注释：</span>
              <span class="value">{{ item.tableComment || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">拦截操作：</span>
              <span class="value">
                <el-tag v-for="op in parseColumns(item.interceptOperations)" :key="op" size="small" style="margin-right: 4px">
                  {{ op }}
                </el-tag>
              </span>
            </div>
            <div class="card-row">
              <span class="label">主键字段：</span>
              <span class="value">{{ item.pkColumn || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="label">业务标识：</span>
              <span class="value">{{ item.bizKeyColumn || '-' }}</span>
            </div>
          </div>

          <div class="card-footer">
            <el-button type="primary" link v-auth authId="data-intercept-edit" @click="handleEdit(item)">
              编辑
            </el-button>
            <el-button type="danger" link v-auth authId="data-intercept-delete" @click="handleDelete(item)">
              删除
            </el-button>
          </div>
        </el-card>

        <!-- 移动端简化分页 -->
        <div class="mobile-pagination">
          <el-pagination
            v-model:current-page="pageParams.page"
            v-model:page-size="pageParams.size"
            :total="total"
            layout="prev, pager, next"
            :small="true"
            @current-change="handlePageChange"
          />
          <div class="total-info">
            共 {{ total }} 条
          </div>
        </div>

        <!-- 空状态 -->
        <el-empty v-if="tableData.length === 0" description="暂无数据" />
      </template>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑配置' : '新增配置'"
      :width="isMobile ? '100%' : '600px'"
      :fullscreen="isMobile"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        :label-position="isMobile ? 'top' : 'right'"
        :label-width="isMobile ? '100%' : '120px'"
      >
        <el-form-item label="实体名称" prop="entityClass">
          <el-select
            v-model="formData.entityClass"
            placeholder="请选择实体"
            clearable
            style="width: 100%"
            :disabled="isEdit"
            @change="handleEntityChange"
          >
            <el-option
              v-for="entity in entityList"
              :key="entity.entityClass"
              :label="entity.entityName"
              :value="entity.entityClass"
            >
              <span>{{ entity.entityName }}</span>
              <span style="color: var(--el-text-color-secondary); font-size: 12px; margin-left: 8px;">{{ entity.tableName }}</span>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="表注释" prop="tableComment">
          <el-input v-model="formData.tableComment" placeholder="请输入表注释" clearable disabled />
        </el-form-item>

        <el-form-item label="开启拦截">
          <el-switch v-model="formData.interceptEnabled" />
        </el-form-item>

        <el-form-item label="拦截操作" prop="interceptOperations">
          <el-select
            v-model="formData.interceptOperations"
            multiple
            placeholder="请选择拦截操作"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="op in operationOptions"
              :key="op.value"
              :label="op.label"
              :value="op.value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="主键字段" prop="pkColumn">
          <el-select
            v-model="formData.pkColumn"
            placeholder="请选择主键字段"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="field in primaryKeyOptions"
              :key="field.fieldName"
              :label="field.fieldName"
              :value="field.fieldName"
            >
              <span>{{ field.fieldName }}</span>
              <span style="color: var(--el-text-color-secondary); font-size: 12px; margin-left: 8px;">{{ field.fieldType }}</span>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="业务标识字段">
          <el-select
            v-model="formData.bizKeyColumn"
            placeholder="请选择业务标识字段"
            style="width: 100%"
            clearable
          >
            <el-option
              v-for="field in fieldOptions"
              :key="field.fieldName"
              :label="field.fieldName"
              :value="field.fieldName"
            >
              <span>{{ field.fieldName }}</span>
              <span style="color: var(--el-text-color-secondary); font-size: 12px; margin-left: 8px;">{{ field.fieldType }}</span>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="忽略字段">
          <el-select
            v-model="formData.ignoreColumns"
            multiple
            placeholder="请选择忽略字段"
            style="width: 100%"
            clearable
          >
            <el-option
              v-for="field in fieldOptions"
              :key="field.fieldName"
              :label="field.fieldName"
              :value="field.fieldName"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="敏感字段">
          <el-select
            v-model="formData.sensitiveColumns"
            multiple
            placeholder="请选择敏感字段"
            style="width: 100%"
            clearable
          >
            <el-option
              v-for="field in fieldOptions"
              :key="field.fieldName"
              :label="field.fieldName"
              :value="field.fieldName"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="排序号">
          <el-input-number v-model="formData.tableSort" :min="0" :max="9999" controls-position="right" style="width: 100%" />
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitLoading">确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, RefreshRight, Loading } from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { OperationConfigManageDto, OperationConfigQueryParams } from '@/types/sysModule/operationConfig'
import {
  getOperationConfigPage,
  getAvailableEntities,
  getTableFields,
  createOperationConfig,
  updateOperationConfig,
  deleteOperationConfig,
  toggleOperationConfig
} from '@/api/sysModule/operationConfig'
import { useResponsive } from '@/composables/useResponsive'

const { isMobile } = useResponsive()

const loading = ref(false)
const tableData = ref<OperationConfigManageDto.Config[]>([])
const total = ref(0)
const pageParams = reactive<OperationConfigQueryParams>({
  page: 1,
  size: 10,
  tableName: undefined
})
const searchParams = reactive({
  entityName: ''
})

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitLoading = ref(false)
const formRef = ref<FormInstance>()

const entityList = ref<OperationConfigManageDto.EntityInfo[]>([])
const entityFields = ref<OperationConfigManageDto.FieldInfo[]>([])

const operationOptions = [
  { label: '新增 (INSERT)', value: 'INSERT' },
  { label: '修改 (UPDATE)', value: 'UPDATE' },
  { label: '删除 (DELETE)', value: 'DELETE' }
]

const primaryKeyOptions = computed(() => 
  entityFields.value.filter(f => f.isPrimaryKey)
)

const fieldOptions = computed(() => entityFields.value)

const formData = reactive({
  id: undefined as number | undefined,
  code: undefined as string | undefined,
  entityClass: '',
  tableName: '',
  tableComment: '',
  interceptEnabled: true,
  interceptOperations: [] as string[],
  pkColumn: '',
  pkType: '',
  bizKeyColumn: '',
  bizKeyName: '',
  ignoreColumns: [] as string[],
  sensitiveColumns: [] as string[],
  tableSort: 0
})

const formRules: FormRules = {
  entityClass: [{ required: true, message: '请选择实体', trigger: 'change' }],
  tableComment: [{ required: true, message: '请输入表注释', trigger: 'blur' }],
  interceptOperations: [{ required: true, message: '请选择拦截操作', trigger: 'change', type: 'array' }],
  pkColumn: [{ required: true, message: '请选择主键字段', trigger: 'change' }]
}

const parseColumns = (columns: string): string[] => 
  columns ? columns.split(',').filter(Boolean) : []

const formatColumns = (fields: string[]): string => fields.join(',')

const loadData = async () => {
  loading.value = true
  try {
    const res = await getOperationConfigPage({
      page: pageParams.page,
      size: pageParams.size,
      tableName: searchParams.entityName || undefined
    })
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error('加载配置列表失败:', error)
    ElMessage.error('加载配置列表失败')
  } finally {
    loading.value = false
  }
}

const loadEntityList = async () => {
  try {
    entityList.value = await getAvailableEntities()
  } catch (error) {
    console.error('加载实体列表失败:', error)
  }
}

const handleEntityChange = async (entityClass: string) => {
  const entity = entityList.value.find(e => e.entityClass === entityClass)
  if (!entity) return

  formData.tableName = entity.tableName
  formData.tableComment = entity.tableComment
  formData.pkColumn = ''
  formData.bizKeyColumn = ''
  formData.ignoreColumns = []
  formData.sensitiveColumns = []

  try {
    const fields = await getTableFields(entity.tableName)
    entityFields.value = fields

    const pkField = fields.find(f => f.isPrimaryKey)
    if (pkField) {
      formData.pkColumn = pkField.fieldName
      formData.pkType = pkField.fieldType
    }
  } catch (error) {
    console.error('加载字段列表失败:', error)
    ElMessage.error('加载字段列表失败')
  }
}

const handleSearch = () => {
  pageParams.page = 1
  loadData()
}

// 重置查询条件
const handleReset = () => {
  searchParams.entityName = ''
  pageParams.page = 1
  loadData()
}

const handleSizeChange = (size: number) => {
  pageParams.size = size
  loadData()
}

const handlePageChange = (page: number) => {
  pageParams.page = page
  loadData()
}

const handleStatusChange = async (row: OperationConfigManageDto.Config, enabled: boolean) => {
  try {
    await toggleOperationConfig(row.code, enabled)
    ElMessage.success('状态更新成功')
  } catch (error) {
    console.error('更新状态失败:', error)
    ElMessage.error('操作失败')
    row.interceptEnabled = !enabled
  }
}

const resetForm = () => {
  formData.id = undefined
  formData.code = undefined
  formData.entityClass = ''
  formData.tableName = ''
  formData.tableComment = ''
  formData.interceptEnabled = true
  formData.interceptOperations = []
  formData.pkColumn = ''
  formData.pkType = ''
  formData.bizKeyColumn = ''
  formData.bizKeyName = ''
  formData.ignoreColumns = []
  formData.sensitiveColumns = []
  formData.tableSort = 0
  entityFields.value = []
}

const handleAdd = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const handleEdit = async (row: OperationConfigManageDto.Config) => {
  isEdit.value = true
  resetForm()

  Object.assign(formData, {
    id: row.id,
    code: row.code,
    entityClass: row.entityClass,
    tableName: row.tableName,
    tableComment: row.tableComment,
    interceptEnabled: row.interceptEnabled,
    interceptOperations: parseColumns(row.interceptOperations),
    pkColumn: row.pkColumn,
    pkType: row.pkType,
    bizKeyColumn: row.bizKeyColumn,
    bizKeyName: row.bizKeyName,
    ignoreColumns: parseColumns(row.ignoreColumns),
    sensitiveColumns: parseColumns(row.sensitiveColumns),
    tableSort: row.tableSort
  })

  try {
    const fields = await getTableFields(row.tableName)
    entityFields.value = fields
  } catch (error) {
    console.error('加载字段列表失败:', error)
  }

  dialogVisible.value = true
}

const handleDelete = async (row: OperationConfigManageDto.Config) => {
  try {
    await ElMessageBox.confirm('确定要删除该配置吗？', '提示', { type: 'warning' })
    await deleteOperationConfig(row.code)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('操作失败')
    }
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return

    submitLoading.value = true
    try {
      const submitData = {
        entityClass: formData.entityClass,
        tableName: formData.tableName,
        tableComment: formData.tableComment,
        interceptEnabled: formData.interceptEnabled,
        interceptOperations: formatColumns(formData.interceptOperations),
        pkColumn: formData.pkColumn,
        pkType: formData.pkType,
        bizKeyColumn: formData.bizKeyColumn,
        bizKeyName: formData.bizKeyName,
        ignoreColumns: formatColumns(formData.ignoreColumns),
        sensitiveColumns: formatColumns(formData.sensitiveColumns),
        tableSort: formData.tableSort
      }

      if (isEdit.value && formData.code) {
        await updateOperationConfig(formData.code, submitData)
        ElMessage.success('更新成功')
      } else {
        await createOperationConfig(submitData)
        ElMessage.success('创建成功')
      }

      dialogVisible.value = false
      loadData()
    } catch (error) {
      console.error('保存失败:', error)
      ElMessage.error('操作失败')
    } finally {
      submitLoading.value = false
    }
  })
}

onMounted(() => {
  loadData()
  loadEntityList()
})
</script>

<style scoped lang="scss">
.operation-config-container {
  // 响应式容器
  @media screen and (max-width: 768px) {
    padding-bottom: 20px;
  }
}

// 搜索表单样式


.search-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;

  .search-input {
    width: 220px;
  }

  :deep(.el-form-item) {
    margin-bottom: 16px;
    margin-right: 0;
  }

  :deep(.el-form-item__label) {
    min-width: 60px;
  }

  // 新增按钮靠右（与搜索/重置同一行）
  :deep(.search-actions-add) {
    margin-left: auto;
  }

  @media screen and (max-width: 768px) {
    .search-input {
      width: 100%;
    }
  }
}

// 表格卡片


// 分页样式


// ============================================
// 移动端卡片列表样式
// ============================================
.mobile-card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 0 12px;

  .loading-wrapper {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 40px 0;
    color: var(--el-text-color-secondary);

    .el-icon {
      font-size: 32px;
      margin-bottom: 8px;
    }
  }
}

.mobile-card {
  .card-header {
    margin-bottom: 12px;

    .card-title-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }

    .card-title {
      font-weight: 600;
      font-size: 16px;
      color: var(--el-text-color-primary);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      flex: 1;
      margin-right: 8px;
    }
  }

  .card-body {
    .card-row {
      display: flex;
      margin-bottom: 8px;
      font-size: 14px;
      line-height: 1.5;

      .label {
        color: var(--el-text-color-secondary);
        min-width: 80px;
        flex-shrink: 0;
      }

      .value {
        color: var(--el-text-color-primary);
        flex: 1;
        word-break: break-all;
      }
    }
  }

  .card-footer {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px solid var(--el-border-color-lighter);
  }
}

// 移动端分页
.mobile-pagination {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 16px 0;

  .total-info {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }
}

// 对话框底部按钮
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;

  @media screen and (max-width: 768px) {
    flex-direction: column;

    .el-button {
      width: 100%;
    }
  }
}

// ============================================
// 响应式断点样式
// ============================================
@media screen and (max-width: 768px) {
  .operation-config-container {
    padding: 12px;
    padding-bottom: 80px;
  }

  .search-card {
    margin-bottom: 12px;

    :deep(.el-card__body) {
      padding: 12px;
    }
  }

  .search-form {
    :deep(.el-form-item) {
      margin-bottom: 12px;
      width: 100%;
      display: flex;
      flex-direction: row;
      align-items: center;
      flex-wrap: nowrap;

      .el-form-item__label {
        flex-shrink: 0;
        width: auto !important;
        max-width: 80px;
        min-width: 60px;
        text-align: left;
        padding-right: 8px;
        line-height: 1.5;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .el-form-item__content {
        flex: 1;
        margin-left: 0 !important;
        width: 0;
      }
    }
  }

  // 隐藏PC端表格卡片
  .table-card {
    display: none;
  }

  // 移动端卡片列表统一样式
  .mobile-card-list {
    padding: 0;
    padding-bottom: 16px;

    .mobile-card {
      margin-bottom: 12px;
    }
  }

  // 移动端分页固定在底部
  .mobile-pagination {
    position: fixed;
    bottom: 0;
    left: 0;
    right: 0;
    background: var(--el-color-white);
    padding: 12px 16px;
    box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.1);
    z-index: 100;
    display: flex;
    flex-direction: row;
    justify-content: space-between;
    align-items: center;

    .total-info {
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }
  }
}

@media screen and (min-width: 769px) {
  // 隐藏移动端卡片列表
  .mobile-card-list {
    display: none;
  }
}
</style>
