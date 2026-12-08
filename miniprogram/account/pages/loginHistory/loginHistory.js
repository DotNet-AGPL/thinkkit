// pages/loginHistory/loginHistory.js
const { post } = require('../../utils/request')
const util = require('../../utils/util')

Page({
  data: {
    // 搜索条件
    username: '',
    phone: '',
    
    // 列表数据
    list: [],
    total: 0,
    pageNum: 1,
    pageSize: 5,
    hasMore: true,
    loading: false
  },

  onLoad() {
    this.loadData()
  },

  // 下拉刷新
  onPullDownRefresh() {
    this.setData({
      pageNum: 1,
      list: [],
      hasMore: true
    })
    this.loadData().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  // 上拉加载更多
  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.loadMore()
    }
  },

  // 输入用户名
  handleUsernameInput(e) {
    this.setData({ username: e.detail.value })
  },

  // 输入手机号
  handlePhoneInput(e) {
    this.setData({ phone: e.detail.value })
  },

  // 搜索
  handleSearch() {
    this.setData({
      pageNum: 1,
      list: [],
      hasMore: true
    })
    this.loadData()
  },

  // 重置
  handleReset() {
    this.setData({
      username: '',
      phone: '',
      pageNum: 1,
      list: [],
      hasMore: true
    })
    this.loadData()
  },

  // 加载数据
  async loadData() {
    if (this.data.loading) return

    this.setData({ loading: true })

    try {
      const { username, phone, pageNum, pageSize } = this.data
      const params = {
        pageNum,
        pageSize
      }
      
      if (username) params.username = username
      if (phone) params.phone = phone

      const result = await post('/login-history/list', params)
      
      const newList = result.records.map(item => ({
        ...item,
        loginTime: util.formatDate(item.loginTime),
        logoutTime: item.logoutTime ? util.formatDate(item.logoutTime) : null
      }))

      this.setData({
        list: newList,
        total: result.total,
        hasMore: result.current < result.pages
      })
    } catch (err) {
      console.error('加载登录日志失败:', err)
      util.showToast(err.message || '加载失败', 'none')
    } finally {
      this.setData({ loading: false })
    }
  },

  // 加载更多
  async loadMore() {
    if (this.data.loading || !this.data.hasMore) return

    this.setData({ 
      loading: true,
      pageNum: this.data.pageNum + 1 
    })

    try {
      const { username, phone, pageNum, pageSize } = this.data
      const params = {
        pageNum,
        pageSize
      }
      
      if (username) params.username = username
      if (phone) params.phone = phone

      const result = await post('/login-history/list', params)
      
      const newList = result.records.map(item => ({
        ...item,
        loginTime: util.formatDate(item.loginTime),
        logoutTime: item.logoutTime ? util.formatDate(item.logoutTime) : null
      }))

      this.setData({
        list: [...this.data.list, ...newList],
        hasMore: result.current < result.pages
      })
    } catch (err) {
      console.error('加载更多失败:', err)
      util.showToast(err.message || '加载失败', 'none')
      // 加载失败时恢复页码
      this.setData({ pageNum: this.data.pageNum - 1 })
    } finally {
      this.setData({ loading: false })
    }
  }
})
