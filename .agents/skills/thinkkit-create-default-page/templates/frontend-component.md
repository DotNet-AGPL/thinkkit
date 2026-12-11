# 前端 Vue 组件模板

> 根据 MD 文档中的字段定义动态生成 Vue 组件。
> 包含搜索表单、表格、卡片列表、弹窗表单、导入导出等功能。

文件路径：`vue-app/src/views/{module}/{PageName}.vue`

> ⚠️ **主键使用 `code`**：列表选择、详情加载、更新、删除均以 `code` 为准（`selectedCodes: string[]`、`get{EntityName}ByCode`、`update{EntityName}(code, data)`、`delete{EntityName}(code)`）。

> 🔒 **删除是敏感操作**：列表行的删除按钮必须带权限标识 `v-auth="'{aggregate}:{page}:delete'"`，后端 DELETE 端点校验同一权限码，**禁止裸删除**。
> 子表弹窗内的「删除」仅移除本地行（不落库），不需要权限标识，不要与列表删除混淆。

> 👁 **双击查看**：表格行双击打开同一弹窗的只读模式（标题「查看」，主表单 `:disabled`，子表控件逐个禁用并隐藏新增/删除，底部仅「关闭」）；双击「操作」列或选择列不触发。

> ⭐ **单据实体（需要审批）**：列表必须有状态列与筛选；用共享组件与常量，**不要**在页面内自造状态映射。
> ```vue
> <el-table-column label="单据状态" width="100">
>   <template #default="{ row }"><BillStatusTag :status="row.billStatus" /></template>
> </el-table-column>
>
> <el-select v-model="queryParams.billStatus" clearable placeholder="全部状态">
>   <el-option v-for="o in BILL_STATUS_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
> </el-select>
> ```
> 按钮按状态显隐（提交/作废仅 `DRAFT`，通过/驳回/终止仅 `IN_APPROVAL`），并叠加 `v-auth`（`bill:submit` / `bill:approve` / `bill:close`）。

