import { ref, reactive, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import type { MenuManageVo, MenuManageDto, MenuType } from '@/types/sysModule/menu'
import {
  getAllMenuTree,
  createMenu,
  updateMenu,
  deleteMenu,
  updateMenuStatus
} from '@/api/sysModule/menu'

// 扁平化菜单项类型（移动端用）
export interface FlatMenuItem extends MenuManageVo.Menu {
  _level: number
  _hasChildren: boolean
  _expanded: boolean
}

export function useMenuManage() {

  // 加载状态
  const loading = ref(false)
  const submitLoading = ref(false)

  // 菜单树数据
  const menuTreeData = ref<MenuManageVo.Menu[]>([])
  const originalMenuTree = ref<MenuManageVo.Menu[]>([])

  // 搜索关键词
  const searchKeyword = ref('')

  // 状态筛选
  const statusFilter = ref<boolean | undefined>(undefined)

  // 展开状态记录（移动端用）
  const expandedIds = ref<Set<string>>(new Set())

  // 对话框状态
  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const dialogTitle = computed(() => isEdit.value ? '编辑菜单' : '新增菜单')

  // 表单数据
  const formData = reactive<MenuManageDto.Save>({
    parentCode: "",
    code: '',
    name: '',
    menuType: 'MENU',
    path: '',
    icon: '',
    sort: 0,
    status: true,
    permission: '',
    description: ''
  })

  // 当菜单类型变更时，非 MENU 类型清除路由路径
  watch(() => formData.menuType, (newType) => {
    if (newType !== 'MENU') {
      formData.path = ''
    }
  })

  // 菜单树选项（用于上级菜单选择，过滤掉按钮类型）
  const menuTreeOptions = computed(() => {
    const filterTree = (nodes: MenuManageVo.Menu[]): MenuManageVo.Menu[] => {
      return nodes
        .filter(n => n.menuType !== 'BUTTON')
        .map(n => ({
          ...n,
          children: n.children ? filterTree(n.children) : []
        }))
    }
    const root = { code: "", name: '顶级菜单', children: filterTree(originalMenuTree.value) }
    return [root]
  })

  // 扁平化菜单列表（移动端用）
  const flatMenuList = computed<FlatMenuItem[]>(() => {
    const result: FlatMenuItem[] = []

    const flatten = (items: MenuManageVo.Menu[], level: number = 0) => {
      items.forEach(item => {
        const hasChildren = !!(item.children && item.children.length > 0)
        const expanded = expandedIds.value.has(item.code)

        result.push({
          ...item,
          _level: level,
          _hasChildren: hasChildren,
          _expanded: expanded
        })

        if (expanded && hasChildren && item.children) {
          flatten(item.children, level + 1)
        }
      })
    }

    flatten(menuTreeData.value)
    return result
  })

  // 表单验证规则
  const formRules: FormRules = {
    code: [
      { required: false, message: '请输入菜单编码', trigger: 'blur' },
      { min: 2, max: 50, message: '菜单编码长度在 2 到 50 个字符', trigger: 'blur' },
      { pattern: /^[a-zA-Z0-9_-]+$/, message: '菜单编码只能包含字母、数字、下划线和横线', trigger: 'blur' }
    ],
    name: [
      { required: true, message: '请输入菜单名称', trigger: 'blur' },
      { min: 2, max: 50, message: '菜单名称长度在 2 到 50 个字符', trigger: 'blur' }
    ],
    menuType: [
      { required: true, message: '请选择菜单类型', trigger: 'change' }
    ],
    path: [
      { required: false, message: '请输入路由路径', trigger: 'blur', validator: (_rule, _value, callback) => {
        if (formData.menuType === 'MENU' && !formData.path) {
            callback(new Error('请输入路由路径'))
        } else {
          callback()
        }
      }}
    ]
  }

  // 获取菜单类型文本
  const getMenuTypeText = (type: MenuType): string => {
    const typeMap: Record<MenuType, string> = {
      DIRECTORY: '目录',
      MENU: '菜单',
      BUTTON: '按钮'
    }
    return typeMap[type] || type
  }

  // 获取菜单类型标签样式
  const getMenuTypeType = (type: MenuType): string => {
    const typeMap: Record<MenuType, string> = {
      DIRECTORY: 'primary',
      MENU: 'success',
      BUTTON: 'warning'
    }
    return typeMap[type] || 'info'
  }

  // 根据 code 查找并更新节点
  const updateNodeInTree = (tree: MenuManageVo.Menu[], code: string, updater: (node: MenuManageVo.Menu) => void): boolean => {
    for (const node of tree) {
      if (node.code === code) {
        updater(node)
        return true
      }
      if (node.children && updateNodeInTree(node.children, code, updater)) {
        return true
      }
    }
    return false
  }

  // 根据 code 查找并移除节点
  const removeNodeFromTree = (tree: MenuManageVo.Menu[], code: string): boolean => {
    for (let i = 0; i < tree.length; i++) {
      const node = tree[i]
      if (!node) continue
      if (node.code === code) {
        tree.splice(i, 1)
        return true
      }
      if (node.children && removeNodeFromTree(node.children, code)) {
        return true
      }
    }
    return false
  }

  // 根据 parentCode 查找父节点
  const findParentNode = (tree: MenuManageVo.Menu[], parentCode: string): MenuManageVo.Menu | null => {
    if (!parentCode) return null
    for (const node of tree) {
      if (node.code === parentCode) return node
      if (node.children) {
        const found = findParentNode(node.children, parentCode)
        if (found) return found
      }
    }
    return null
  }

  // 搜索过滤函数
  const filterTreeByKeyword = (tree: MenuManageVo.Menu[], keyword: string, status?: boolean): MenuManageVo.Menu[] => {
    if (!keyword && status === undefined) return tree

    const result: MenuManageVo.Menu[] = []

    for (const node of tree) {
      const isKeywordMatch =
        !keyword ||
        node.name?.toLowerCase().includes(keyword.toLowerCase()) ||
        node.code?.toLowerCase().includes(keyword.toLowerCase()) ||
        node.permission?.toLowerCase().includes(keyword.toLowerCase()) ||
        node.path?.toLowerCase().includes(keyword.toLowerCase())

      const isStatusMatch = status === undefined || node.status === status

      const filteredChildren = node.children
        ? filterTreeByKeyword(node.children, keyword, status)
        : []

      if ((isKeywordMatch && isStatusMatch) || filteredChildren.length > 0) {
        result.push({
          ...node,
          children: filteredChildren.length > 0 ? filteredChildren : node.children
        })
      }
    }

    return result
  }

  // 搜索处理
  const handleSearch = () => {
    if (!searchKeyword.value && statusFilter.value === undefined) {
      menuTreeData.value = originalMenuTree.value
    } else {
      menuTreeData.value = filterTreeByKeyword(originalMenuTree.value, searchKeyword.value, statusFilter.value)
    }
  }

  // 加载菜单树数据
  const loadMenuTree = async () => {
    loading.value = true
    try {
      const res = await getAllMenuTree()
      originalMenuTree.value = res || []
      menuTreeData.value = res || []
      // 默认展开第一级
      menuTreeData.value.forEach(item => {
        if (item.children && item.children.length > 0) {
          expandedIds.value.add(item.code)
        }
      })
    } catch (error) {
      console.error('加载菜单树失败', error)
    } finally {
      loading.value = false
    }
  }

  // 切换展开/折叠（移动端用）
  const toggleExpand = (item: FlatMenuItem) => {
    if (expandedIds.value.has(item.code)) {
      expandedIds.value.delete(item.code)
    } else {
      expandedIds.value.add(item.code)
    }
    expandedIds.value = new Set(expandedIds.value)
  }

  // 重置表单
  const resetForm = () => {
    formData.parentCode = ""
    formData.code = ''
    formData.name = ''
    formData.menuType = 'MENU'
    formData.path = ''
    formData.icon = ''
    formData.sort = 0
    formData.status = true
    formData.permission = ''
    formData.description = ''
  }

  // 打开新增对话框
  const handleAdd = () => {
    isEdit.value = false
    resetForm()
    dialogVisible.value = true
  }

  // 打开新增子菜单对话框
  const handleAddChild = (row: MenuManageVo.Menu) => {
    isEdit.value = false
    resetForm()
    formData.parentCode = row.code
    dialogVisible.value = true
  }

  // 打开编辑对话框
  const handleEdit = (row: MenuManageVo.Menu) => {
    isEdit.value = true
    resetForm()

    formData.code = row.code
    formData.parentCode = row.parentCode
    formData.name = row.name
    formData.menuType = row.menuType
    formData.path = row.path || ''
    formData.icon = row.icon || ''
    formData.sort = row.sort
    formData.status = row.status ?? true
    formData.permission = row.permission || ''
    formData.description = row.description || ''

    dialogVisible.value = true
  }

  // 删除菜单
  const handleDelete = async (row: MenuManageVo.Menu) => {
    // C：存在子菜单时禁止删除（前端前置限制，后端亦会校验）
    if (row.children && row.children.length > 0) {
      ElMessage.warning('该菜单下存在子菜单，请先删除子菜单')
      return
    }
    try {
      await ElMessageBox.confirm(
        `确定要删除菜单 "${row.name}" 吗？`,
        '提示',
        {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }
      )

      await deleteMenu(row.code)
      ElMessage.success('删除成功')
      // 局部刷新：从树中移除节点
      removeNodeFromTree(menuTreeData.value, row.code)
    } catch (error: unknown) {
      if (error !== 'cancel') {
        console.error('删除菜单失败', error)
      }
    }
  }

  // 状态变更
  const handleStatusChange = async (row: MenuManageVo.Menu, status: boolean) => {
    try {
      await updateMenuStatus(row.code, status)
      ElMessage.success('操作成功')
    } catch (error) {
      console.error('操作失败', error)
      row.status = !status
    }
  }

  // 提交表单（由表单组件调用）
  const handleSubmit = async (formInstance: FormInstance | undefined) => {
    if (!formInstance) return

    await formInstance.validate(async (valid) => {
      if (!valid) return

      submitLoading.value = true
      try {
        if (isEdit.value && formData.code) {
          const res = await updateMenu(formData.code, formData)
          ElMessage.success('更新成功')
          // 判断是否更换了父菜单
          const oldNode = menuTreeData.value
            .flatMap(function collect(n: MenuManageVo.Menu): MenuManageVo.Menu[] {
              return [n, ...(n.children ? n.children.flatMap(collect) : [])]
            })
            .find(n => n.code === formData.code)

          if (oldNode && oldNode.parentCode !== formData.parentCode) {
            // 父菜单变更：移除旧位置，插入新位置
            if (formData.code) {
              removeNodeFromTree(menuTreeData.value, formData.code)
            }
            const parentNode = findParentNode(menuTreeData.value, formData.parentCode || '')
            const newNode: MenuManageVo.Menu = { ...res, children: oldNode.children || [] }
            if (parentNode) {
              if (!parentNode.children) parentNode.children = []
              parentNode.children.push(newNode)
            } else {
              menuTreeData.value.push(newNode)
            }
          } else {
            // 未更换父菜单：直接更新节点属性
            if (formData.code) {
              updateNodeInTree(menuTreeData.value, formData.code, (node) => {
                Object.assign(node, res, { children: node.children })
              })
            }
          }
        } else {
          const res = await createMenu(formData)
          ElMessage.success('创建成功')
          // 局部刷新：插入新节点到父节点
          const newNode: MenuManageVo.Menu = { ...res, children: [] }
          if (formData.parentCode) {
            const parentNode = findParentNode(menuTreeData.value, formData.parentCode)
            if (parentNode) {
              if (!parentNode.children) parentNode.children = []
              parentNode.children.push(newNode)
            }
          } else {
            menuTreeData.value.push(newNode)
          }
        }
        dialogVisible.value = false
      } catch (error) {
        console.error('操作失败', error)
      } finally {
        submitLoading.value = false
      }
    })
  }

  return {
    // 状态
    loading,
    submitLoading,
    menuTreeData,
    flatMenuList,
    dialogVisible,
    isEdit,
    dialogTitle,
    formData,
    menuTreeOptions,
    formRules,
    searchKeyword,
    statusFilter,

    // 方法
    loadMenuTree,
    toggleExpand,
    handleAdd,
    handleAddChild,
    handleEdit,
    handleDelete,
    handleStatusChange,
    handleSubmit,
    handleSearch,
    getMenuTypeText,
    getMenuTypeType
  }
}
