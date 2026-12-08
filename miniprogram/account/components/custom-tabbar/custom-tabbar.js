const auth = require('../../utils/auth')

Component({
  properties: {
    // 当前激活的索引
    activeIndex: {
      type: Number,
      value: 0
    },
    // 菜单列表
    menus: {
      type: Array,
      value: []
    }
  },

  data: {
    tabList: [],
    avatarText: '?',
    userInfo: null,
    isLoggedIn: false
  },

  observers: {
    'menus': function(menus) {
      this.initTabList(menus)
    }
  },

  lifetimes: {
    attached() {
      this.loadUserInfo()
    }
  },

  methods: {
    // 初始化Tab列表
    initTabList(menus) {
      const isLoggedIn = auth.checkLogin()
      const tabList = menus.map((item, index) => ({
        id: item.id,
        name: item.name,
        icon: item.icon || null,
        hasValidIcon: item.hasValidIcon || false,
        iconLines: item.iconLines || null,
        path: item.path || `/pages/index/index?tabIndex=${index}`,
        color: this.getTabColor(index),
        activeColor: this.getTabActiveColor(index),
        children: item.children || [],
        isLoginEntry: item.isLoginEntry || false
      }))

      this.setData({ tabList, isLoggedIn })
    },

    // 加载用户信息
    loadUserInfo() {
      const userInfo = auth.getCurrentUser()
      const isLoggedIn = auth.checkLogin()
      if (userInfo) {
        const avatarText = userInfo.nickname ? userInfo.nickname.charAt(0) : userInfo.username ? userInfo.username.charAt(0) : '?'
        this.setData({ 
          userInfo,
          avatarText: avatarText.toUpperCase(),
          isLoggedIn
        })
      } else {
        this.setData({ isLoggedIn: false })
      }
    },

    // 获取Tab颜色
    getTabColor(index) {
      const colors = ['#1890ff', '#52c41a', '#fa8c16', '#722ed1', '#13c2c2', '#eb2f96']
      return colors[index % colors.length]
    },

    // 获取Tab激活颜色
    getTabActiveColor(index) {
      const colors = ['#1890ff', '#52c41a', '#fa8c16', '#722ed1', '#13c2c2', '#eb2f96']
      return colors[index % colors.length]
    },

    // Tab切换
    handleTabChange(e) {
      const { index, item } = e.currentTarget.dataset
      
      // 如果是"去登录"入口，跳转到登录页
      if (item && item.isLoginEntry) {
        wx.navigateTo({
          url: '/pages/login/login'
        })
        return
      }
      
      this.setData({ activeIndex: index })
      
      this.triggerEvent('change', { index, item })

      // 跳转页面
      if (item.path) {
        wx.redirectTo({
          url: item.path,
          fail: () => {
            wx.switchTab({
              url: item.path,
              fail: () => {
                console.log('页面跳转失败')
              }
            })
          }
        })
      }
    }
  }
})