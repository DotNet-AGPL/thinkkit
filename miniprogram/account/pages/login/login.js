// pages/login/login.js
const auth = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: {
    loading: false,
    agreed: false // 用户是否同意协议，默认未勾选
  },

  // 协议勾选切换
  handleAgreementCheck() {
    this.setData({
      agreed: !this.data.agreed
    })
  },

  onLoad(options) {
    // 检查是否已登录
    if (auth.checkLogin()) {
      this.redirectToHome()
    }
  },

  // 微信一键登录
  handleWechatLogin() {
    if (this.data.loading) return

    this.setData({ loading: true })
    util.showLoading('登录中...')

    auth.wxLogin()
      .then(userInfo => {
        util.hideLoading()
        this.setData({ loading: false })
        
        util.showToast('登录成功', 'success')
        setTimeout(() => {
          this.redirectToHome()
        }, 1000)
      })
      .catch(err => {
        util.hideLoading()
        this.setData({ loading: false })

        // 需要绑定账号
        if (err.needBind) {
          util.showToast('请先绑定账号', 'none')
          setTimeout(() => {
            wx.navigateTo({
              url: `/pages/bind/bind?openId=${err.openId || ''}&unionId=${err.unionId || ''}`
            })
          }, 1000)
        } else {
          util.showToast(err.message || '登录失败', 'none')
        }
      })
  },

  // 用户协议
  handleUserAgreement() {
    wx.navigateTo({
      url: '/pages/webview/webview?url=https://example.com/agreement'
    })
  },

  // 隐私政策
  handlePrivacyPolicy() {
    wx.navigateTo({
      url: '/pages/webview/webview?url=https://example.com/privacy'
    })
  },

  // 跳转到首页
  redirectToHome() {
    wx.reLaunch({
      url: '/pages/index/index'
    })
  }
})
