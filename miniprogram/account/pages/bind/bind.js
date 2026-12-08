// pages/bind/bind.js
const auth = require('../../utils/auth')
const util = require('../../utils/util')
const { post } = require('../../utils/request')

Page({
  data: {
    loginName: '',
    password: '',
    confirmPassword: '',
    loading: false,
    openId: '',
    unionId: ''
  },

  onLoad(options) {
    // 获取传递的openId和unionId
    if (options.openId) {
      this.setData({ openId: options.openId })
    }
    if (options.unionId) {
      this.setData({ unionId: options.unionId })
    }
  },

  // 输入账号
  handleloginNameInput(e) {
    this.setData({ loginName: e.detail.value })
  },

  // 输入密码
  handlePasswordInput(e) {
    this.setData({ password: e.detail.value })
  },

  // 输入确认密码
  handleConfirmPasswordInput(e) {
    this.setData({ confirmPassword: e.detail.value })
  },

  // 确认绑定
  async handleBind() {
    const { loginName, password, confirmPassword, loading } = this.data

    // 防止重复提交
    if (loading) return

    // 表单验证
    if (!loginName) {
      util.showToast('请输入账号', 'none')
      return
    }
    if (!password) {
      util.showToast('请输入密码', 'none')
      return
    }
    if (!confirmPassword) {
      util.showToast('请确认密码', 'none')
      return
    }
    if (password !== confirmPassword) {
      util.showToast('两次密码输入不一致', 'none')
      return
    }

    this.setData({ loading: true })
    util.showLoading('绑定中...')

    try {
      // 1. 先获取微信登录code
      const loginRes = await new Promise((resolve, reject) => {
        wx.login({
          success: resolve,
          fail: reject
        })
      })

      if (!loginRes.code) {
        throw new Error('获取微信登录凭证失败')
      }

      // 2. 先用账号密码登录获取用户ID
      const loginResult = await post('/auth/login', {
        loginName: loginName,
        password: password
      }, false)

      // 3. 绑定微信账号
      const bindResult = await auth.bindAccount({
        userId: loginResult.userId,
        code: loginRes.code
      })

      util.hideLoading()
      this.setData({ loading: false })

      // 4. 登录成功，保存token
      const app = getApp()
      app.setLoginInfo(loginResult.token, {
        userId: loginResult.userId,
        loginName: loginResult.loginName,
        username: loginResult.username,
        nickname: loginResult.nickname,
        avatar: loginResult.avatar
      })

      util.showToast('绑定成功', 'success')
      
      setTimeout(() => {
        wx.reLaunch({
          url: '/pages/index/index'
        })
      }, 1000)

    } catch (err) {
      util.hideLoading()
      this.setData({ loading: false })
      
      if (err.needBind) {
        util.showToast('绑定失败，请重试', 'none')
      } else {
        util.showToast(err.message || '绑定失败', 'none')
      }
    }
  },

  // 取消绑定
  handleCancel() {
    wx.navigateBack()
  }
})