```vue
<template>
  <div class="list-page">
    <!-- 搜索栏 -->
    <el-card class="search-card" shadow="never">
      <div class="search-form">
        <!-- 左侧：搜索表单 + 搜索重置按钮 -->
        <div class="search-left">
          <div class="search-form-items">
            <div class="search-item">
              <label>名称</label>
              <el-input
                v-model="queryParams.keyword"
                placeholder="请输入名称搜索"
                clearable
              />
            </div>
            <div class="search-item">
              <label>状态</label>
              <el-select
                v-model="queryParams.status"
                placeholder="请选择"
                clearable
              >
                <el-option label="启用" value="ENABLED" />
                <el-option label="禁用" value="DISABLED" />
              </el-select>
            </div>
            <div class="search-item">
              <label>{关联实体中文名}</label>
              <el-select
                v-model="queryParams.{refEntity}Code"
                placeholder="请选择"
                clearable
                filterable
              >
                <el-option
                  v-for="item in {refEntity}Options"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </div>
          </div>
          
          <!-- PC端搜索重置按钮 -->
          <div class="search-form-actions">
            <el-button type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>搜索
            </el-button>
            <el-button @click="handleReset">
              <el-icon><RefreshRight /></el-icon>重置
            </el-button>
          </div>
        </div>
        
        <!-- 右侧：工具栏按钮 -->
        <div class="toolbar">
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>新增
          </el-button>
          <el-dropdown @command="handleExportCommand">
            <el-button>
              <el-icon><Download /></el-icon>导出
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="current">导出当前页</el-dropdown-item>
                <el-dropdown-item command="all">导出全部</el-dropdown-item>
                <el-dropdown-item command="selected" :disabled="selectedCodes.length === 0">
                  导出选中 ({{ selectedCodes.length }})
                </el-dropdown-item>
                <el-dropdown-item divided command="template">下载导入模板</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-upload
            :show-file-list="false"
            :before-upload="handleImport"
            accept=".xlsx,.xls,.csv"
          >
            <el-button>
              <el-icon><Upload /></el-icon>导入
            </el-button>
          </el-upload>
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
        @selection-change="handleSelectionChange"
        @row-dblclick="handleRowDblClick"
      >
        <el-table-column type="selection" width="50" />
        <el-table-column prop="name" label="名称" min-width="120" show-overflow-tooltip />
        <el-table-column prop="code" label="编码" min-width="120" show-overflow-tooltip />
        <el-table-column prop="{refEntity}Name" label="{关联实体中文名}" min-width="120" />
        <el-table-column prop="sort" label="排序" min-width="80" align="center" />
        <el-table-column prop="status" label="状态" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="StatusMap[row.status]?.type || 'info'" size="small">
              {{ StatusMap[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="170" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">
              <el-icon><Edit /></el-icon>
            </el-button>
            <el-button link type="danger" v-auth="'{aggregate}:{page}:delete'" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- PC端分页 -->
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
      <!-- 双层滚动容器：外层裁剪溢出，内层滚动条通过负 margin 推到裁剪区外 -->
      <div class="dialog-scroll-outer">
        <div class="dialog-scroll-inner">
        <!-- 基本信息表单（始终显示） -->
        <el-form
          ref="formRef"
          :model="formData"
          :rules="formRules"
          :disabled="isReadonly"
          label-width="100px"
        >
          <!-- 主表字段表单 -->
          <!-- 第 1 行：核心字段 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="名称" prop="name">
                <el-input v-model="formData.name" placeholder="请输入名称" clearable />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="编码" prop="code">
                <el-input v-model="formData.code" placeholder="请输入编码" clearable />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第 2 行：关联字段 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="{关联实体中文名}" prop="{refEntity}Code">
                <el-select
                  v-model="formData.{refEntity}Code"
                  placeholder="请选择{关联实体中文名}"
                  clearable
                  style="width: 100%"
                >
                  <el-option
                    v-for="item in {refEntity}Options"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="排序" prop="sort">
                <el-input-number v-model="formData.sort" :min="0" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第 3 行：状态配置 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="状态" prop="status">
                <el-select
                  v-model="formData.status"
                  placeholder="请选择"
                  clearable
                  style="width: 100%"
                >
                  <el-option label="启用" value="ENABLED" />
                  <el-option label="禁用" value="DISABLED" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 最后：长文本字段 -->
          <el-form-item label="备注" prop="remark">
            <el-input
              v-model="formData.remark"
              type="textarea"
              :rows="3"
              placeholder="请输入备注"
            />
          </el-form-item>
        </el-form>

        <!-- 子实体 Tab（有子实体时显示） -->
        <el-tabs v-if="hasSubEntities" v-model="activeTab" type="border-card">
          <!-- 多子实体 Tab（循环生成，支持 0/1/N 个子实体） -->
          <el-tab-pane
            v-for="sub in subEntities"
            :key="sub.key"
            :label="sub.name"
            :name="sub.key"
          >
            <div v-if="!isReadonly" class="sub-table-toolbar">
              <el-button type="primary" @click="handleAddSubEntity(sub.key)">
                <el-icon><Plus /></el-icon>新增
              </el-button>
            </div>
            <el-table
              :data="formData[sub.key]"
              border
              stripe
              style="width: 100%"
            >
              <!-- 子表字段列（根据子实体字段动态生成） -->
              <!-- 示例：渠道名称列 -->
              <el-table-column label="渠道名称" min-width="150">
                <template #default="{ row }">
                  <el-input v-model="row.channelName" placeholder="请输入渠道名称" clearable :disabled="isReadonly" />
                </template>
              </el-table-column>
              <!-- 示例：联系人列 -->
              <el-table-column label="联系人" min-width="100">
                <template #default="{ row }">
                  <el-input v-model="row.contactPerson" placeholder="请输入联系人" clearable :disabled="isReadonly" />
                </template>
              </el-table-column>
              <!-- 示例：联系电话列 -->
              <el-table-column label="联系电话" min-width="120">
                <template #default="{ row }">
                  <el-input v-model="row.contactPhone" placeholder="请输入联系电话" clearable :disabled="isReadonly" />
                </template>
              </el-table-column>
              <!-- 示例：合作状态下拉列 -->
              <el-table-column label="合作状态" width="120">
                <template #default="{ row }">
                  <el-select v-model="row.cooperationStatus" placeholder="请选择" clearable style="width: 100%" :disabled="isReadonly">
                    <el-option label="合作中" value="1" />
                    <el-option label="已暂停" value="2" />
                    <el-option label="已终止" value="3" />
                  </el-select>
                </template>
              </el-table-column>
              <!-- 示例：信用评级下拉列 -->
              <el-table-column label="信用评级" width="100">
                <template #default="{ row }">
                  <el-select v-model="row.creditRating" placeholder="请选择" clearable style="width: 100%" :disabled="isReadonly">
                    <el-option label="优" value="1" />
                    <el-option label="良" value="2" />
                    <el-option label="中" value="3" />
                    <el-option label="差" value="4" />
                  </el-select>
                </template>
              </el-table-column>
              <!-- 示例：是否默认开关列 -->
              <el-table-column label="默认" width="60">
                <template #default="{ row }">
                  <el-switch v-model="row.isDefault" :disabled="isReadonly" />
                </template>
              </el-table-column>
              <!-- 操作列（只读查看时隐藏） -->
              <el-table-column v-if="!isReadonly" label="操作" width="80" fixed="right">
                <template #default="{ $index }">
                  <el-button type="danger" link @click="handleRemoveSubEntity(sub.key, $index)">
                    删除
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
        </div>
      </div>

      <template #footer>
        <el-button v-if="isReadonly" @click="dialogVisible = false">关闭</el-button>
        <template v-else>
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
            确定
          </el-button>
        </template>
      </template>
    </el-dialog>

    <!-- 导入结果弹窗 -->
    <el-dialog v-model="importResultVisible" title="导入结果" width="500px">
      <el-result
        :icon="importResult.failed === 0 ? 'success' : 'warning'"
        :title="`成功导入 ${importResult.success} 条数据`"
      >
        <template #sub-title>
          <span v-if="importResult.failed > 0">
            失败 {{ importResult.failed }} 条，共 {{ importResult.total }} 条
          </span>
          <span v-else>共 {{ importResult.total }} 条</span>
        </template>
        <template #extra>
          <el-table v-if="importResult.errors?.length" :data="importResult.errors" max-height="200">
            <el-table-column prop="row" label="行号" width="80" />
            <el-table-column prop="field" label="字段" width="100" />
            <el-table-column prop="message" label="错误信息" />
          </el-table>
        </template>
      </el-result>
      <template #footer>
        <el-button type="primary" @click="importResultVisible = false">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type TableColumnCtx } from 'element-plus'
import { Search, RefreshRight, Plus, Delete, Edit, Download, Upload, ArrowDown, Loading } from '@element-plus/icons-vue'
import {
  get{EntityName}Page,
  get{EntityName}ByCode,
  create{EntityName},
  update{EntityName},
  delete{EntityName},
  get{EntityName}Options,
  batchCreate{EntityName}
} from '@/api/{module}/{pageName}'
import type {
  {PageName}VO,
  {PageName}DTO,
  {EntityName}QueryParams
} from '@/types/{module}/{pageName}'
// 若有关联实体下拉，还需要导入（类型从本页大 Vo 取内嵌 OptionVO）：
// import { get{EntityName}{RefEntity}Options } from '@/api/{module}/{pageName}'
// 用法示例：{PageName}VO.{RefEntity}OptionVO
import * as XLSX from 'xlsx'

// ========== 数据状态 ==========
const loading = ref(false)
const tableData = ref<{PageName}VO.PageVO[]>([])
const total = ref(0)
const selectedCodes = ref<string[]>([])

// ========== 查询参数 ==========
const queryParams = reactive<{EntityName}QueryParams>({
  page: 1,
  size: 10,
  keyword: '',
  status: undefined,
  {refEntity}Code: undefined
})

// ========== 关联选项 ==========
const {refEntity}Options = ref<{PageName}VO.{RefEntity}OptionVO[]>([])

// ========== 弹窗状态 ==========
const dialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit' | 'view'>('create')
const isReadonly = computed(() => dialogMode.value === 'view')
const dialogTitle = computed(() => {
  if (dialogMode.value === 'view') return '查看{中文名称}'
  return dialogMode.value === 'edit' ? '编辑' : '新增'
})
const submitLoading = ref(false)
const formRef = ref<FormInstance>()

// ========== 多子实体配置（支持 0/1/N 个子实体） ==========
const subEntities = ref([
  { key: 'channels', name: '货源渠道', fields: ['channelName', 'contactPerson', 'contactPhone', 'cooperationStatus', 'creditRating', 'isDefault'] }
  // 可添加更多子实体：{ key: 'tags', name: '商品标签', fields: [...] }
])
const activeTab = ref(subEntities.value[0]?.key || '')
const hasSubEntities = computed(() => subEntities.value.length > 0)

// ========== 导入结果 ==========
const importResultVisible = ref(false)
const importResult = ref<{PageName}DTO.ImportResultDTO>({ total: 0, success: 0, failed: 0, errors: [] })

// ========== 表单数据 ==========
const formData = reactive<{PageName}DTO.SaveDTO>({
  code: undefined,
  name: '',
  sort: 0,
  status: 'ENABLED',
  remark: '',
  {refEntity}Code: undefined,
  // 多子实体（每个子实体在 SaveDTO 中为独立数组属性；其元素类型为该 DTO 的内嵌 {SubEntity}DTO）
  channels: [],
  tags: [],
  attachments: []
})

// ========== 表单校验 ==========
const formRules: FormRules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }]
}

// ========== 数据加载 ==========

/** 加载表格数据 */
const fetchData = async () => {
  loading.value = true
  try {
    const res = await get{EntityName}Page(queryParams)
    tableData.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

/** 加载关联选项 */
const loadOptions = async () => {
  // 加载{关联实体}选项
  // const res = await get{EntityName}{RefEntity}Options()
  // {refEntity}Options.value = res
}

// ========== 搜索操作 ==========

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleReset = () => {
  queryParams.keyword = ''
  queryParams.status = undefined
  queryParams.{refEntity}Code = undefined
  handleSearch()
}

// ========== 表格操作 ==========

const handleSelectionChange = (rows: {PageName}VO.PageVO[]) => {
  selectedCodes.value = rows.map((r) => r.code)
}

// ========== 弹窗操作 ==========

/** 加载详情并打开弹窗（编辑 / 只读查看共用） */
const openDetail = async (code: string) => {
  try {
    await loadOptions()
    // 从后端加载完整数据（包含子实体）
    const detail = await get{EntityName}ByCode(code)
    Object.assign(formData, detail)
    dialogVisible.value = true
  } catch {
    ElMessage.error('加载数据失败')
  }
}

const handleAdd = async () => {
  dialogMode.value = 'create'
  await loadOptions()
  Object.assign(formData, {
    code: undefined,
    name: '',
    sort: 0,
    status: 'ENABLED',
    remark: '',
    {refEntity}Code: undefined,
    // 重置子实体数组
    channels: [],
    tags: [],
    attachments: []
  })
  dialogVisible.value = true
}

const handleEdit = async (row: {PageName}VO.PageVO) => {
  dialogMode.value = 'edit'
  await openDetail(row.code)
}

// ========== 双击查看（只读） ==========

const handleRowDblClick = async (
  row: {PageName}VO.PageVO,
  column: TableColumnCtx<{PageName}VO.PageVO>
) => {
  // 跳过选择列（无 label）与「操作」列，避免误开查看弹窗
  const label = String(column?.label ?? '')
  if (!label || label === '操作') return
  dialogMode.value = 'view'
  await openDetail(row.code)
}

// ========== 多子实体操作（通用方法，支持 0/1/N 个子实体） ==========
// ⚠️ 重要：必须保持以下通用实现，禁止硬编码具体字段名
// 子实体字段定义在 subEntities 配置中，通过 entityKey 动态访问
// 示例：subEntities = [{ key: 'channels', name: '货源渠道', ... }]
const handleAddSubEntity = (entityKey: string) => {
  const list = formData[entityKey] || []
  list.push({ code: undefined })
  formData[entityKey] = list
}

// 删除子实体行（通用方法）
const handleRemoveSubEntity = (entityKey: string, index: number) => {
  if (formData[entityKey]) {
    formData[entityKey].splice(index, 1)
  }
}

const handleSubmit = async () => {
  if (isReadonly.value) return
  const valid = await formRef.value?.validate()
  if (!valid) return

  submitLoading.value = true
  try {
    if (formData.code) {
      await update{EntityName}(formData.code, formData)
      ElMessage.success('更新成功')
    } else {
      await create{EntityName}(formData)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchData()
  } finally {
    submitLoading.value = false
  }
}

// ========== 删除操作 ==========

const handleDelete = async (row: {PageName}VO.PageVO) => {
  await ElMessageBox.confirm('确定删除该记录？', '提示', { type: 'warning' })
  await delete{EntityName}(row.code)
  ElMessage.success('删除成功')
  fetchData()
}

// ========== 导入导出操作 ==========

const MAX_EXPORT_ROWS = 10000

const handleExportCommand = async (command: string) => {
  try {
    let data: {PageName}VO.PageVO[] = []
    
    switch (command) {
      case 'current':
        data = tableData.value
        break
      case 'all':
        const allRes = await get{EntityName}Page({ ...queryParams, page: 1, size: MAX_EXPORT_ROWS })
        data = allRes.records
        if (data.length >= MAX_EXPORT_ROWS) {
          ElMessage.warning(`最多导出 ${MAX_EXPORT_ROWS} 条数据`)
        }
        break
      case 'selected':
        data = tableData.value.filter(r => selectedCodes.value.includes(r.code))
        if (data.length === 0) {
          ElMessage.warning('请先选择要导出的数据')
          return
        }
        break
      case 'template':
        data = []
        break
    }
    
    // ⬇️ 根据 MD 文档字段列表生成以下映射（替换为实际字段） ⬇️
    // 字段类型映射规则：
    // - 文本/长文本: row.field 或 row.field || ''
    // - 整数/小数（可选）: row.field ?? ''
    // - 整数/小数（数值列）: row.field ?? 0  ⚠️ 数值字段必须使用数值类型，不能用空字符串
    // - 布尔: row.field ? '是' : '否'
    // - 日期: row.field || ''
    // - 状态: StatusMap[row.status]?.label || ''
    // - 关联: row.{refEntity}Name || ''
    const excelData = data.map(row => ({
      '名称': row.name,
      '编码': row.code || '',
      '排序': row.sort ?? 0,
      '状态': StatusMap[row.status]?.label || '',
      '备注': row.remark || ''
    }))
    
    // ⬇️ 与上方 excelData 的 key 保持一致 ⬇️
    // ⚠️ 数值字段必须使用数值类型（0），不能使用空字符串（''）
    const headers = {
      '名称': '',
      '编码': '',
      '排序': 0,
      '状态': '',
      '备注': ''
    }
    
    // 如果是模板且数据为空，添加标题行
    if (command === 'template' && excelData.length === 0) {
      excelData.push(headers)
    }
    
    const ws = XLSX.utils.json_to_sheet(excelData)
    const wb = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(wb, ws, 'Sheet1')
    
    // ⬇️ 根据字段数量和类型调整列宽（文本20、编码15、数字10、状态10、日期15、长文本30） ⬇️
    ws['!cols'] = [
      { wch: 20 },  // 名称
      { wch: 15 },  // 编码
      { wch: 10 },  // 排序
      { wch: 10 },  // 状态
      { wch: 30 }   // 备注
    ]
    
    // 下载文件
    const fileName = command === 'template' 
      ? '{中文名称}导入模板.xlsx' 
      : `{中文名称}_${Date.now()}.xlsx`
    XLSX.writeFile(wb, fileName)
    
    ElMessage.success('导出成功')
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败')
  }
}

const handleImport = async (file: File) => {
  try {
    const reader = new FileReader()
    reader.onload = async (e) => {
      try {
        const data = new Uint8Array(e.target?.result as ArrayBuffer)
        const workbook = XLSX.read(data, { type: 'array' })
        const sheetName = workbook.SheetNames[0]
        if (!sheetName) {
          ElMessage.warning('Excel文件格式错误')
          return
        }
        const worksheet = workbook.Sheets[sheetName]
        if (!worksheet) {
          ElMessage.warning('Excel文件格式错误')
          return
        }
        const sheetData = XLSX.utils.sheet_to_json(worksheet)
        
        if (sheetData.length === 0) {
          ElMessage.warning('导入文件为空')
          return
        }
        
        // 数据校验和转换
        // ⬇️ 根据 MD 文档字段列表生成以下校验和映射 ⬇️
        // 字段类型转换规则：
        // - 文本/长文本（可选）: row['标签'] ? String(row['标签']) : undefined
        // - 文本/长文本（必填）: row['标签'] ? String(row['标签']) : ''  ⚠️ 必填字段不能使用undefined，需提供默认值
        // - 整数/小数（可选）: row['标签'] ? Number(row['标签']) : undefined
        // - 整数/小数（必填）: row['标签'] ? Number(row['标签']) : 0  ⚠️ 必填字段不能使用undefined，需提供默认值
        // - 布尔: row['标签'] === '是'
        // - 日期: row['标签'] ? String(row['标签']) : undefined
        // - 状态（多值）: 使用映射表
        //   示例：
        //   const statusMap = { '解析中': 'PARSING', '已解析': 'PARSED' }
        //   const statusKey = row['状态'] as string | undefined
        //   status: statusKey && statusKey in statusMap ? statusMap[statusKey as keyof typeof statusMap] : 'UNPARSED'
        // - 关联: row['关联中文名']（对应 {refEntity}Code 字段）
        const errors: Array<{ row: number; field: string; message: string }> = []
        const validData: {PageName}DTO.SaveDTO[] = []
        
        sheetData.forEach((row: any, index: number) => {
          const rowNum = index + 2  // Excel 行号（包含表头）
          
          // ⬇️ 必填字段添加校验逻辑 ⬇️
          if (!row['名称']) {
            errors.push({ row: rowNum, field: '名称', message: '不能为空' })
            return
          }
          
          // ⬇️ 字段映射：row['Excel列名'] → DTO字段 ⬇️
          validData.push({
            name: String(row['名称']),
            code: row['编码'] ? String(row['编码']) : undefined,
            sort: row['排序'] ? Number(row['排序']) : undefined,
            status: row['状态'] === '启用' ? 'ENABLED' : 'DISABLED',
            remark: row['备注'] ? String(row['备注']) : undefined
          })
        })
        
        // 批量提交到后端
        const result = await batchCreate{EntityName}(validData)
        
        // 显示结果
        importResult.value = result
        importResultVisible.value = true
        
        if (validData.length > 0) {
          ElMessage.success(`成功导入 ${validData.length} 条数据`)
          fetchData()
        }
      } catch (parseError) {
        console.error('解析文件失败:', parseError)
        ElMessage.error('文件解析失败')
      }
    }
    reader.readAsArrayBuffer(file)
  } catch (error) {
    console.error('导入失败:', error)
    ElMessage.error('导入失败')
  }
  return false  // 阻止默认上传行为
}

// ========== 初始化 ==========

onMounted(() => {
  fetchData()
  loadOptions()
})
</script>

<!-- 
========================================
样式部分：引用独立样式模板
========================================

⚠️ 重要：样式代码必须从独立模板文件读取，严格禁止压缩！

生成步骤：
1. 完整读取 templates/frontend-style.md 文件
2. 保持所有换行和缩进格式不变（禁止压缩为单行）
3. 将替换后的样式代码粘贴到此位置

格式要求：
- ✅ 每个选择器独占一行
- ✅ 嵌套层级清晰分隔
- ✅ 括号匹配正确
- ❌ 禁止压缩为单行（会导致 Sass 编译错误）

正确示例：
.search-form {
  display: flex;
  .search-left {
    display: flex;
  }
}

错误示例（会导致编译失败）：
.search-form { display: flex; .search-left { display: flex; } }

验证方法：
生成后使用 Sass 编译器检查，若出现 "[sass] expected }" 错误，
说明样式被压缩，需要重新生成。
-->
```
