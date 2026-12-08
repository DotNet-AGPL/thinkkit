// app.js
const config = require('./config/index')

App({
  globalData: {
    // 用户信息
    userInfo: null,
    // 登录token
    token: null,
    // 服务器地址（从配置文件获取）
    baseUrl: config.getBaseUrl(),
    // 是否已登录
    isLoggedIn: false,
    // 环境配置
    env: config.currentEnv,
    // debug 模式
    debug: config.isDev()
  },

  onLaunch() {
    config.log('App Launch, 环境:', config.currentEnv)
    config.log('API 地址:', config.getBaseUrl())
    
    // 检查登录状态
    this.checkLoginStatus()
    
    // 检查更新
    this.checkUpdate()
  },

  // 检查登录状态
  checkLoginStatus() {
    const token = wx.getStorageSync('token')
    const userInfo = wx.getStorageSync('userInfo')
    
    if (token && userInfo) {
      this.globalData.token = token
      this.globalData.userInfo = userInfo
      this.globalData.isLoggedIn = true
      config.log('已登录:', userInfo.username)
    } else {
      config.log('未登录')
    }
  },

  // 设置登录信息
  setLoginInfo(token, userInfo) {
    this.globalData.token = token
    this.globalData.userInfo = userInfo
    this.globalData.isLoggedIn = true
    
    wx.setStorageSync('token', token)
    wx.setStorageSync('userInfo', userInfo)
  },

  // 清除登录信息
  clearLoginInfo() {
    this.globalData.token = null
    this.globalData.userInfo = null
    this.globalData.isLoggedIn = false
    
    wx.removeStorageSync('token')
    wx.removeStorageSync('userInfo')
    wx.removeStorageSync('tabMenus')
  },

  // 检查是否需要登录
  requireLogin(callback) {
    if (this.globalData.isLoggedIn) {
      callback && callback()
    } else {
      wx.navigateTo({
        url: '/pages/login/login'
      })
    }
  },

  // 检查小程序更新
  checkUpdate() {
    if (wx.canIUse('getUpdateManager')) {
      const updateManager = wx.getUpdateManager()
      
      updateManager.onCheckForUpdate(res => {
        config.log('检查更新:', res.hasUpdate ? '有新版本' : '已是最新版本')
      })
      
      updateManager.onUpdateReady(() => {
        wx.showModal({
          title: '更新提示',
          content: '新版本已经准备好，是否重启应用？',
          success: res => {
            if (res.confirm) {
              updateManager.applyUpdate()
            }
          }
        })
      })
      
      updateManager.onUpdateFailed(() => {
        config.error('新版本下载失败')
      })
    }
  }
})
