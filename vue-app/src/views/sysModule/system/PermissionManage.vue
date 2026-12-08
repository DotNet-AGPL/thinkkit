<template>
  <div class="permission-manage-container">
    <!-- 左侧：角色列表区域 -->
    <div class="role-list-section">
      <div class="role-list-header">
        <h3 class="section-title">角色列表</h3>
        <el-button type="primary" size="small" @click="handleAddRole">
          <el-icon><Plus /></el-icon>
        </el-button>
      </div>

      <div class="role-search">
        <el-input
          v-model="roleSearchKeyword"
          :placeholder="'搜索角色'"
          clearable
          size="small"
          @input="handleRoleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
      </div>

      <div class="role-list-content" v-loading="roleListLoading">
        <div
          v-for="role in filteredRoleList"
          :key="role.id"
          :class="['role-item', { active: selectedRole?.id === role.id }]"
          @click="handleSelectRole(role)"
        >
          <div class="role-item-icon">
            <el-icon :size="20"><UserFilled /></el-icon>
          </div>
          <div class="role-item-info">
            <div class="role-item-name">{{ role.name }}</div>
            <div class="role-item-code">{{ role.code }}</div>
          </div>
          <div class="role-item-status">
            <el-tag
              :type="role.status ? 'success' : 'info'"
              size="small"
            >
              {{ role.status ? '启用' : '禁用' }}
            </el-tag>
          </div>
        </div>

        <el-empty v-if="filteredRoleList.length === 0" :description="'暂无角色'" />
      </div>
    </div>

    <!-- 右侧：角色配置区域 -->
    <div class="role-config-section" v-if="selectedRole">
      <!-- 顶部：角色基本信息 -->
      <div class="role-header">
        <div class="role-avatar">
          <el-icon :size="40"><UserFilled /></el-icon>
        </div>
        <div class="role-info">
          <div class="role-name-row">
            <span class="role-name">{{ selectedRole.name }}</span>
            <el-tag
              :type="selectedRole.status ? 'success' : 'info'"
              size="small"
            >
              {{ selectedRole.status ? '启用' : '禁用' }}
            </el-tag>
          </div>
          <div class="role-description">{{ selectedRole.description || '暂无描述' }}</div>
        </div>
        <div class="role-actions">
          <el-button type="primary" link @click="handleEditRole">
            <el-icon><Edit /></el-icon>编辑
          </el-button>
          <el-button type="danger" link @click="handleDeleteRole">
            <el-icon><Delete /></el-icon>删除
          </el-button>
        </div>
      </div>

      <!-- Tab 分区 -->
      <div class="role-tabs-section">
        <el-tabs v-model="activeTab" type="border-card">
          <el-tab-pane label="人员权限" name="users">
            <div class="member-list-container">
              <!-- 顶部操作栏 -->
              <div class="member-list-header">
                <el-input
                  v-model="memberSearchKeyword"
                  :placeholder="'搜索姓名或账号'"
                  clearable
                  size="small"
                  style="width: 240px"
                  @input="handleMemberSearch"
                >
                  <template #prefix>
                    <el-icon><Search /></el-icon>
                  </template>
                </el-input>
                <el-button type="primary" size="small" @click="handleAddMember">
                  <el-icon><Plus /></el-icon>新增成员
                </el-button>
              </div>

              <!-- 成员列表表格 -->
              <div class="member-list-content" v-loading="memberListLoading">
                <el-table
                  :data="filteredMemberList"
                  style="width: 100%"
                  :header-cell-style="{ background: 'var(--el-fill-color-light)' }"
                >
                  <el-table-column label="用户名" min-width="200">
                    <template #default="{ row }">
                      <div class="member-name-cell">
                        <el-icon :size="18" :color="row.type === 'department' ? 'var(--app-color-primary)' : row.type === 'post' ? 'var(--el-color-warning)' : 'var(--el-color-success)'">
                          <OfficeBuilding v-if="row.type === 'department'" />
                          <PostIcon v-else-if="row.type === 'post'" />
                          <User v-else />
                        </el-icon>
                        <span class="member-name">
                          {{ row.type === 'department' ? `【部门】` : row.type === 'post' ? `【岗位】` : `【人员】` }}{{ row.name }}
                        </span>
                      </div>
                    </template>
                  </el-table-column>
                  <el-table-column label="类型" width="100">
                    <template #default="{ row }">
                      <el-tag :type="row.type === 'department' ? 'primary' : row.type === 'post' ? 'warning' : 'success'" size="small">
                        {{ row.type === 'department' ? '部门' : row.type === 'post' ? '岗位' : '人员' }}
                      </el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="编码" min-width="150" prop="code" />
                  <el-table-column label="部门" min-width="150" prop="departmentName" show-overflow-tooltip />
                  <el-table-column label="操作" width="100" fixed="right">
                    <template #default="{ row }">
                      <el-button
                        type="danger"
                        link
                        size="small"
                        @click="handleRemoveMember(row)"
                      >
                        <el-icon><Delete /></el-icon>移除
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>

                <el-empty v-if="filteredMemberList.length === 0" :description="'暂无成员'" />
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="菜单权限" name="menus">
            <div class="menu-list-container">
              <!-- 顶部操作栏 -->
              <div class="menu-list-header">
                <el-input
                  v-model="menuSearchKeyword"
                  :placeholder="'请输入菜单名称/链接'"
                  clearable
                  size="small"
                  style="width: 240px"
                  @input="handleMenuSearch"
                >
                  <template #prefix>
                    <el-icon><Search /></el-icon>
                  </template>
                </el-input>
                <el-button type="primary" size="small" @click="handleAddMenu">
                  <el-icon><Plus /></el-icon>添加菜单
                </el-button>
              </div>

              <!-- 菜单树形表格 -->
              <div class="menu-list-content" v-loading="menuListLoading">
                <el-table
                  :data="filteredMenuTree"
                  style="width: 100%"
                  :header-cell-style="{ background: 'var(--el-fill-color-light)' }"
                  row-key="code"
                  default-expand-all
                  :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
                >
                  <el-table-column label="菜单名称" min-width="200">
                    <template #default="{ row }">
                      <div class="menu-name-cell">
                        <el-icon :size="16" :color="'var(--app-color-primary)'" v-if="row.menuType === 'DIRECTORY'">
                          <Folder />
                        </el-icon>
                        <el-icon :size="16" color="var(--el-color-success)" v-else-if="row.menuType === 'MENU'">
                          <Document />
                        </el-icon>
                        <el-icon :size="16" color="var(--el-color-warning)" v-else>
                          <Pointer />
                        </el-icon>
                        <span class="menu-name">{{ row.name }}</span>
                      </div>
                    </template>
                  </el-table-column>
                  <el-table-column label="路由路径" min-width="150" prop="path" show-overflow-tooltip />
                  <el-table-column label="上级菜单" min-width="120" prop="parentName" show-overflow-tooltip />
                  <el-table-column label="类型" width="100">
                    <template #default="{ row }">
                      <el-tag
                        :type="row.menuType === 'DIRECTORY' ? 'primary' : row.menuType === 'MENU' ? 'success' : 'warning'"
                        size="small"
                      >
                        {{ row.menuType === 'DIRECTORY' ? '目录' : row.menuType === 'MENU' ? '菜单' : '按钮' }}
                      </el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="180" fixed="right">
                    <template #default="{ row }">
                      <el-button
                        v-if="row.menuType === 'MENU'"
                        :type="row.code === currentHomeMenuCode ? 'warning' : 'primary'"
                        link
                        size="small"
                        @click="handleSetHomeMenu(row)"
                      >
                        <el-icon><HomeFilled /></el-icon>{{ row.code === currentHomeMenuCode ? '取消主页' : '设为主页' }}
                      </el-button>
                      <el-button
                        type="danger"
                        link
                        size="small"
                        @click="handleRemoveMenu(row)"
                      >
                        <el-icon><Delete /></el-icon>移除
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>

                <el-empty v-if="filteredMenuTree.length === 0" :description="'暂无菜单权限'" />
              </div>
            </div>
          </el-tab-pane>

        </el-tabs>
      </div>
    </div>

    <!-- 未选择角色时的提示 -->
    <div class="role-config-section empty" v-else>
      <el-empty :description="'请选择左侧角色查看详情'">
        <template #image>
          <el-icon :size="80" color="var(--el-text-color-placeholder)"><UserFilled /></el-icon>
        </template>
      </el-empty>
    </div>

    <!-- 新增/编辑角色对话框 -->
    <el-dialog
      v-model="roleDialogVisible"
      :title="isEditRole ? '编辑角色' : '新增角色'"
      width="500px"
      destroy-on-close
    >
      <el-form
        ref="roleFormRef"
        :model="roleFormData"
        :rules="roleFormRules"
        label-width="100px"
      >
        <el-form-item label="编码" prop="code">
          <el-input
            v-model="roleFormData.code"
            :placeholder="'请输入'"
            clearable
            :disabled="isEditRole"
          />
        </el-form-item>

        <el-form-item label="名称" prop="name">
          <el-input
            v-model="roleFormData.name"
            :placeholder="'请输入'"
            clearable
          />
        </el-form-item>

        <el-form-item label="角色描述">
          <el-input
            v-model="roleFormData.description"
            type="textarea"
            :rows="3"
            :placeholder="'请输入'"
          />
        </el-form-item>

        <el-form-item label="排序号">
          <el-input-number
            v-model="roleFormData.sort"
            :min="0"
            :max="999"
            controls-position="right"
          />
        </el-form-item>

        <el-form-item label="角色状态">
          <el-radio-group v-model="roleFormData.status">
            <el-radio :label="true">启用</el-radio>
            <el-radio :label="false">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="roleSubmitLoading" @click="handleRoleSubmit">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 添加成员对话框 -->
    <el-dialog
      v-model="memberDialogVisible"
      :title="'新增成员'"
      width="700px"
      destroy-on-close
      class="member-dialog"
    >
      <div class="member-select-container">
        <!-- 左侧：树形选择区 -->
        <div class="member-tree-section">
          <el-input
            v-model="memberTreeSearch"
            :placeholder="'搜索'"
            clearable
            size="small"
            class="tree-search"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <div class="tree-content" v-loading="memberTreeLoading">
            <el-tree
              ref="memberTreeRef"
              :data="memberTreeData"
              :props="treeProps"
              :filter-node-method="filterTreeNode"
              show-checkbox
              check-strictly
              node-key="id"
              :default-expand-all="false"
              @check-change="handleTreeCheckChange"
            >
              <template #default="{ data }">
                <div class="tree-node-item">
                  <el-icon :size="16" :color="getNodeIconColor(data.type)">
                    <OfficeBuilding v-if="data.type === 'department'" />
                    <User v-else-if="data.type === 'user'" />
                    <PostIcon v-else />
                  </el-icon>
                  <span class="node-label">【{{ getNodeTypeLabel(data.type) }}】{{ data.name }}</span>
                </div>
              </template>
            </el-tree>
          </div>
        </div>

        <!-- 右侧：已选列表区 -->
        <div class="member-selected-section">
          <div class="selected-header">
            <span class="selected-title">已选：{{ selectedMembers.length }}名用户</span>
            <el-button type="primary" link size="small" @click="handleClearAll">清空</el-button>
          </div>
          <div class="selected-list">
            <div
              v-for="item in selectedMembers"
              :key="item.id"
              class="selected-item"
            >
              <div class="selected-item-info">
                <el-icon :size="16" :color="getNodeIconColor(item.type)">
                  <OfficeBuilding v-if="item.type === 'department'" />
                  <User v-else-if="item.type === 'user'" />
                  <PostIcon v-else />
                </el-icon>
                <span class="selected-name">【{{ getNodeTypeLabel(item.type) }}】{{ item.name }}</span>
              </div>
              <el-button
                type="danger"
                link
                size="small"
                @click="handleRemoveSelected(item)"
              >
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
            <el-empty v-if="selectedMembers.length === 0" :description="'暂无选择'" />
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="memberDialogVisible = false">关闭</el-button>
        <el-button type="primary" :loading="memberSubmitLoading" @click="handleMemberSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 添加菜单对话框 -->
    <el-dialog
      v-model="menuDialogVisible"
      :title="'添加菜单'"
      width="700px"
      destroy-on-close
      class="menu-dialog"
    >
      <div class="menu-select-container">
        <!-- 左侧：菜单树选择区 -->
        <div class="menu-tree-section">
          <el-input
            v-model="menuTreeSearch"
            :placeholder="'搜索'"
            clearable
            size="small"
            class="tree-search"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <div class="tree-content" v-loading="menuTreeLoading">
            <el-tree
              ref="menuTreeRef"
              :data="menuTreeData"
              :props="{ label: 'name', children: 'children' }"
              :filter-node-method="filterMenuTreeNode"
              show-checkbox
              check-strictly
              node-key="code"
              :default-expand-all="false"
              @check-change="handleMenuTreeCheckChange"
            >
              <template #default="{ data }">
                <div class="tree-node-item">
                  <el-icon :size="16" :color="data.type === 'DIRECTORY' ? 'var(--app-color-primary)' : data.type === 'MENU' ? 'var(--el-color-success)' : 'var(--el-color-warning)'">
                    <Folder v-if="data.type === 'DIRECTORY'" />
                    <Document v-else-if="data.type === 'MENU'" />
                    <Pointer v-else />
                  </el-icon>
                  <el-tooltip
                    v-if="data.type === 'BUTTON' && data.description"
                    :content="data.description"
                    placement="top"
                    :show-after="300"
                  >
                    <span class="node-label">【{{ data.type === 'DIRECTORY' ? '目录' : data.type === 'MENU' ? '菜单' : '按钮' }}】{{ data.name }}</span>
                  </el-tooltip>
                  <span v-else class="node-label">【{{ data.type === 'DIRECTORY' ? '目录' : data.type === 'MENU' ? '菜单' : '按钮' }}】{{ data.name }}</span>
                </div>
              </template>
            </el-tree>
          </div>
        </div>

        <!-- 右侧：已选列表区 -->
        <div class="menu-selected-section">
          <div class="selected-header">
            <span class="selected-title">已选：{{ selectedMenus.length }}个菜单</span>
            <el-button type="primary" link size="small" @click="handleClearMenuSelection">清空</el-button>
          </div>
          <div class="selected-list">
            <div
              v-for="item in selectedMenus"
              :key="item.code"
              class="selected-item"
            >
              <div class="selected-item-info">
                <el-icon :size="16" :color="item.type === 'DIRECTORY' ? 'var(--app-color-primary)' : item.type === 'MENU' ? 'var(--el-color-success)' : 'var(--el-color-warning)'">
                  <Folder v-if="item.type === 'DIRECTORY'" />
                  <Document v-else-if="item.type === 'MENU'" />
                  <Pointer v-else />
                </el-icon>
                <el-tooltip
                  v-if="item.type === 'BUTTON' && item.description"
                  :content="item.description"
                  placement="top"
                  :show-after="300"
                >
                    <span class="selected-name">【按钮】{{ item.name }}</span>
                </el-tooltip>
                    <span v-else class="selected-name">【{{ item.type === 'DIRECTORY' ? '目录' : item.type === 'MENU' ? '菜单' : '按钮' }}】{{ item.name }}</span>
              </div>
              <el-button
                type="danger"
                link
                size="small"
                @click="handleRemoveSelectedMenu(item)"
              >
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
            <el-empty v-if="selectedMenus.length === 0" :description="'暂无选择'" />
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="menuDialogVisible = false">关闭</el-button>
        <el-button type="primary" :loading="menuSubmitLoading" @click="handleMenuSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus,
  Search,
  UserFilled,
  Edit,
  Delete,
  User,
  OfficeBuilding,
  Close,
  Postcard as PostIcon,
  Folder,
  Document,
  Pointer,
  HomeFilled
} from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { RoleManageVo, RoleManageDto } from '@/types/sysModule/role'
import {
  getAllEnabledRoles,
  createRole,
  updateRole,
  deleteRole,
  getRoleUsers,
  getRoleDepartments,
  getRolePosts,
  syncRoleMembers,
  removeUserFromRole,
  removeDepartmentFromRole,
  removePostFromRole,
  getRoleMenus,
  assignMenusToRole,
  setRoleHomeMenu,
  getRoleHomeMenuCode
} from '@/api/sysModule/role'
import { getDepartmentTree } from '@/api/sysModule/department'
import { getMenuTree } from '@/api/sysModule/menu'
import { getUserPage } from '@/api/sysModule/sysUser'
import { getPostsByDepartmentCode } from '@/api/sysModule/post'
import { removeMenuFromRole } from '@/api/sysModule/roleMenu'

