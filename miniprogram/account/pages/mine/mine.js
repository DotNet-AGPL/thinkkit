const auth = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: {
    activeIndex: -1, // 特殊值，表示不在底部导航的任何tab上
    menus: [],
    userInfo: null,
    avatarText: '?',
    avatarColor: '#1890ff'
  },

  onLoad() {
    this.loadUserInfo()
    this.loadMenus()
  },

  onShow() {
    this.loadUserInfo()
  },

  // 加载用户信息
  loadUserInfo() {
    const userInfo = auth.getCurrentUser()
    if (userInfo) {
      const avatarText = userInfo.nickname ? userInfo.nickname.charAt(0) : userInfo.username ? userInfo.username.charAt(0) : '?'
      this.setData({ 
        userInfo,
        avatarText: avatarText.toUpperCase()
      })
    }
  },

  // 加载菜单
  loadMenus() {
    const app = getApp()
    if (app.globalData && app.globalData.tabMenus) {
      this.setData({ 
        menus: app.globalData.tabMenus
      })
    }
  },

  // Tab切换
  handleTabChange(e) {
    const { index } = e.detail
    this.setData({ activeIndex: index })
  },

  // 登录日志
  handleLoginHistory() {
    wx.navigateTo({
      url: '/pages/loginHistory/loginHistory'
    })
  },

  // 退出登录
  async handleLogout() {
    const confirmed = await util.showConfirm('确认退出', '确定要退出登录吗？')
    if (confirmed) {
      auth.logout()
      util.showToast('已退出登录', 'success')
      setTimeout(() => {
        wx.redirectTo({
          url: '/pages/login/login'
        })
      }, 1000)
    }
  }
})
