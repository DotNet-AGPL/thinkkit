// utils/request.js
// 网络请求封装

const app = getApp()

// 默认配置
const DEFAULT_CONFIG = {
  timeout: 30000,      // 默认超时时间 30s
  retryCount: 2,       // 默认重试次数
  retryDelay: 1000     // 重试延迟 1s
}

/**
 * 延迟函数
 * @param {number} ms 延迟毫秒数
 */
function delay(ms) {
  return new Promise(resolve => setTimeout(resolve, ms))
}

/**
 * 发起网络请求
 * @param {Object} options 请求配置
 * @param {string} options.url 请求地址（相对路径，会自动拼接baseUrl）
 * @param {string} options.method 请求方法
 * @param {Object} options.data 请求数据
 * @param {boolean} options.needAuth 是否需要认证
 * @param {number} options.timeout 超时时间
 * @param {number} options.retryCount 重试次数
 * @param {boolean} options.showLoading 是否显示加载提示
 * @param {string} options.loadingText 加载提示文字
 */
function request(options) {
  const { 
    url, 
    method = 'GET', 
    data = {}, 
    needAuth = true,
    timeout = DEFAULT_CONFIG.timeout,
    retryCount = DEFAULT_CONFIG.retryCount,
    showLoading = false,
    loadingText = '加载中...'
  } = options

  // 显示加载提示
  if (showLoading) {
    wx.showLoading({ title: loadingText, mask: true })
  }

  // 构建完整URL
  const fullUrl = url.startsWith('http') ? url : app.globalData.baseUrl + url

  // 构建请求头
  const header = {
    'Content-Type': 'application/json'
  }
  
  // 添加认证token
  if (needAuth && app.globalData.token) {
    header['Authorization'] = 'Bearer ' + app.globalData.token
  }

  return new Promise((resolve, reject) => {
    let currentRetry = 0

    const doRequest = () => {
      const requestTask = wx.request({
        url: fullUrl,
        method,
        data,
        header,
        timeout,
        success(res) {
          if (showLoading) wx.hideLoading()
          
          console.log(`[Request] ${method} ${url}`, res)
          
          if (res.statusCode === 200) {
            // 检查业务状态码
            if (res.data.code === 200) {
              resolve(res.data.data)
            } else {
              // 业务错误
              const errorMsg = res.data.message || '请求失败'
              console.error('[Request] Business Error:', errorMsg)
              
              // 3003: 未绑定账号
              if (res.data.code === 3003) {
                reject({
                  needBind: true,
                  message: errorMsg
                })
                return
              }
              
              wx.showToast({
                title: errorMsg,
                icon: 'none'
              })
              reject(new Error(errorMsg))
            }
          } else if (res.statusCode === 401) {
            // 未授权，清除登录信息
            app.clearLoginInfo()
            wx.showToast({
              title: '登录已过期，请重新登录',
              icon: 'none'
            })
            setTimeout(() => {
              wx.reLaunch({
                url: '/pages/login/login'
              })
            }, 1500)
            reject(new Error('未授权'))
          } else if (res.statusCode >= 500 && currentRetry < retryCount) {
            // 服务器错误，尝试重试
            currentRetry++
            console.log(`[Request] 重试 ${currentRetry}/${retryCount}`)
            delay(DEFAULT_CONFIG.retryDelay).then(doRequest)
          } else {
            wx.showToast({
              title: `请求失败(${res.statusCode})`,
              icon: 'none'
            })
            reject(new Error(`请求失败(${res.statusCode})`))
          }
        },
        fail(err) {
          if (showLoading) wx.hideLoading()
          
          console.error('[Request] Network Error:', err)
          
          // 网络错误，尝试重试
          if (currentRetry < retryCount) {
            currentRetry++
            console.log(`[Request] 网络错误，重试 ${currentRetry}/${retryCount}`)
            delay(DEFAULT_CONFIG.retryDelay).then(doRequest)
          } else {
            wx.showToast({
              title: '网络连接失败',
              icon: 'none'
            })
            reject(err)
          }
        }
      })

      // 返回 requestTask 以便可以取消请求
      return requestTask
    }

    doRequest()
  })
}

/**
 * GET请求
 */
function get(url, data = {}, needAuth = true, options = {}) {
  return request({
    url,
    method: 'GET',
    data,
    needAuth,
    ...options
  })
}

/**
 * POST请求
 */
function post(url, data = {}, needAuth = true, options = {}) {
  return request({
    url,
    method: 'POST',
    data,
    needAuth,
    ...options
  })
}

/**
 * PUT请求
 */
function put(url, data = {}, needAuth = true, options = {}) {
  return request({
    url,
    method: 'PUT',
    data,
    needAuth,
    ...options
  })
}

/**
 * DELETE请求
 */
function del(url, data = {}, needAuth = true, options = {}) {
  return request({
    url,
    method: 'DELETE',
    data,
    needAuth,
    ...options
  })
}

/**
 * 上传文件
 * @param {Object} options 上传配置
 */
function upload(options) {
  const { url, filePath, name = 'file', formData = {}, needAuth = true } = options
  
  const fullUrl = url.startsWith('http') ? url : app.globalData.baseUrl + url
  
  const header = {}
  if (needAuth && app.globalData.token) {
    header['Authorization'] = 'Bearer ' + app.globalData.token
  }

  return new Promise((resolve, reject) => {
    wx.uploadFile({
      url: fullUrl,
      filePath,
      name,
      formData,
      header,
      success(res) {
        if (res.statusCode === 200) {
          const data = JSON.parse(res.data)
          if (data.code === 200) {
            resolve(data.data)
          } else {
            reject(new Error(data.message || '上传失败'))
          }
        } else {
          reject(new Error('上传失败'))
        }
      },
      fail: reject
    })
  })
}

/**
 * 下载文件
 * @param {Object} options 下载配置
 */
function download(options) {
  const { url, needAuth = true } = options
  
  const fullUrl = url.startsWith('http') ? url : app.globalData.baseUrl + url
  
  const header = {}
  if (needAuth && app.globalData.token) {
    header['Authorization'] = 'Bearer ' + app.globalData.token
  }

  return new Promise((resolve, reject) => {
    wx.downloadFile({
      url: fullUrl,
      header,
      success(res) {
        if (res.statusCode === 200) {
          resolve(res.tempFilePath)
        } else {
          reject(new Error('下载失败'))
        }
      },
      fail: reject
    })
  })
}

module.exports = {
  request,
  get,
  post,
  put,
  del,
  upload,
  download,
  DEFAULT_CONFIG
}