// 加载状态
const roleListLoading = ref(false)
const roleSubmitLoading = ref(false)

// 角色列表数据
const roleList = ref<RoleManageVo.Detail[]>([])
const selectedRole = ref<RoleManageVo.Detail | null>(null)

// 角色搜索
const roleSearchKeyword = ref('')
const filteredRoleList = computed(() => {
  if (!roleSearchKeyword.value) return roleList.value
  const keyword = roleSearchKeyword.value.toLowerCase()
  return roleList.value.filter(
    role =>
      role.name.toLowerCase().includes(keyword) ||
      role.code.toLowerCase().includes(keyword)
  )
})

// 当前激活的 Tab
const activeTab = ref('users')


// 角色对话框
const roleDialogVisible = ref(false)
const isEditRole = ref(false)
const roleFormRef = ref<FormInstance>()

// 角色表单数据
const roleFormData = reactive<RoleManageDto.Create>({
  code: '',
  name: '',
  description: '',
  sort: 0,
  status: true
})

const roleFormRules: FormRules = {
  code: [
    { required: true, message: '请输入编码', trigger: 'blur' },
    { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' },
    {
      pattern: /^[a-zA-Z0-9_]+$/,
      message: '只能包含字母、数字和下划线',
      trigger: 'blur'
    }
  ],
  name: [
    { required: true, message: '请输入名称', trigger: 'blur' },
    { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' }
  ]
}

// ==================== 成员列表相关 ====================

// 成员列表加载状态
const memberListLoading = ref(false)

// 成员搜索关键词
const memberSearchKeyword = ref('')

// 成员列表数据（混合用户、部门和岗位）
interface MemberItem {
  id: number
  type: 'user' | 'department' | 'post'
  name: string
  code: string
  departmentName?: string
  originalCode: string
  category?: string
  levelName?: string
}

const memberList = ref<MemberItem[]>([])

// 过滤后的成员列表
const filteredMemberList = computed(() => {
  if (!memberSearchKeyword.value) return memberList.value
  const keyword = memberSearchKeyword.value.toLowerCase()
  return memberList.value.filter(
    member =>
      member.name.toLowerCase().includes(keyword) ||
      member.code.toLowerCase().includes(keyword)
  )
})

// ==================== 添加成员弹框相关 ====================

// 弹框显示状态
const memberDialogVisible = ref(false)
const memberSubmitLoading = ref(false)
const memberTreeLoading = ref(false)

// 树形搜索
const memberTreeSearch = ref('')
const memberTreeRef = ref<any>(null)

// 树形数据
interface TreeNode {
  id: string
  name: string
  type: 'department' | 'user' | 'post'
  originalCode: string
  children?: TreeNode[]
}

const memberTreeData = ref<TreeNode[]>([])

// ==================== 菜单权限相关 ====================

// 菜单列表加载状态
const menuListLoading = ref(false)

// 菜单搜索关键词
const menuSearchKeyword = ref('')

// 菜单列表数据
interface MenuTreeItem {
  code: string
  name: string
  path?: string
  parentName?: string
  menuType: string
  children?: MenuTreeItem[]
}

const menuList = ref<MenuTreeItem[]>([])

// 当前角色的主页菜单编码
const currentHomeMenuCode = ref<string | null>(null)

// 过滤后的菜单树
const filteredMenuTree = computed(() => {
  if (!menuSearchKeyword.value) return menuList.value
  const keyword = menuSearchKeyword.value.toLowerCase()

  // 递归过滤树
  const filterTree = (items: MenuTreeItem[]): MenuTreeItem[] => {
    return items.reduce((acc: MenuTreeItem[], item) => {
      const matches =
        item.name.toLowerCase().includes(keyword) ||
        (item.path && item.path.toLowerCase().includes(keyword))

      const filteredChildren = item.children ? filterTree(item.children) : []

      if (matches || filteredChildren.length > 0) {
        acc.push({
          ...item,
          children: filteredChildren
        })
      }

      return acc
    }, [])
  }

  return filterTree(menuList.value)
})

// 树形配置
const treeProps = {
  label: 'name',
  children: 'children'
}

// 已选成员
const selectedMembers = ref<TreeNode[]>([])

// 成员变更快照（用于计算差异）
let snapshotUserCodes = new Set<string>()
let snapshotDeptCodes = new Set<string>()
let snapshotPostCodes = new Set<string>()

// 加载角色列表数据
const loadRoleList = async () => {
  roleListLoading.value = true
  try {
    const res = await getAllEnabledRoles()
    roleList.value = res || []

    // 默认选中第一个角色
    if (roleList.value.length > 0 && !selectedRole.value) {
      handleSelectRole(roleList.value[0] as RoleManageVo.Detail)
    }
  } catch (error) {
    console.error('加载角色列表失败:', error)
    ElMessage.error('加载角色列表失败')
  } finally {
    roleListLoading.value = false
  }
}

// 搜索角色
const handleRoleSearch = () => {
  // 搜索逻辑已通过 computed 实现
}

// 选择角色
const handleSelectRole = (role: RoleManageVo.Detail) => {
  selectedRole.value = role
  activeTab.value = 'users'
  // 加载成员列表和菜单列表
  loadMemberList()
  loadMenuList()
}

// 加载成员列表（合并用户、部门和岗位）
const loadMemberList = async () => {
  if (!selectedRole.value) return

  memberListLoading.value = true
  try {
    const [users, departments, posts] = await Promise.all([
      getRoleUsers(selectedRole.value.code),
      getRoleDepartments(selectedRole.value.code),
      getRolePosts(selectedRole.value.code)
    ])

    // 合并用户、部门和岗位数据
    const userItems: MemberItem[] = (users || []).map((user, index) => ({
      id: index + 1,
      type: 'user',
      name: user.username || '',
      code: user.code || '',
      departmentName: user.departmentName,
      originalCode: user.userCode ?? ''
    }))

    const deptItems: MemberItem[] = (departments || []).map((dept, index) => ({
      id: userItems.length + index + 1,
      type: 'department',
      name: dept.departmentName || '',
      code: dept.departmentCode || '',
      departmentName: dept.departmentName,
      originalCode: dept.deptCode
    }))

    const postItems: MemberItem[] = (posts || []).map((post, index) => ({
      id: userItems.length + deptItems.length + index + 1,
      type: 'post',
      name: post.postName || '',
      code: post.postCode || '',
      departmentName: post.departmentName,
      originalCode: post.postCode ?? '',
      category: post.postCategory,
      levelName: post.postLevelName
    }))

    memberList.value = [...userItems, ...deptItems, ...postItems]
  } catch (error) {
    console.error('加载成员列表失败:', error)
    ElMessage.error('加载成员列表失败')
  } finally {
    memberListLoading.value = false
  }
}

// 搜索成员
const handleMemberSearch = () => {
  // 搜索逻辑已通过 computed 实现
}

// 新增成员
const handleAddMember = async () => {
  if (!selectedRole.value) {
    ElMessage.warning('请先选择角色')
    return
  }

  selectedMembers.value = []

  // 保存当前已选列表快照，用于提交时计算差异
  snapshotUserCodes = new Set(memberList.value
    .filter(m => m.type === 'user').map(m => m.originalCode))
  snapshotDeptCodes = new Set(memberList.value
    .filter(m => m.type === 'department').map(m => m.originalCode))
  snapshotPostCodes = new Set(memberList.value
    .filter(m => m.type === 'post').map(m => m.originalCode))

  memberDialogVisible.value = true
  await loadMemberTreeData()

  // 设置已选中的成员（部门、岗位和用户）
  const existingDeptIds = memberList.value
    .filter(m => m.type === 'department')
    .map(m => `dept_${m.originalCode}`)
  const existingPostIds = memberList.value
    .filter(m => m.type === 'post')
    .map(m => `post_${m.originalCode}`)
  const existingUserIds = memberList.value
    .filter(m => m.type === 'user')
    .map(m => `user_${m.originalCode}`)
  const allExistingIds = [...existingDeptIds, ...existingPostIds, ...existingUserIds]

  if (allExistingIds.length > 0 && memberTreeRef.value) {
    memberTreeRef.value.setCheckedKeys(allExistingIds)
    selectedMembers.value = memberTreeRef.value.getCheckedNodes()
  }
}

// 加载成员树形数据
const loadMemberTreeData = async () => {
  memberTreeLoading.value = true
  try {
    // 获取部门树（仅启用状态）
    const depts = await getDepartmentTree()

    // 获取用户列表（包含部门信息）
    const userRes = await getUserPage({ page: 1, size: 1000 })
    const users = userRes.records || []

    // 获取所有部门的岗位信息
    const deptIds = extractAllDeptIds(depts || [])
    const postsMap = new Map<string, any[]>()

    // 并行获取所有部门的岗位
    await Promise.all(
      deptIds.map(async (deptCode) => {
        try {
          const posts = await getPostsByDepartmentCode(deptCode)
          postsMap.set(deptCode, posts || [])
        } catch (error) {
          postsMap.set(deptCode, [])
        }
      })
    )

    // 构建树形数据 - 部门 -> 岗位 -> 人员
    const buildTree = (departments: any[]): TreeNode[] => {
      return departments.map(dept => {
        const node: TreeNode = {
          id: `dept_${dept.code}`,
          name: dept.name,
          type: 'department',
          originalCode: dept.code || '',
          children: []
        }

        // 递归添加子部门
        if (dept.children && dept.children.length > 0) {
          node.children = buildTree(dept.children)
        }

        // 获取该部门下的岗位
        const posts = postsMap.get(dept.code) || []

        // 获取该部门下的所有用户（直接使用 deptCode 匹配）
        const deptUsers = users.filter(u => u.deptCode === dept.code)

        // 按岗位名称分组用户（因为后端返回的是 name 而不是 postId）
        const usersByPostName = new Map<string, any[]>()
        usersByPostName.set('', []) // 未分配岗位的用户

        deptUsers.forEach(user => {
          // 使用用户的 name 来分组
          const userPostName = user.postName || ''
          if (!usersByPostName.has(userPostName)) {
            usersByPostName.set(userPostName, [])
          }
          usersByPostName.get(userPostName)?.push(user)
        })

        posts.forEach(post => {
          const postUsers = usersByPostName.get(post.postName) || []
          const postNode: TreeNode = {
            id: `post_${post.code}`,
            name: post.postName,
            type: 'post',
            originalCode: post.code,
            children: postUsers.map(user => ({
              id: `user_${user.code}`,
              name: user.username || user.code,
              type: 'user',
              originalCode: user.code
            }))
          }
          node.children?.push(postNode)
        })

        // 添加未分配岗位的用户（直接挂在部门下）
        const unassignedUsers = usersByPostName.get('') || []
        if (unassignedUsers.length > 0) {
          const userNodes: TreeNode[] = unassignedUsers.map(user => ({
            id: `user_${user.code}`,
            name: user.username || user.code,
            type: 'user',
            originalCode: user.code
          }))
          node.children = [...(node.children || []), ...userNodes]
        }

        return node
      })
    }

    memberTreeData.value = buildTree(depts || [])
  } catch (error) {
    console.error('加载成员树数据失败:', error)
    ElMessage.error('加载成员列表失败')
  } finally {
    memberTreeLoading.value = false
  }
}

// 提取所有部门编码（包括子部门）
const extractAllDeptIds = (departments: any[]): string[] => {
  const ids: string[] = []
  departments.forEach(dept => {
    ids.push(dept.code)
    if (dept.children && dept.children.length > 0) {
      ids.push(...extractAllDeptIds(dept.children))
    }
  })
  return ids
}

// 树形搜索过滤
const filterTreeNode = (value: string, data: TreeNode) => {
  if (!value) return true
  return data.name.toLowerCase().includes(value.toLowerCase())
}

// 监听搜索关键词变化
watch(memberTreeSearch, (val) => {
  if (memberTreeRef.value) {
    memberTreeRef.value.filter(val)
  }
})

// 获取节点类型标签
const getNodeTypeLabel = (type: string) => {
  const labels: Record<string, string> = {
    department: '部门',
    user: '人员',
    post: '岗位'
  }
  return labels[type] || type
}

// 获取节点图标颜色
const getNodeIconColor = (type: string) => {
  const colors: Record<string, string> = {
    department: 'var(--app-color-primary)',
    user: 'var(--el-color-success)',
    post: 'var(--el-color-warning)'
  }
  return colors[type] || 'var(--el-text-color-secondary)'
}

// 处理树节点选中变化
const handleTreeCheckChange = () => {
  if (memberTreeRef.value) {
    const checkedNodes = memberTreeRef.value.getCheckedNodes()
    selectedMembers.value = checkedNodes
  }
}

// 清空所有选择
const handleClearAll = () => {
  selectedMembers.value = []
  if (memberTreeRef.value) {
    memberTreeRef.value.setCheckedKeys([])
  }
}

// 移除单个已选项
const handleRemoveSelected = (item: TreeNode) => {
  selectedMembers.value = selectedMembers.value.filter(m => m.id !== item.id)
  if (memberTreeRef.value) {
    memberTreeRef.value.setChecked(item.id, false, false)
  }
}

// 提交添加成员
const handleMemberSubmit = async () => {
  const users = selectedMembers.value.filter(m => m.type === 'user')
  const departments = selectedMembers.value.filter(m => m.type === 'department')
  const posts = selectedMembers.value.filter(m => m.type === 'post')

  if (users.length === 0 && departments.length === 0 && posts.length === 0) {
    ElMessage.warning('请先选择成员')
    return
  }

  memberSubmitLoading.value = true
  try {
    // 计算差异
    const newUserCodes = users.map(u => u.originalCode)
    const newDeptCodes = departments.map(d => d.originalCode)
    const newPostCodes = posts.map(p => p.originalCode)

    const userAdd = newUserCodes.filter(c => !snapshotUserCodes.has(c))
    const userRemove = [...snapshotUserCodes].filter(c => !newUserCodes.includes(c))
    const deptAdd = newDeptCodes.filter(c => !snapshotDeptCodes.has(c))
    const deptRemove = [...snapshotDeptCodes].filter(c => !newDeptCodes.includes(c))
    const postAdd = newPostCodes.filter(c => !snapshotPostCodes.has(c))
    const postRemove = [...snapshotPostCodes].filter(c => !newPostCodes.includes(c))

    const roleCode = selectedRole.value?.code
    if (!roleCode) {
      ElMessage.warning('请先选择角色')
      return
    }

    await syncRoleMembers({
      roleCode,
      userCodes: { add: userAdd, remove: userRemove },
      deptCodes: { add: deptAdd, remove: deptRemove },
      postCodes: { add: postAdd, remove: postRemove }
    })

    ElMessage.success('操作成功')
    memberDialogVisible.value = false
    loadMemberList()
  } catch (error) {
    console.error('同步成员失败:', error)
    ElMessage.error('操作失败')
  } finally {
    memberSubmitLoading.value = false
  }
}

// ==================== 菜单权限方法 ====================

// 加载菜单列表
const loadMenuList = async () => {
  if (!selectedRole.value) return

  menuListLoading.value = true
  try {
    const [menus, homeMenuCode] = await Promise.all([
      getRoleMenus(selectedRole.value.code),
      getRoleHomeMenuCode(selectedRole.value.code)
    ])

    // 构建树形结构（迭代法 O(n)）
    const buildTree = (menuItems: any[]): MenuTreeItem[] => {
      const childrenMap = new Map<string, any[]>()
      for (const item of menuItems) {
        const parent = item.parentCode || ""
        if (!childrenMap.has(parent)) {
          childrenMap.set(parent, [])
        }
        childrenMap.get(parent)!.push(item)
      }

      const toNode = (item: any): MenuTreeItem => ({
        code: item.menuCode,
        name: item.menuName,
        path: item.path,
        parentName: item.parentName,
        menuType: item.menuType,
        children: []
      })

      const roots = (childrenMap.get("") || []).map(toNode)

      const stack = [...roots]
      while (stack.length > 0) {
        const node = stack.pop()!
        const children = (childrenMap.get(node.code) || []).map(toNode)
        node.children = children
        stack.push(...children)
      }

      return roots
    }

    menuList.value = buildTree(menus || [])
    currentHomeMenuCode.value = homeMenuCode
  } catch (error) {
    console.error('加载菜单列表失败:', error)
    ElMessage.error('操作失败')
  } finally {
    menuListLoading.value = false
  }
}

// 搜索菜单
const handleMenuSearch = () => {
  // 搜索逻辑已通过 computed 实现
}

// 添加菜单
const handleAddMenu = async () => {
  if (!selectedRole.value) {
    ElMessage.warning('请先选择角色')
    return
  }
  // 打开添加菜单弹框
  menuDialogVisible.value = true
  selectedMenus.value = []
  await loadMenuTreeData()

  // 递归获取所有已选菜单的编码
  const getAllMenuCodes = (menus: MenuTreeItem[]): string[] => {
    const codes: string[] = []
    menus.forEach(menu => {
      codes.push(menu.code)
      if (menu.children && menu.children.length > 0) {
        codes.push(...getAllMenuCodes(menu.children))
      }
    })
    return codes
  }

  // 设置已选中的菜单
  const existingMenuCodes = getAllMenuCodes(menuList.value)
  if (existingMenuCodes.length > 0 && menuTreeRef.value) {
    menuTreeRef.value.setCheckedKeys(existingMenuCodes)
    selectedMenus.value = menuTreeRef.value.getCheckedNodes()
  }
}

// 移除菜单
const handleRemoveMenu = async (menu: MenuTreeItem) => {
  if (!selectedRole.value) return

  try {
    await ElMessageBox.confirm(
      `确定要从角色中移除菜单 "${menu.name}" 吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    // 直接调用删除接口，传递菜单编码
    await removeMenuFromRole(selectedRole.value.code, menu.code)

    ElMessage.success('移除成功')
    loadMenuList()
  } catch (error: unknown) {
    if (error !== 'cancel') {
      console.error('移除菜单失败:', error)
      ElMessage.error('操作失败')
    }
  }
}

// 设置主页菜单
const handleSetHomeMenu = async (menu: MenuTreeItem) => {
  if (!selectedRole.value) return

  // 如果已经是当前主页，取消设置
  if (currentHomeMenuCode.value === menu.code) {
    try {
      await setRoleHomeMenu(selectedRole.value.code, null)
      currentHomeMenuCode.value = null
      ElMessage.success(`已取消"${menu.name}"的主页设置`)
    } catch (error) {
      console.error('取消主页菜单失败:', error)
      ElMessage.error('操作失败')
    }
    return
  }

  try {
    await setRoleHomeMenu(selectedRole.value.code, menu.code)
    currentHomeMenuCode.value = menu.code
      ElMessage.success(`已将"${menu.name}"设为主页`)
  } catch (error) {
    console.error('设置主页菜单失败:', error)
    ElMessage.error('操作失败')
  }
}

// ==================== 添加菜单弹框相关 ====================

// 弹框显示状态
const menuDialogVisible = ref(false)
const menuSubmitLoading = ref(false)
const menuTreeLoading = ref(false)

// 树形搜索
const menuTreeSearch = ref('')
const menuTreeRef = ref<any>(null)

// 菜单树形数据
interface MenuNode {
  code: string
  name: string
  type: string
  description?: string
  children?: MenuNode[]
}

const menuTreeData = ref<MenuNode[]>([])
const selectedMenus = ref<MenuNode[]>([])

// 加载菜单树形数据
const loadMenuTreeData = async () => {
  menuTreeLoading.value = true
  try {
    // 获取所有菜单树（后端已构建好树形结构）
    const menus = await getMenuTree()
    // 转换数据格式以适配树组件
    menuTreeData.value = convertMenuTree(menus || [])
  } catch (error) {
    console.error('加载菜单树数据失败:', error)
    ElMessage.error('操作失败')
  } finally {
    menuTreeLoading.value = false
  }
}

// 转换菜单树数据格式
const convertMenuTree = (menus: any[]): MenuNode[] => {
  return menus.map(menu => ({
    code: menu.code,
    name: menu.name,
    type: menu.menuType,
    description: menu.description,
    children: menu.children ? convertMenuTree(menu.children) : undefined
  }))
}

// 菜单树搜索过滤
const filterMenuTreeNode = (value: string, data: MenuNode) => {
  if (!value) return true
  return data.name.toLowerCase().includes(value.toLowerCase())
}

// 监听菜单树搜索
watch(menuTreeSearch, (val) => {
  if (menuTreeRef.value) {
    menuTreeRef.value.filter(val)
  }
})

// 处理菜单树选中变化
const handleMenuTreeCheckChange = () => {
  if (menuTreeRef.value) {
    // 获取所有选中的节点（级联选择后的结果）
    const checkedNodes = menuTreeRef.value.getCheckedNodes()
    selectedMenus.value = checkedNodes
  }
}

// 清空菜单选择
const handleClearMenuSelection = () => {
  if (menuTreeRef.value) {
    menuTreeRef.value.setCheckedKeys([])
  }
  selectedMenus.value = []
}

// 移除单个已选菜单
const handleRemoveSelectedMenu = (item: MenuNode) => {
  if (menuTreeRef.value) {
    // 使用 true 进行级联更新，这样取消勾选父节点时子节点也会被取消
    menuTreeRef.value.setChecked(item.code, false, true)
    // 重新获取当前选中的节点列表
    selectedMenus.value = menuTreeRef.value.getCheckedNodes()
  }
}

// 提交添加菜单
const handleMenuSubmit = async () => {
  if (!selectedRole.value) return

  if (selectedMenus.value.length === 0) {
    ElMessage.warning('请至少选择一个菜单')
    return
  }

  menuSubmitLoading.value = true
  try {
    // 从已选菜单中提取 menuCode
    const selectedMenuCodes = selectedMenus.value.map(menu => menu.code)

    await assignMenusToRole({
      roleCode: selectedRole.value.code,
      menuCodes: selectedMenuCodes
    })

    ElMessage.success('操作成功')
    menuDialogVisible.value = false
    loadMenuList()
  } catch (error: any) {
    console.error('保存菜单失败:', error)
    const errorMsg = error?.response?.data?.message || error?.message || '操作失败'
    ElMessage.error(errorMsg)
  } finally {
    menuSubmitLoading.value = false
  }
}

// 移除成员
const handleRemoveMember = async (member: MemberItem) => {
  if (!selectedRole.value) return

  const typeName = member.type === 'department' ? '部门' : member.type === 'post' ? '岗位' : '人员'

  try {
    await ElMessageBox.confirm(
      `确定要从角色中移除${typeName} "${member.name}" 吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    if (member.type === 'department') {
      await removeDepartmentFromRole(selectedRole.value.code, member.originalCode)
    } else if (member.type === 'post') {
      await removePostFromRole(selectedRole.value.code, member.originalCode)
    } else {
      await removeUserFromRole(selectedRole.value.code, member.originalCode)
    }

    ElMessage.success('操作成功')
    loadMemberList()
  } catch (error: unknown) {
    if (error !== 'cancel') {
      console.error('移除成员失败:', error)
      ElMessage.error('操作失败')
    }
  }
}

// 重置角色表单
const resetRoleForm = () => {
  roleFormData.code = ''
  roleFormData.name = ''
  roleFormData.description = ''
  roleFormData.sort = 0
  roleFormData.status = true
}

// 打开新增角色对话框
const handleAddRole = () => {
  isEditRole.value = false
  resetRoleForm()
  roleDialogVisible.value = true
}

// 打开编辑角色对话框
const handleEditRole = () => {
  if (!selectedRole.value) return
  isEditRole.value = true
  resetRoleForm()

  roleFormData.code = selectedRole.value.code
  roleFormData.name = selectedRole.value.name
  roleFormData.description = selectedRole.value.description || ''
  roleFormData.sort = selectedRole.value.sort || 0
  roleFormData.status = selectedRole.value.status

  roleDialogVisible.value = true
}

// 删除角色
const handleDeleteRole = async () => {
  if (!selectedRole.value) return

  try {
    await ElMessageBox.confirm(
      `确定要删除角色 "${selectedRole.value.name}" 吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await deleteRole(selectedRole.value.code)
    ElMessage.success('删除成功')
    selectedRole.value = null
    loadRoleList()
  } catch (error: unknown) {
    if (error !== 'cancel') {
      console.error('删除角色失败:', error)
      ElMessage.error('操作失败')
    }
  }
}

// 提交角色表单
const handleRoleSubmit = async () => {
  if (!roleFormRef.value) return

  await roleFormRef.value.validate(async valid => {
    if (!valid) return

    roleSubmitLoading.value = true
    try {
      if (isEditRole.value && roleFormData.code) {
        // 更新角色
        await updateRole(roleFormData.code, roleFormData as RoleManageDto.Update)
        ElMessage.success('更新成功')

        // 同步更新当前选中的角色数据，刷新右侧详情
        if (selectedRole.value && selectedRole.value.code === roleFormData.code) {
          selectedRole.value = {
            ...selectedRole.value,
            name: roleFormData.name,
            description: roleFormData.description,
            sort: roleFormData.sort,
            status: roleFormData.status ?? true
          }
        }
      } else {
        // 创建角色
        await createRole(roleFormData as RoleManageDto.Create)
        ElMessage.success('创建成功')
      }
      roleDialogVisible.value = false
      loadRoleList()
    } catch (error) {
      console.error('提交失败:', error)
      ElMessage.error('操作失败')
    } finally {
      roleSubmitLoading.value = false
    }
  })
}

// 页面加载时获取数据
onMounted(() => {
  loadRoleList()
})
</script>

<style scoped lang="scss">
@use '@/styles/variables.scss' as *;
.permission-manage-container {
  display: flex;
  height: 100%;
  min-height: calc(100vh - 120px);
  background-color: var(--el-fill-color-light);
  gap: 10px;

  // 左侧角色列表区域
  .role-list-section {
    width: 320px;
    flex-shrink: 0;
    background-color: var(--el-color-white);
    border-radius: 8px;
    box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
    display: flex;
    flex-direction: column;
    overflow: hidden;

    .role-list-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 16px 20px;
      border-bottom: 1px solid var(--el-border-color-lighter);

      .section-title {
        margin: 0;
        font-size: 16px;
        font-weight: 600;
        color: var(--el-text-color-primary);
      }
    }

    .role-search {
      padding: 12px 16px;
      border-bottom: 1px solid var(--el-border-color-lighter);
    }

    .role-list-content {
      flex: 1;
      overflow-y: auto;
      padding: 8px;

      .role-item {
        display: flex;
        align-items: center;
        padding: 12px;
        border-radius: 6px;
        cursor: pointer;
        transition: all 0.3s;
        margin-bottom: 4px;

        &:hover {
          background-color: var(--el-fill-color-light);
        }

        &.active {
          background-color: var(--el-color-primary-light-9);
          border-left: 3px solid var(--el-color-primary);
        }

        .role-item-icon {
          width: 40px;
          height: 40px;
          border-radius: 50%;
          background: $brand-gradient;
          display: flex;
          align-items: center;
          justify-content: center;
          color: var(--el-color-white);
          margin-right: 12px;
          flex-shrink: 0;
        }

        .role-item-info {
          flex: 1;
          min-width: 0;

          .role-item-name {
            font-size: 14px;
            font-weight: 500;
            color: var(--el-text-color-primary);
            margin-bottom: 4px;
            white-space: nowrap;
            overflow: hidden;
            text-overflow: ellipsis;
          }

          .role-item-code {
            font-size: 12px;
            color: var(--el-text-color-secondary);
            white-space: nowrap;
            overflow: hidden;
            text-overflow: ellipsis;
          }
        }

        .role-item-status {
          flex-shrink: 0;
          margin-left: 8px;
        }
      }
    }
  }

  // 右侧角色配置区域
  .role-config-section {
    flex: 1;
    background-color: var(--el-color-white);
    border-radius: 8px;
    box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
    display: flex;
    flex-direction: column;
    overflow: hidden;

    &.empty {
      display: flex;
      align-items: center;
      justify-content: center;
    }

    // 角色头部信息
    .role-header {
      display: flex;
      align-items: center;
      padding: 24px;
      border-bottom: 1px solid var(--el-border-color-lighter);
      background: linear-gradient(135deg, var(--el-fill-color-light) 0%, var(--el-color-white) 100%);

      .role-avatar {
        width: 64px;
        height: 64px;
        border-radius: 50%;
        background: $brand-gradient;
        display: flex;
        align-items: center;
        justify-content: center;
        color: var(--el-color-white);
        margin-right: 20px;
        flex-shrink: 0;
        box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
      }

      .role-info {
        flex: 1;
        min-width: 0;

        .role-name-row {
          display: flex;
          align-items: center;
          gap: 12px;
          margin-bottom: 8px;

          .role-name {
            font-size: 20px;
            font-weight: 600;
            color: var(--el-text-color-primary);
          }
        }

        .role-description {
          font-size: 14px;
          color: var(--el-text-color-regular);
          line-height: 1.5;
        }
      }

      .role-actions {
        display: flex;
        gap: 8px;
        flex-shrink: 0;
      }
    }

    // Tab 分区
    .role-tabs-section {
      flex: 1;
      padding: 20px;
      overflow: hidden;

      :deep(.el-tabs) {
        height: 100%;
        display: flex;
        flex-direction: column;

        .el-tabs__content {
          flex: 1;
          display: flex;
          flex-direction: column;
          overflow: hidden;
          padding: 0;

          :deep(.el-tab-pane) {
            flex: 1 !important;
            display: flex !important;
            flex-direction: column !important;
            min-height: 0;
            padding: 0 !important;
            height: auto !important;
          }
        }
      }

      .tab-placeholder {
        display: flex;
        align-items: center;
        justify-content: center;
        min-height: 400px;
      }

      // 成员列表容器
      .member-list-container {
        height: 100%;
        display: flex;
        flex-direction: column;
        padding: 16px 4px 0;

        .member-list-header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 16px;
          gap: 12px;
          flex-shrink: 0;
        }

        .member-list-content {
          flex: 1;
          overflow: auto;

          .member-name-cell {
            display: flex;
            align-items: center;
            gap: 8px;

            .member-name {
              font-weight: 500;
            }
          }

          :deep(.el-table) {
            border-radius: 8px;
            overflow: hidden;
          }
        }
      }

      // 菜单列表容器
      .menu-list-container {
        height: 100%;
        display: flex;
        flex-direction: column;
        padding: 16px 4px 0;

        .menu-list-header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 16px;
          gap: 12px;
          flex-shrink: 0;
        }

        .menu-list-content {
          flex: 1;
          overflow: auto;

          .menu-name-cell {
            display: inline-flex;
            align-items: center;
            flex-shrink: 0;

            .menu-icon {
              margin-right: 8px;
              font-size: 16px;
              width: 16px;
              height: 16px;
            }

            .menu-name {
              font-weight: 500;
            }
          }

          :deep(.el-table) {
            border-radius: 8px;
            overflow: hidden;
          }
        }
      }
    }
  }
}

// 移动端适配
@media screen and (max-width: 768px) {
  .permission-manage-container {
    flex-direction: column;
    padding: 12px;
    gap: 12px;

    .role-list-section {
      width: 100%;
      max-height: 400px;
    }

    .role-config-section {
      .role-header {
        flex-direction: column;
        text-align: center;
        padding: 16px;

        .role-avatar {
          margin-right: 0;
          margin-bottom: 12px;
        }

        .role-info {
          .role-name-row {
            justify-content: center;
          }
        }

        .role-actions {
          margin-top: 12px;
          justify-content: center;
        }
      }

      .role-tabs-section {
        padding: 12px;

        .member-list-container,
        .menu-list-container {
          .member-list-header,
          .menu-list-header {
            flex-direction: column;
            gap: 12px;
            align-items: flex-start;

            .el-input {
              width: 100% !important;
            }

            .el-button {
              width: 100%;
            }
          }
        }
      }
    }
  }
}

// 添加成员弹框样式
:deep(.member-dialog) {
  .el-dialog__body {
    padding: 0;
  }
}

.member-select-container {
  display: flex;
  height: 450px;
  border-top: 1px solid var(--el-border-color-lighter);
  border-bottom: 1px solid var(--el-border-color-lighter);

  .member-tree-section {
    width: 50%;
    border-right: 1px solid var(--el-border-color-lighter);
    display: flex;
    flex-direction: column;
    padding: 16px;

    .tree-search {
      margin-bottom: 12px;
    }

    .tree-content {
      flex: 1;
      overflow: auto;

      .tree-node-item {
        display: flex;
        align-items: center;
        gap: 6px;

        .node-label {
          font-size: 14px;
        }
      }

      :deep(.el-tree-node__content) {
        height: 32px;
      }
    }
  }

  .member-selected-section {
    width: 50%;
    display: flex;
    flex-direction: column;
    padding: 16px;

    .selected-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;
      padding-bottom: 12px;
      border-bottom: 1px solid var(--el-border-color-lighter);

      .selected-title {
        font-size: 14px;
        color: var(--el-text-color-regular);
      }
    }

    .selected-list {
      flex: 1;
      overflow: auto;

      .selected-item {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: 8px 0;
        border-bottom: 1px solid var(--app-bg-main);

        .selected-item-info {
          display: flex;
          align-items: center;
          gap: 8px;

          .selected-name {
            font-size: 14px;
            color: var(--el-text-color-primary);
          }
        }
      }
    }
  }
}

// 添加菜单弹框样式
:deep(.menu-dialog) {
  .el-dialog__body {
    padding: 0;
  }
}

.menu-select-container {
  display: flex;
  height: 450px;
  border-top: 1px solid var(--el-border-color-lighter);
  border-bottom: 1px solid var(--el-border-color-lighter);

  .menu-tree-section {
    width: 50%;
    border-right: 1px solid var(--el-border-color-lighter);
    display: flex;
    flex-direction: column;
    padding: 16px;

    .tree-search {
      margin-bottom: 12px;
    }

    .tree-content {
      flex: 1;
      overflow: auto;

      .tree-node-item {
        display: flex;
        align-items: center;
        gap: 6px;

        .node-label {
          font-size: 14px;
        }
      }

      :deep(.el-tree-node__content) {
        height: 32px;
      }
    }
  }

  .menu-selected-section {
    width: 50%;
    display: flex;
    flex-direction: column;
    padding: 16px;

    .selected-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;
      padding-bottom: 12px;
      border-bottom: 1px solid var(--el-border-color-lighter);

      .selected-title {
        font-size: 14px;
        color: var(--el-text-color-regular);
      }
    }

    .selected-list {
      flex: 1;
      overflow: auto;

      .selected-item {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: 8px 0;
        border-bottom: 1px solid var(--app-bg-main);

        .selected-item-info {
          display: flex;
          align-items: center;
          gap: 8px;

          .selected-name {
            font-size: 14px;
            color: var(--el-text-color-primary);
          }
        }
      }
    }
  }
}

// 弹框移动端适配
@media screen and (max-width: 768px) {
  :deep(.member-dialog),
  :deep(.menu-dialog) {
    width: 90% !important;

    .member-select-container,
    .menu-select-container {
      flex-direction: column;
      height: auto;

      .member-tree-section,
      .member-selected-section,
      .menu-tree-section,
      .menu-selected-section {
        width: 100%;
        border-right: none;
        border-bottom: 1px solid var(--el-border-color-lighter);
        max-height: 300px;
      }

      .member-selected-section,
      .menu-selected-section {
        border-bottom: none;
      }
    }
  }
}
</style>
