<template>
  <div class="department-manage-container">
    <!-- 部门树形表格 -->
    <el-card class="department-table-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">部门管理</span>
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>新增部门
          </el-button>
        </div>
      </template>
      <el-table
        v-loading="loading"
        :data="departmentTreeData"
        row-key="code"
        border
        default-expand-all
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
      >
        <el-table-column prop="name" label="部门名称" min-width="200">
          <template #default="{ row }">
            <el-icon class="department-icon">
              <OfficeBuilding v-if="row.orgType === 'COMPANY'" />
              <FolderOpened v-else-if="row.orgType === 'DEPARTMENT'" />
              <UserFilled v-else-if="row.orgType === 'GROUP'" />
              <MoreFilled v-else />
            </el-icon>
            <span>{{ row.name }}</span>
            <el-tag v-if="row.isMasterOrg" type="danger" size="small" class="master-tag">组织</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="code" label="部门编码" width="120" show-overflow-tooltip />
        <el-table-column prop="orgType" label="类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getOrgTypeType(row.orgType)">
              {{ getOrgTypeText(row.orgType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="leaderName" label="负责人" width="120" align="center">
          <template #default="{ row }">
            <span v-if="row.leaderName">{{ row.leaderName }}</span>
            <span v-else class="text-gray">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="联系电话" width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.phone">{{ row.phone }}</span>
            <span v-else class="text-gray">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" align="center" />
        <el-table-column prop="status" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="'ENABLED'"
              :inactive-value="'DISABLED'"
              :disabled="row.isMasterOrg"
              @change="(val: string) => handleStatusChange(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="360" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleAddChild(row)">
              <el-icon><Plus /></el-icon>新增
            </el-button>
            <el-button type="primary" link @click="handleEdit(row)">
              <el-icon><Edit /></el-icon>编辑
            </el-button>
            <el-button
              v-if="!row.isMasterOrg"
              type="warning"
              link
              @click="handleSetMaster(row)"
            >
              <el-icon><Star /></el-icon>设为主组织
            </el-button>
            <el-button
              v-else
              type="info"
              link
              @click="handleUnsetMaster(row)"
            >
              <el-icon><StarFilled /></el-icon>取消主组织
            </el-button>
            <el-tooltip
              :content="row.isMasterOrg ? '主组织不可删除' : '存在子部门，请先删除子部门'"
              :disabled="!row.isMasterOrg && !row.children?.length"
            >
              <span>
                <el-button
                  type="danger"
                  link
                  :disabled="row.isMasterOrg || !!row.children?.length"
                  @click="handleDelete(row)"
                >
                  <el-icon><Delete /></el-icon>删除
                </el-button>
              </span>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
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
          label-width="100px"
        >
          <!-- 第 1 行：核心字段 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="部门名称" prop="name">
                <el-input v-model="formData.name" placeholder="请输入部门名称" clearable />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="部门编码" prop="code">
                <el-input v-model="formData.code" placeholder="请输入编码" clearable :disabled="isEdit" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第 2 行：关联字段 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="上级部门">
                <el-tree-select
                  v-model="formData.parentCode"
                  :data="departmentTreeOptions"
                  :props="{ label: 'name', value: 'code', children: 'children' }"
                  placeholder="请选择上级部门"
                  clearable
                  :render-after-expand="false"
                  check-strictly
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="负责人">
                <el-select
                  v-model="formData.leaderCode"
                  placeholder="请选择负责人"
                  filterable
                  clearable
                  style="width: 100%"
                  @change="handleLeaderChange"
                >
                  <el-option
                    v-for="u in userOptions"
                    :key="u.code"
                    :label="`${u.username} - ${u.name}`"
                    :value="u.code"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第 3 行：类型 + 排序 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="类型" prop="orgType">
                <el-select v-model="formData.orgType" placeholder="请选择类型" clearable style="width: 100%">
                  <el-option label="公司" value="COMPANY" />
                  <el-option label="部门" value="DEPARTMENT" />
                  <el-option label="小组" value="GROUP" />
                  <el-option label="其他" value="OTHER" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="排序">
                <el-input-number v-model="formData.sort" :min="0" :max="9999" controls-position="right" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第 4 行：联系电话 + 邮箱 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="联系电话">
                <el-input v-model="formData.phone" placeholder="请输入联系电话" clearable />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="邮箱">
                <el-input v-model="formData.email" placeholder="请输入邮箱" clearable />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第 5 行：地址 + 部门状态 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="地址">
                <el-input v-model="formData.address" placeholder="请输入地址" clearable />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="部门状态">
                <el-select v-model="formData.status" placeholder="请选择" clearable style="width: 100%">
                  <el-option label="启用" value="ENABLED" />
                  <el-option label="禁用" value="DISABLED" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第 6 行：主组织 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="主组织">
                <el-switch
                  v-model="formData.isMasterOrg"
                  :disabled="isEdit"
                  :active-value="true"
                  :inactive-value="false"
                />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 最后：长文本字段 -->
          <el-form-item label="备注">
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
            <div class="sub-table-toolbar">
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
              <el-table-column label="岗位编码" min-width="110">
                <template #default="{ row }">
                  <el-input v-model="row.code" placeholder="自动生成" clearable :disabled="!!row.id" />
                </template>
              </el-table-column>
              <el-table-column label="岗位名称" min-width="140">
                <template #default="{ row }">
                  <el-input v-model="row.name" placeholder="请输入岗位名称" clearable />
                </template>
              </el-table-column>
              <el-table-column label="岗位分类">
                <template #default="{ row }">
                  <el-select v-model="row.category" placeholder="请选择" clearable style="width: 100%" allow-create filterable>
                    <el-option
                      v-for="c in postCategories"
                      :key="c"
                      :label="c"
                      :value="c"
                    />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="岗位等级">
                <template #default="{ row }">
                  <el-select v-model="row.level" placeholder="请选择" clearable style="width: 100%">
                    <el-option
                      v-for="l in postLevels"
                      :key="l.level"
                      :label="l.name"
                      :value="l.level"
                    />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="排序" min-width="80">
                <template #default="{ row }">
                  <el-input-number v-model="row.sort" :min="0" controls-position="right" style="width: 100%" />
                </template>
              </el-table-column>
              <el-table-column label="状态" min-width="80">
                <template #default="{ row }">
                  <el-switch
                    v-model="row.status"
                    :active-value="'ENABLED'"
                    :inactive-value="'DISABLED'"
                  />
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
import { Plus, Edit, Delete, Star, StarFilled, OfficeBuilding, FolderOpened, UserFilled, MoreFilled } from '@element-plus/icons-vue'
import type { DepartmentManageVo, DepartmentManageDto, DepartmentStatus, OrgType } from '@/types/sysModule/department'
import {
  getAllDepartmentTree,
  createDepartment,
  updateDepartment,
  deleteDepartment,
  updateDepartmentStatus,
  setMasterOrg,
  unsetMasterOrg,
  getDepartmentByCode,
  getPostCategories,
  getPostLevels,
  getDepartmentUserOptions
} from '@/api/sysModule/department'

// ========== 数据状态 ==========
const loading = ref(false)
const submitLoading = ref(false)
const departmentTreeData = ref<DepartmentManageVo.Detail[]>([])

// ========== 弹窗状态 ==========
const dialogVisible = ref(false)
const isEdit = ref(false)
const dialogTitle = computed(() => (formData.code ? '编辑' : '新增'))
const formRef = ref<FormInstance>()

// ========== 表单数据 ==========
const formData = reactive<DepartmentManageDto.Save>({
  parentCode: '',
  name: '',
  code: '',
  orgType: 'DEPARTMENT' as OrgType,
  leaderCode: undefined,
  leaderName: '',
  phone: '',
  email: '',
  address: '',
  sort: 0,
  status: 'ENABLED' as DepartmentStatus,
  isMasterOrg: false,
  remark: '',
  posts: []
})

const departmentTreeOptions = computed(() => {
  const root = { code: '', name: '顶级部门', children: departmentTreeData.value }
  return [root]
})

const formRules: FormRules = {
  name: [
    { required: true, message: '请输入部门名称', trigger: 'blur' },
    { min: 2, max: 100, message: '长度在 2 到 100 个字符', trigger: 'blur' }
  ],
  code: [
    { max: 50, message: '长度不能超过 50 个字符', trigger: 'blur' }
  ],
  orgType: [
    { required: true, message: '请选择组织类型', trigger: 'change' }
  ]
}

const getOrgTypeText = (type: OrgType): string => {
  const typeTextMap: Record<string, string> = {
    COMPANY: '公司',
    DEPARTMENT: '部门',
    GROUP: '小组',
    OTHER: '其他'
  }
  return typeTextMap[type] || '未知'
}

const getOrgTypeType = (type: OrgType): string => {
  const typeMap: Record<string, string> = {
    COMPANY: 'danger',
    DEPARTMENT: 'primary',
    GROUP: 'success',
    OTHER: 'info'
  }
  return typeMap[type] || 'info'
}

// ========== 多子实体配置 ==========
const subEntities = ref<{ key: 'posts'; name: string; fields: string[] }[]>([{ key: 'posts', name: '岗位管理', fields: ['code', 'name', 'category', 'level', 'sort', 'status'] }])
const activeTab = ref(subEntities.value[0]?.key || '')
const hasSubEntities = computed(() => subEntities.value.length > 0)

const postCategories = ref<string[]>([])
const postLevels = ref<DepartmentManageVo.PostLevel[]>([])
const userOptions = ref<DepartmentManageVo.UserOption[]>([])

// ========== 数据加载 ==========

const loadPostMetaData = async () => {
  try {
    const [categories, levels] = await Promise.all([
      getPostCategories(),
      getPostLevels()
    ])
    postCategories.value = categories
    postLevels.value = levels
  } catch (error) {
    console.error('加载岗位元数据失败:', error)
  }
}

const loadUserOptions = async () => {
  try {
    userOptions.value = await getDepartmentUserOptions()
  } catch (error) {
    console.error('加载用户选项失败:', error)
  }
}

const handleLeaderChange = (username: string) => {
  const user = userOptions.value.find(u => u.username === username)
  formData.leaderName = user?.name || ''
}

// ========== 多子实体操作（通用方法，支持 0/1/N 个子实体） ==========
const handleAddSubEntity = (entityKey: 'posts') => {
  const list = formData[entityKey] || []
  list.push({ name: '' })
  formData[entityKey] = list
}

const handleRemoveSubEntity = (entityKey: 'posts', index: number) => {
  if (formData[entityKey]) {
    formData[entityKey]!.splice(index, 1)
  }
}

const loadDepartmentTree = async () => {
  loading.value = true
  try {
    const res = await getAllDepartmentTree()
    departmentTreeData.value = res || []
  } catch (error) {
    console.error('加载部门树失败:', error)
  } finally {
    loading.value = false
  }
}

// ========== 弹窗操作 ==========

const handleAdd = async () => {
  isEdit.value = false
  await Promise.all([loadPostMetaData(), loadUserOptions()])
  Object.assign(formData, {
    parentCode: '', name: '', code: '',
    orgType: 'DEPARTMENT', leaderCode: undefined, leaderName: '',
    phone: '', email: '', address: '',
    sort: 0, status: 'ENABLED', isMasterOrg: false,
    remark: '', posts: []
  })
  dialogVisible.value = true
}

const handleAddChild = async (row: DepartmentManageVo.Detail) => {
  isEdit.value = false
  await Promise.all([loadPostMetaData(), loadUserOptions()])
  Object.assign(formData, {
    id: undefined, parentCode: row.code, name: '', code: '',
    orgType: 'DEPARTMENT', leaderCode: undefined, leaderName: '',
    phone: '', email: '', address: '',
    sort: 0, status: 'ENABLED', isMasterOrg: false,
    remark: '', posts: []
  })
  dialogVisible.value = true
}

const handleEdit = async (row: DepartmentManageVo.Detail) => {
  try {
    isEdit.value = true
    await Promise.all([loadPostMetaData(), loadUserOptions()])
    const detail = await getDepartmentByCode(row.code)
    Object.assign(formData, detail, { posts: (detail.posts || []).map(p => ({ ...p })) })
    dialogVisible.value = true
  } catch (error) {
    console.error('加载部门详情失败:', error)
    ElMessage.error('加载部门详情失败')
  }
}

// ========== 删除操作 ==========

const handleDelete = async (row: DepartmentManageVo.Detail) => {
  // C：主组织 / 存在子部门时禁止删除（前端前置限制，后端亦会校验）
  if (row.isMasterOrg) {
    ElMessage.warning('主组织不可删除')
    return
  }
  if (row.children && row.children.length > 0) {
    ElMessage.warning('该部门下存在子部门，请先删除子部门')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定要删除部门 "${row.name}" 吗？该部门下的岗位将一并删除。`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await deleteDepartment(row.code)
    ElMessage.success('删除成功')
    loadDepartmentTree()
  } catch (error: unknown) {
    if (error !== 'cancel') {
      console.error('删除部门失败:', error)
    }
  }
}

// ========== 状态操作 ==========

const handleStatusChange = async (row: DepartmentManageVo.Detail, status: string) => {
  try {
    await updateDepartmentStatus(row.code, status)
    ElMessage.success('状态更新成功')
  } catch (error) {
    console.error('更新状态失败:', error)
    row.status = status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  }
}

const handleSetMaster = async (row: DepartmentManageVo.Detail) => {
  try {
    await ElMessageBox.confirm(
      `确定要将部门 "${row.name}" 设为主组织吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await setMasterOrg(row.code)
    ElMessage.success('设置主组织成功')
    loadDepartmentTree()
  } catch (error: unknown) {
    if (error !== 'cancel') {
      console.error('设置主组织失败:', error)
    }
  }
}

const handleUnsetMaster = async (row: DepartmentManageVo.Detail) => {
  try {
    await ElMessageBox.confirm(
      `确定要取消部门 "${row.name}" 的主组织资格吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await unsetMasterOrg(row.code)
    ElMessage.success('取消主组织成功')
    loadDepartmentTree()
  } catch (error: unknown) {
    if (error !== 'cancel') {
      console.error('取消主组织失败:', error)
    }
  }
}

// ========== 提交操作 ==========

const handleSubmit = async () => {
  const valid = await formRef.value?.validate()
  if (!valid) return

  submitLoading.value = true
  try {
    if (formData.code) {
      await updateDepartment(formData.code, formData)
      ElMessage.success('更新成功')
    } else {
      await createDepartment(formData)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    loadDepartmentTree()
  } finally {
    submitLoading.value = false
  }
}

// ========== 初始化 ==========

onMounted(() => {
  loadDepartmentTree()
})
</script>

<style scoped lang="scss">
.department-manage-container {
  .department-table-card {
    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;

      .card-title {
        font-size: 16px;
        font-weight: 600;
        color: var(--el-text-color-primary);
      }
    }

    :deep(.el-card__body) {
      padding: 0;
    }

    :deep(.el-table) {
      .cell {
        display: flex;
        align-items: center;

        .department-icon {
          margin-right: 8px;
          font-size: 16px;
          color: var(--el-text-color-secondary);
        }

        .master-tag {
          margin-left: 8px;
        }
      }
    }
  }

  .text-gray {
    color: var(--el-text-color-secondary);
  }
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

// 子实体表格工具栏
.sub-table-toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}
</style>
