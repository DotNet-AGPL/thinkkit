// utils/auth.js
// 认证相关工具函数

const app = getApp()
const { post, get } = require('./request')

/**
 * 微信登录
 * @param {Object} userInfo 用户信息（可选）
 * @returns {Promise} 登录结果
 */
function wxLogin(userInfo = {}) {
  return new Promise((resolve, reject) => {
    // 1. 调用wx.login获取code
    wx.login({
      success(loginRes) {
        if (loginRes.code) {
          // 2. 发送code到后端
          const loginData = {
            code: loginRes.code
          }
          
          // 添加用户信息
          if (userInfo.nickName) loginData.nickName = userInfo.nickName
          if (userInfo.avatarUrl) loginData.avatarUrl = userInfo.avatarUrl
          if (userInfo.gender) loginData.gender = userInfo.gender
          if (userInfo.province) loginData.province = userInfo.province
          if (userInfo.city) loginData.city = userInfo.city
          if (userInfo.country) loginData.country = userInfo.country
          if (userInfo.language) loginData.language = userInfo.language

          post('/wechat/miniprogram/login', loginData, false)
            .then(res => {
              console.log('登录结果:', res)
              
              if (res.needBind) {
                // 需要绑定账号
                reject({
                  needBind: true,
                  openId: res.openId,
                  unionId: res.unionId,
                  sessionKey: res.sessionKey
                })
              } else {
                // 登录成功
                const userData = {
                  userId: res.userId,
                  usercode: res.usercode,
                  username: res.username,
                  nickname: res.nickname,
                  avatar: res.avatar
                }
                app.setLoginInfo(res.token, userData)
                resolve(userData)
              }
            })
            .catch(err => {
              reject(err)
            })
        } else {
          console.error('wx.login失败:', loginRes.errMsg)
          reject(new Error('微信登录失败'))
        }
      },
      fail(err) {
        console.error('wx.login失败:', err)
        reject(new Error('微信登录失败'))
      }
    })
  })
}

/**
 * 获取微信用户信息
 * @param {string} code 登录凭证
 * @returns {Promise} 用户信息
 */
function getWxUserInfo(code) {
  return get('/wechat/miniprogram/user-info', { code }, false)
}

/**
 * 绑定账号
 * @param {Object} bindData 绑定数据
 * @returns {Promise} 绑定结果
 */
function bindAccount(bindData) {
  return post('/wechat/miniprogram/bind', bindData, false)
}

/**
 * 获取绑定信息
 * @param {number} userId 用户ID
 * @returns {Promise} 绑定信息
 */
function getBindingInfo(userId) {
  return get(`/wechat/miniprogram/binding/${userId}`)
}

/**
 * 获取手机号
 * @param {string} code 手机号授权码
 * @returns {Promise} 手机号信息
 */
function getPhoneNumber(code) {
  return get('/wechat/miniprogram/phone-number', { code }, false)
}

/**
 * 检查登录状态
 * @returns {boolean} 是否已登录
 */
function checkLogin() {
  return app.globalData.isLoggedIn
}

/**
 * 退出登录
 */
function logout() {
  app.clearLoginInfo()
}

/**
 * 获取当前用户信息
 * @returns {Object|null} 用户信息
 */
function getCurrentUser() {
  return app.globalData.userInfo
}

/**
 * 获取Token
 * @returns {string|null} Token
 */
function getToken() {
  return app.globalData.token
}

module.exports = {
  wxLogin,
  getWxUserInfo,
  bindAccount,
  getBindingInfo,
  getPhoneNumber,
  checkLogin,
  logout,
  getCurrentUser,
  getToken
}
