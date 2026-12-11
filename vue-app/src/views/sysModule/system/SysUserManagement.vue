<template>
  <div class="list-page">
    <el-card class="search-card" shadow="never">
      <div class="search-form">
        <div class="search-left">
          <div class="search-form-items">
            <div class="search-item">
              <label>关键词</label>
              <el-input
                v-model="queryParams.keyword"
                placeholder="搜索用户名/昵称/编码/手机号"
                clearable
              />
            </div>
            <div class="search-item">
              <label>部门</label>
              <el-tree-select
                v-model="queryParams.deptCode"
                :data="departmentOptions"
                :props="{ label: 'name', value: 'code', children: 'children' }"
                placeholder="请选择部门"
                clearable
                filterable
                check-strictly
                :render-after-expand="false"
                style="width: 200px"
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
          <el-dropdown @command="handleExportCommand">
            <el-button>
              <el-icon><Download /></el-icon>导出
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="current">导出当前页</el-dropdown-item>
                <el-dropdown-item command="all">导出全部</el-dropdown-item>
                <el-dropdown-item command="selected" :disabled="selectedIds.length === 0">
                  导出选中 ({{ selectedIds.length }})
                </el-dropdown-item>
                <el-dropdown-item divided command="template">下载导入模板</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </el-card>

    <el-card class="table-card" shadow="never">
      <el-table
        :data="tableData"
        v-loading="loading"
        stripe
        style="width: 100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" />
        <el-table-column prop="code" label="编码" min-width="120" show-overflow-tooltip />
        <el-table-column prop="username" label="用户名" min-width="120" show-overflow-tooltip />
        <el-table-column prop="nickname" label="昵称" min-width="120" show-overflow-tooltip />
        <el-table-column prop="departmentName" label="部门" min-width="140" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" min-width="120" />
        <el-table-column prop="email" label="邮箱" min-width="160" show-overflow-tooltip />
        <el-table-column prop="gender" label="性别" min-width="80" align="center">
          <template #default="{ row }">
            <el-tag size="small">{{ GenderMap[row.gender] || row.gender }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="StatusMap[row.status]?.type || 'info'" size="small">
              {{ StatusMap[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="170" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">
              <el-icon><Edit /></el-icon>
            </el-button>
            <el-button link type="warning" @click="handleResetPassword(row)">
              <el-icon><Key /></el-icon>
            </el-button>
            <el-button link type="danger" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>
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
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="编码" prop="code">
                  <el-input v-model="formData.code" placeholder="请输入编码" clearable :disabled="isEditMode" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="用户名" prop="username">
                  <el-input v-model="formData.username" placeholder="请输入用户名" clearable />
                </el-form-item>
              </el-col>
            </el-row>

            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="手机号" prop="phone">
                  <el-input v-model="formData.phone" placeholder="请输入手机号" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="邮箱" prop="email">
                  <el-input v-model="formData.email" placeholder="请输入邮箱" clearable />
                </el-form-item>
              </el-col>
            </el-row>

            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="昵称" prop="nickname">
                  <el-input v-model="formData.nickname" placeholder="请输入昵称" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="性别" prop="gender">
                  <el-select v-model="formData.gender" placeholder="请选择" clearable style="width: 100%">
                    <el-option label="未知" value="UNKNOWN" />
                    <el-option label="男" value="MALE" />
                    <el-option label="女" value="FEMALE" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>

            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="状态" prop="status">
                  <el-select v-model="formData.status" placeholder="请选择" clearable style="width: 100%">
                    <el-option label="启用" value="ENABLED" />
                    <el-option label="禁用" value="DISABLED" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否管理员" prop="isAdmin">
                  <el-switch v-model="formData.isAdmin" />
                </el-form-item>
              </el-col>
            </el-row>

            <el-row v-if="!isEditMode" :gutter="20">
              <el-col :span="12">
                <el-form-item label="密码" prop="password">
                  <el-input v-model="formData.password" type="password" placeholder="请输入密码" clearable />
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item label="备注" prop="remarks">
              <el-input
                v-model="formData.remarks"
                type="textarea"
                :rows="3"
                placeholder="请输入备注"
              />
            </el-form-item>
          </el-form>

          <el-tabs v-if="hasSubEntities" v-model="activeTab" type="border-card">
            <el-tab-pane
              v-for="sub in subEntities"
              :key="sub.key"
              :label="sub.name"
              :name="sub.key"
            >
              <div class="sub-table-toolbar">
                <el-button type="primary" @click="handleAddSubEntity(sub.key)">
                  <el-icon><Plus /></el-icon>新增
                </el-button>
              </div>
              <el-table
                :data="(formData as any)[sub.key]"
                border
                stripe
                style="width: 100%"
              >
                <el-table-column label="部门" min-width="200">
                  <template #default="{ row }">
                    <el-tree-select
                      v-model="row.deptCode"
                      :data="departmentOptions"
                      :props="{ label: 'name', value: 'code', children: 'children' }"
                      placeholder="请选择部门"
                      clearable
                      filterable
                      check-strictly
                      :render-after-expand="false"
                      style="width: 100%"
                      @change="(val: string) => handleDeptChangeInSub(val, row)"
                    />
                  </template>
                </el-table-column>
                <el-table-column label="是否主部门" align="center">
                  <template #default="{ row }">
                    <el-switch v-model="row.isMain" />
                  </template>
                </el-table-column>
                <el-table-column label="岗位">
                  <template #default="{ row }">
                    <el-select
                      v-model="row.postCode"
                      placeholder="请选择岗位"
                      clearable
                      filterable
                      style="width: 100%"
                      :disabled="!row.deptCode"
                      @change="(val: string) => handlePostChangeInSub(val, row)"
                    >
                      <el-option
                        v-for="post in getPostsByDeptCode(row.deptCode)"
                        :key="post.code"
                        :label="post.name"
                        :value="post.code"
                      />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="直属上级">
                  <template #default="{ row }">
                    <el-select
                      v-model="row.directSuperiorCode"
                      placeholder="请选择直属上级"
                      clearable
                      filterable
                      style="width: 100%"
                    >
                      <el-option
                        v-for="user in userOptions"
                        :key="user.code"
                        :label="user.name || user.username"
                        :value="user.code"
                      />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="排序">
                  <template #default="{ row }">
                    <el-input-number v-model="row.sort" :min="0" style="width: 100%" />
                  </template>
                </el-table-column>
                <el-table-column label="备注">
                  <template #default="{ row }">
                    <el-input v-model="row.remark" placeholder="请输入备注" clearable style="width: 100%" />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="80" fixed="right">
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
import { Search, RefreshRight, Plus, Delete, Edit, Download, Upload, ArrowDown, Key } from '@element-plus/icons-vue'
import {
  getUserPage,
  getUserDetail,
  createUser,
  updateUser,
  deleteUser,
  resetPassword
} from '@/api/sysModule/sysUser'
import { getSimpleDepartmentTree, getDepartmentUserOptions } from '@/api/sysModule/department'
import { getPostsByDepartmentCode } from '@/api/sysModule/post'
import type { DepartmentManageVo } from '@/types/sysModule/department'
import type {
  UserManageVo,
  UserManageDto,
  UserQueryParams
} from '@/types/sysModule/sysUser'
import * as XLSX from 'xlsx'

const StatusMap: Record<string, { label: string; type: string }> = {
  ENABLED: { label: '启用', type: 'success' },
  DISABLED: { label: '禁用', type: 'danger' }
}

const GenderMap: Record<string, string> = {
  UNKNOWN: '未知',
  MALE: '男',
  FEMALE: '女'
}

const loading = ref(false)
const tableData = ref<UserManageVo.Page[]>([])
const total = ref(0)
const selectedIds = ref<string[]>([])

const departmentOptions = ref<DepartmentManageVo.Tree[]>([])
const userOptions = ref<DepartmentManageVo.UserOption[]>([])

const queryParams = reactive<UserQueryParams>({
  page: 1,
  size: 10,
  keyword: '',
  status: undefined,
  deptCode: undefined
})

const dialogVisible = ref(false)
const isEditMode = ref(false)
const dialogTitle = computed(() => (isEditMode.value ? '编辑' : '新增'))
const submitLoading = ref(false)
const formRef = ref<FormInstance>()

const subEntities = ref([
  { key: 'departments', name: '用户部门', fields: ['deptCode', 'isMain', 'postName', 'sort', 'remark'] }
])
const activeTab = ref(subEntities.value[0]?.key || '')
const hasSubEntities = computed(() => subEntities.value.length > 0)

const formData = reactive<UserManageDto.Update & { password?: string }>({
  code: '',
  username: '',
  password: '',
  phone: '',
  email: '',
  nickname: '',
  gender: 'UNKNOWN',
  status: 'ENABLED',
  isAdmin: false,
  remarks: '',
  departments: []
})

const formRules: FormRules = {
  code: [{ required: true, message: '请输入编码', trigger: 'blur' }],
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }]
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getUserPage(queryParams)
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
  queryParams.status = undefined
  queryParams.deptCode = undefined
  handleSearch()
}

const handleSelectionChange = (rows: UserManageVo.Detail[]) => {
  selectedIds.value = rows.map((r) => r.code)
}

const handleAdd = async () => {
  isEditMode.value = false
  Object.assign(formData, {
    code: '',
    username: '',
    password: '',
    phone: '',
    email: '',
    nickname: '',
    gender: 'UNKNOWN',
    status: 'ENABLED',
    isAdmin: false,
    remarks: '',
    departments: []
  })
  dialogVisible.value = true
}

const handleEdit = async (row: UserManageVo.Page) => {
  try {
    const detail = await getUserDetail(row.code)
    isEditMode.value = true
    formData.code = detail.code || ''
    formData.username = detail.username
    formData.phone = detail.phone
    formData.email = detail.email || ''
    formData.nickname = detail.nickname || ''
    formData.gender = detail.gender || 'UNKNOWN'
    formData.status = detail.status || 'ENABLED'
    formData.isAdmin = detail.isAdmin ?? false
    formData.remarks = detail.remarks || ''
    formData.departments = detail.departments ? detail.departments.map(d => ({ ...d })) : []
    await Promise.all(formData.departments.map(d => d.deptCode ? loadDeptPosts(d.deptCode) : Promise.resolve()))
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error('加载数据失败')
  }
}

const handleAddSubEntity = (entityKey: string) => {
  const list = (formData as any)[entityKey] || []
  list.push({ id: undefined, deptCode: '', isMain: false, postCode: '', postName: '', directSuperiorCode: '', sort: 0, remark: '' })
  ;(formData as any)[entityKey] = list
}

const handleRemoveSubEntity = (entityKey: string, index: number) => {
  if ((formData as any)[entityKey]) {
    ;(formData as any)[entityKey].splice(index, 1)
  }
}

const handleResetPassword = async (row: UserManageVo.Page) => {
  try {
    const { value: newPassword } = await ElMessageBox.prompt(
      `请输入用户 "${row.username}" 的新密码`,
      '重置密码',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputType: 'password',
        inputPattern: /.{6,}/,
        inputErrorMessage: '密码长度不能少于6位'
      }
    )
    await resetPassword(row.code, newPassword)
    ElMessage.success('密码重置成功')
  } catch (error: unknown) {
    if (error !== 'cancel') {
      console.error('重置密码失败:', error)
    }
  }
}

const deptPostsMap = ref<Map<string, DepartmentManageVo.Post[]>>(new Map())

const loadDeptPosts = async (deptCode: string) => {
  if (!deptCode || deptPostsMap.value.has(deptCode)) return
  try {
    const posts = await getPostsByDepartmentCode(deptCode)
    deptPostsMap.value.set(deptCode, posts)
  } catch (error) {
    console.error('加载部门岗位失败:', error)
  }
}

const getPostsByDeptCode = (deptCode: string | undefined): DepartmentManageVo.Post[] => {
  if (!deptCode) return []
  return deptPostsMap.value.get(deptCode) || []
}

const handleDeptChangeInSub = async (deptCode: string, row: any) => {
  row.postCode = ''
  row.postName = ''
  if (deptCode) {
    await loadDeptPosts(deptCode)
  }
}

const handlePostChangeInSub = (postCode: string, row: any) => {
  const posts = getPostsByDeptCode(row.deptCode)
  const selected = posts.find(p => p.code === postCode)
  row.postName = selected?.name || ''
}

const handleSubmit = async () => {
  const valid = await formRef.value?.validate()
  if (!valid) return

  submitLoading.value = true
  try {
    if (isEditMode.value) {
      await updateUser(formData)
      ElMessage.success('更新成功')
    } else {
      await createUser(formData)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchData()
  } finally {
    submitLoading.value = false
  }
}

const handleDelete = async (row: UserManageVo.Page) => {
  await ElMessageBox.confirm('确定删除该记录？', '提示', { type: 'warning' })
  await deleteUser(row.code)
  ElMessage.success('删除成功')
  fetchData()
}

const MAX_EXPORT_ROWS = 10000

const handleExportCommand = async (command: string) => {
  try {
    let data: UserManageVo.Detail[] = []

    switch (command) {
      case 'current':
        data = tableData.value
        break
      case 'all':
        const allRes = await getUserPage({ ...queryParams, page: 1, size: MAX_EXPORT_ROWS })
        data = allRes.records
        if (data.length >= MAX_EXPORT_ROWS) {
          ElMessage.warning(`最多导出 ${MAX_EXPORT_ROWS} 条数据`)
        }
        break
      case 'selected':
        data = tableData.value.filter(r => selectedIds.value.includes(r.code))
        if (data.length === 0) {
          ElMessage.warning('请先选择要导出的数据')
          return
        }
        break
      case 'template':
        data = []
        break
    }

    const excelData = data.map(row => ({
      '编码': row.code,
      '用户名': row.username,
      '手机号': row.phone,
      '邮箱': row.email || '',
      '性别': GenderMap[row.gender as string] || '',
      '状态': StatusMap[row.status as string]?.label || '',
      '备注': row.remarks || ''
    }))

    const headers = {
      '编码': '',
      '用户名': '',
      '手机号': '',
      '邮箱': '',
      '性别': '',
      '状态': '',
      '备注': ''
    }

    if (command === 'template' && excelData.length === 0) {
      excelData.push(headers)
    }

    const ws = XLSX.utils.json_to_sheet(excelData)
    const wb = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(wb, ws, 'Sheet1')

    ws['!cols'] = [
      { wch: 15 },
      { wch: 15 },
      { wch: 15 },
      { wch: 20 },
      { wch: 8 },
      { wch: 8 },
      { wch: 30 }
    ]

    const fileName = command === 'template'
      ? '用户导入模板.xlsx'
      : `用户_${Date.now()}.xlsx`
    XLSX.writeFile(wb, fileName)

    ElMessage.success('导出成功')
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败')
  }
}

const loadDepartmentOptions = async () => {
  departmentOptions.value = await getSimpleDepartmentTree()
}

const loadUserOptions = async () => {
  userOptions.value = await getDepartmentUserOptions()
}

onMounted(() => {
  fetchData()
  loadDepartmentOptions()
  loadUserOptions()
})
</script>

<style lang="scss" scoped>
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

.toolbar {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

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

.sub-table-toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}
</style>
