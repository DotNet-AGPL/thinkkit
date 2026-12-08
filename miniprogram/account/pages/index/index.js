// pages/index/index.js
const auth = require('../../utils/auth')
const util = require('../../utils/util')
const menuApi = require('../../api/menu')

// 未登录时的硬编码默认菜单
const DEFAULT_TAB_MENUS = [
  {
    id: 'default-home',
    name: '首页',
    icon: null,
    hasValidIcon: false,
    iconLines: ['首页'],
    children: [
      {
        id: 'default-home-common',
        name: '常用功能',
        children: [
          { id: 'default-1', name: '待办事项', iconColor: '#1890ff' },
          { id: 'default-2', name: '消息通知', iconColor: '#52c41a' },
          { id: 'default-3', name: '公告管理', iconColor: '#fa8c16' },
          { id: 'default-4', name: '日程安排', iconColor: '#722ed1' }
        ]
      }
    ]
  },
  {
    id: 'default-report',
    name: '报表中心',
    icon: null,
    hasValidIcon: false,
    iconLines: ['报表', '中心'],
    children: [
      {
        id: 'default-report-group',
        name: '报表',
        children: [
          { id: 'default-r1', name: '数据报表', iconColor: '#13c2c2' },
          { id: 'default-r2', name: '统计报表', iconColor: '#eb2f96' }
        ]
      }
    ]
  },
  {
    id: 'default-security',
    name: '安全中心',
    icon: null,
    hasValidIcon: false,
    iconLines: ['安全', '中心'],
    children: [
      {
        id: 'default-security-group',
        name: '安全',
        children: [
          { id: 'default-s1', name: '登录日志', iconColor: '#1890ff' },
          { id: 'default-s2', name: '安全设置', iconColor: '#fa8c16' }
        ]
      }
    ]
  },
  {
    id: 'default-workflow',
    name: '流程管理',
    icon: null,
    hasValidIcon: false,
    iconLines: ['流程', '管理'],
    children: [
      {
        id: 'default-workflow-group',
        name: '流程',
        children: [
          { id: 'default-w1', name: '发起流程', iconColor: '#52c41a' },
          { id: 'default-w2', name: '待办任务', iconColor: '#722ed1' }
        ]
      }
    ]
  },
  {
    id: 'default-system',
    name: '系统',
    icon: null,
    hasValidIcon: false,
    iconLines: ['系统'],
    children: [
      {
        id: 'default-system-group',
        name: '系统管理',
        children: [
          { id: 'default-sys1', name: '用户管理', iconColor: '#13c2c2' },
          { id: 'default-sys2', name: '角色管理', iconColor: '#eb2f96' }
        ]
      }
    ]
  },
  {
    id: 'default-gologin',
    name: '去登录',
    icon: null,
    hasValidIcon: false,
    iconLines: ['去登', '录'],
    isLoginEntry: true,
    children: []
  }
]

Page({
  data: {
    isLoggedIn: false,
    userInfo: null,
    avatarText: '?',
    activeIndex: 0,
    tabMenus: [],        // 第一层菜单（底部导航）
    currentGroups: [],   // 当前Tab的第二层菜单（分组，竖向排列）
    currentMenuName: '', // 当前菜单名称
    statusBarHeight: 0,  // 状态栏高度
    loading: true
  },

  onLoad(options) {
    // 获取系统状态栏高度
    const systemInfo = wx.getSystemInfoSync()
    this.setData({ statusBarHeight: systemInfo.statusBarHeight })
    
    const tabIndex = parseInt(options.tabIndex) || 0
    this.setData({ activeIndex: tabIndex })
    this.initPage()
  },

  onShow() {
    this.checkLoginStatus()
    // 每次显示页面时重新初始化（处理登录后刷新）
    this.initPage()
  },

  // 初始化页面
  initPage() {
    if (auth.checkLogin()) {
      this.checkLoginStatus()
      this.loadMenus()
    } else {
      // 未登录时加载硬编码菜单
      this.setData({ 
        isLoggedIn: false, 
        userInfo: null,
        avatarText: '?',
        tabMenus: DEFAULT_TAB_MENUS,
        loading: false 
      })
      this.loadTabContent(this.data.activeIndex)
    }
  },

  // 检查登录状态
  checkLoginStatus() {
    const isLoggedIn = auth.checkLogin()
    const userInfo = auth.getCurrentUser()
    const avatarText = userInfo ? (userInfo.nickname || userInfo.username || '?').charAt(0).toUpperCase() : '?'
    this.setData({ isLoggedIn, userInfo, avatarText })
  },

  // 加载菜单
  async loadMenus() {
    try {
      this.setData({ loading: true })
      const menus = await menuApi.getCurrentUserMenuTree()
      
      // 处理菜单，添加图标显示文字
      const processedMenus = this.processMenus(menus)

      // 存储到全局
      const app = getApp()
      app.globalData = app.globalData || {}
      app.globalData.tabMenus = processedMenus

      this.setData({ 
        tabMenus: processedMenus,
        loading: false
      })

      // 加载当前Tab的内容
      this.loadTabContent(this.data.activeIndex)
    } catch (err) {
      console.log('加载菜单失败:', err)
      this.setData({ loading: false })
      util.showToast('加载菜单失败', 'none')
    }
  },

  // 检测是否为有效的 MD5 值（32位十六进制字符串）
  isValidMd5(icon) {
    if (!icon || typeof icon !== 'string') return false
    // MD5 是32位的十六进制字符串
    return /^[a-fA-F0-9]{32}$/.test(icon)
  },

  // 处理菜单，添加图标显示文字和名称分行
  processMenus(menus, level = 1) {
    return menus.map(menu => {
      const processed = { ...menu }
      
      // 判断是否有有效图标（MD5值）
      const hasValidIcon = this.isValidMd5(processed.icon)
      processed.hasValidIcon = hasValidIcon
      
      // 如果没有有效图标，处理图标显示文字
      if (!hasValidIcon && processed.name) {
        processed.iconLines = this.getIconLines(processed.name)
      }
      
      // 处理名称分行显示（第三层菜单）
      if (level === 3 && processed.name) {
        processed.labelLines = this.getLabelLines(processed.name)
      }
      
      // 递归处理子菜单
      if (processed.children && processed.children.length > 0) {
        processed.children = this.processMenus(processed.children, level + 1)
      }
      return processed
    })
  },

  // 获取图标显示文字分行（用于无图标时的文字显示）
  // 1~3个字：居中1行
  // 4~5个字：居中两行，第一行2个字，第二行2~3个字
  // 6个字以上：居中两行，第一行3个字，第二行3个字
  getIconLines(name) {
    const len = Math.min(name.length, 6)
    const text = name.substring(0, len)
    
    if (len <= 3) {
      // 1~3个字：单行显示
      return [text]
    } else if (len <= 5) {
      // 4~5个字：第一行2个字，第二行剩余
      return [text.substring(0, 2), text.substring(2)]
    } else {
      // 6个字：第一行3个字，第二行3个字
      return [text.substring(0, 3), text.substring(3, 6)]
    }
  },

  // 获取名称分行数组（每行最多2个字）
  getLabelLines(name) {
    const lines = []
    for (let i = 0; i < name.length; i += 2) {
      lines.push(name.substring(i, i + 2))
    }
    return lines
  },

  // 加载Tab内容
  loadTabContent(index) {
    const { tabMenus } = this.data
    if (tabMenus.length > index) {
      const currentMenu = tabMenus[index]
      const currentGroups = currentMenu.children || []
      const currentMenuName = currentMenu.name || ''
      
      this.setData({ currentGroups, currentMenuName })
    }
  },

  // Tab切换
  handleTabChange(e) {
    const { index, item } = e.detail
    
    // 如果是"去登录"入口，跳转到登录页
    if (item && item.isLoginEntry) {
      wx.navigateTo({
        url: '/pages/login/login'
      })
      return
    }
    
    this.setData({ activeIndex: index })
    this.loadTabContent(index)
  },

  // 跳转到"我的"页面或登录页
  handleGoToMine() {
    if (this.data.isLoggedIn) {
      wx.navigateTo({
        url: '/pages/mine/mine'
      })
    } else {
      wx.navigateTo({
        url: '/pages/login/login'
      })
    }
  },

  // 功能点击
  handleFunctionClick(e) {
    const func = e.currentTarget.dataset.func
    
    // 未登录时，点击功能项跳转登录页
    if (!this.data.isLoggedIn) {
      wx.navigateTo({
        url: '/pages/login/login'
      })
      return
    }
    
    if (func.path) {
      wx.navigateTo({
        url: func.path
      })
    } else {
      util.showToast(`${func.name} 功能开发中`, 'none')
    }
  }
})
