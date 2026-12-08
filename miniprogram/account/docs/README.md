# ThinkKit 微信小程序开发文档

## 项目概述

ThinkKit 微信小程序是企业级管理系统的移动端入口，基于微信原生小程序开发，提供用户授权登录、动态菜单导航、登录日志查询、账号绑定等功能。

## 技术栈

- **开发框架**：微信小程序原生开发
- **基础库版本**：3.5.7
- **UI 组件**：自定义组件
- **网络请求**：封装 Promise 的 request 模块（支持重试、超时、Token 自动携带）
- **认证方式**：JWT Token + 微信 OAuth 登录
- **环境管理**：支持 dev/test/prod 三环境配置

## 目录结构

```
miniprogram/account/          # 当前唯一小程序（账号助手）
├── app.js                    # 小程序入口，全局状态管理
├── app.json                  # 小程序全局配置
├── app.wxss                  # 全局样式（通用类）
├── project.config.json       # 项目配置（AppID、编译设置）
├── sitemap.json              # 站点地图配置
├── config/                   # 环境配置
│   └── index.js              # 多环境配置（dev/test/prod）
├── api/                      # API 接口封装
│   └── menu.js               # 菜单相关 API
├── components/               # 自定义组件
│   └── custom-tabbar/        # 自定义底部导航栏
│       ├── custom-tabbar.js
│       ├── custom-tabbar.json
│       ├── custom-tabbar.wxml
│       └── custom-tabbar.wxss
├── pages/                    # 页面目录
│   ├── index/                # 首页（动态菜单）
│   ├── mine/                 # 我的页面
│   ├── login/                # 登录页（微信一键登录）
│   ├── bind/                 # 账号绑定页
│   └── loginHistory/         # 登录日志页
├── utils/                    # 工具函数
│   ├── auth.js               # 认证工具（登录、绑定、Token管理）
│   ├── request.js            # 请求封装（重试、超时、上传下载）
│   └── util.js               # 通用工具（日期格式化、提示、节流防抖）
└── docs/                     # 文档目录
    └── README.md             # 开发文档
```

---

## 核心模块

### 1. 应用入口 (app.js)

全局状态管理和生命周期控制：

```javascript
App({
  globalData: {
    userInfo: null,           // 用户信息
    token: null,              // JWT Token
    baseUrl: '...',           // API 基础地址
    isLoggedIn: false,        // 登录状态
    env: 'prod',              // 当前环境
    debug: false              // 调试模式
  },

  onLaunch() {
    this.checkLoginStatus()   // 检查登录状态
    this.checkUpdate()        // 检查小程序更新
  },

  // 设置登录信息
  setLoginInfo(token, userInfo) { ... },
  
  // 清除登录信息
  clearLoginInfo() { ... },
  
  // 检查是否需要登录
  requireLogin(callback) { ... }
})
```

### 2. 环境配置 (config/index.js)

支持三环境切换，发布时修改 `currentEnv`：

```javascript
const ENV = {
  DEV: 'dev',     // 开发环境
  TEST: 'test',   // 测试环境
  PROD: 'prod'    // 生产环境
}

const currentEnv = ENV.PROD  // 发布时修改

const config = {
  [ENV.DEV]: {
    baseUrl: 'http://localhost:8080/api',
    debug: true
  },
  [ENV.PROD]: {
    baseUrl: 'https://oa.imiguo.cn/api',
    debug: false
  }
}
```

---

## 功能模块

### 1. 用户认证模块

#### 1.1 登录流程

```
┌─────────────┐    ┌─────────────┐    ┌─────────────┐
│   微信登录   │───▶│   获取code  │───▶│  后端换取   │
│  wx.login   │    │             │    │  openId     │
└─────────────┘    └─────────────┘    └─────────────┘
                                              │
                                              ▼
┌─────────────┐    ┌─────────────┐    ┌─────────────┐
│   登录成功   │◀───│  返回Token  │◀───│  检查绑定   │
│  存储Token  │    │             │    │  状态       │
└─────────────┘    └─────────────┘    └─────────────┘
                         │
                         │ needBind: true
                         ▼
                  ┌─────────────┐
                  │  跳转绑定页  │
                  │  输入账号密码 │
                  └─────────────┘
```

#### 1.2 登录方式

- **微信一键登录**：调用 `wx.login` 获取 code，发送到后端换取 openId
- **已绑定用户**：直接返回 JWT Token，完成登录
- **未绑定用户**：返回 `needBind: true`，跳转绑定页面

#### 1.3 登录页 (pages/login)

```javascript
// 微信一键登录
handleWechatLogin() {
  auth.wxLogin()
    .then(userInfo => {
      // 登录成功，跳转首页
      wx.reLaunch({ url: '/pages/index/index' })
    })
    .catch(err => {
      if (err.needBind) {
        // 需要绑定，跳转绑定页
        wx.navigateTo({
          url: `/pages/bind/bind?openId=${err.openId}`
        })
      }
    })
}
```

#### 1.4 账号绑定 (pages/bind)

绑定流程：
1. 用户输入账号密码
2. 调用 `/auth/login` 验证账号
3. 调用 `auth.bindAccount()` 绑定微信
4. 保存 Token，跳转首页

#### 1.5 Token 管理

```javascript
// 存储 Token
wx.setStorageSync('token', token)
wx.setStorageSync('userInfo', userInfo)

// 请求自动携带 Authorization header
header['Authorization'] = 'Bearer ' + app.globalData.token
```

### 2. 首页模块 (pages/index)

#### 2.1 三级菜单结构

```
┌─────────────────────────────────────────────┐
│  ThinkKit                        [我的]    │  ← 自定义导航栏
├─────────────────────────────────────────────┤
│  ┌─────────────────────────────────────┐   │
│  │ 我的流程                            │   │  ← 第二层：分组标题
│  │ ┌──────┐ ┌──────┐ ┌──────┐        │   │
│  │ │发起  │ │待办  │ │已发  │        │   │  ← 第三层：功能按钮
│  │ │流程  │ │流程  │ │流程  │        │   │
│  │ └──────┘ └──────┘ └──────┘        │   │
│  └─────────────────────────────────────┘   │
├─────────────────────────────────────────────┤
│  [首页]  [报表]  [安全]  [流程]  [系统]    │  ← 第一层：底部导航
└─────────────────────────────────────────────┘
```

#### 2.2 菜单层级说明

| 层级 | 说明 | 来源 |
|------|------|------|
| 第一层 | 底部导航栏 Tab | 菜单接口 type=DIRECTORY |
| 第二层 | 页面分组 | 菜单接口 type=MENU |
| 第三层 | 功能按钮 | 菜单接口 type=BUTTON |

#### 2.3 未登录状态

未登录时显示硬编码默认菜单（`DEFAULT_TAB_MENUS`），包含：
- 首页、报表中心、安全中心、流程管理、系统
- "去登录"入口按钮

#### 2.4 图标显示规则

功能按钮图标显示逻辑：

1. **有有效图标（MD5值）**：显示图标图片
2. **无图标**：显示菜单名称前 N 个字
   - 1~3个字：单行显示
   - 4~5个字：两行显示，第一行2字，第二行剩余
   - 6个字以上：两行显示，每行3字

```javascript
// 检测是否为有效的 MD5 值
isValidMd5(icon) {
  return /^[a-fA-F0-9]{32}$/.test(icon)
}
```

### 3. 我的模块 (pages/mine)

功能入口：
- 用户信息展示（头像首字、昵称、手机号）
- 登录日志入口
- 退出登录

### 4. 登录日志模块 (pages/loginHistory)

#### 4.1 功能特点

- 支持按用户名、手机号搜索
- 支持下拉刷新
- 支持上拉加载更多（分页，每页5条）
- 显示登录状态（成功/失败）

#### 4.2 数据展示

每条日志记录包含：
- 用户名、手机号、登录状态
- 登录时间、登录IP、登录地点
- 设备类型、浏览器、操作系统
- 失败原因（仅失败时显示）
- 登出时间、在线时长

---

## 自定义组件

### custom-tabbar 底部导航栏

**属性：**

| 属性 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| activeIndex | Number | 0 | 当前激活索引 |
| menus | Array | [] | 菜单数据数组 |

**事件：**

| 事件名 | 说明 | 回调参数 |
|--------|------|----------|
| change | Tab切换时触发 | { index, item } |

**菜单数据结构：**

```javascript
{
  id: 'menu-id',
  name: '菜单名称',
  icon: 'md5-hash',          // 可选，32位MD5值
  hasValidIcon: false,       // 是否有有效图标
  iconLines: ['菜', '单'],   // 无图标时显示的文字分行
  path: '/pages/xxx/xxx',    // 跳转路径
  isLoginEntry: false,       // 是否为登录入口
  children: []               // 子菜单
}
```

**使用示例：**

```xml
<custom-tabbar 
  activeIndex="{{activeIndex}}" 
  menus="{{tabMenus}}"
  bind:change="handleTabChange"
/>
```

---

## 工具函数

### auth.js - 认证工具

```javascript
const auth = require('../../utils/auth')

// 微信登录
auth.wxLogin(userInfo?)
  .then(userData => { /* 登录成功 */ })
  .catch(err => {
    if (err.needBind) { /* 需要绑定 */ }
  })

// 绑定账号
auth.bindAccount({ userId, code })

// 检查登录状态
auth.checkLogin()  // => boolean

// 获取当前用户
auth.getCurrentUser()  // => Object | null

// 获取Token
auth.getToken()  // => string | null

// 退出登录
auth.logout()
```

### request.js - 请求封装

```javascript
const { get, post, put, del, upload, download } = require('../../utils/request')

// GET 请求
get(url, data?, needAuth?)
get('/menu/user')

// POST 请求
post(url, data?, needAuth?)
post('/login-history/list', { pageNum: 1, pageSize: 10 })

// PUT 请求
put(url, data?, needAuth?)

// DELETE 请求
del(url, data?, needAuth?)

// 上传文件
upload({ url, filePath, name?, formData?, needAuth? })

// 下载文件
download({ url, needAuth? })
```

**请求特性：**
- 自动携带 Token（needAuth=true 时）
- 401 自动跳转登录页
- 5xx 错误自动重试（最多2次）
- 网络错误自动重试
- 支持超时设置（默认30s）

### util.js - 通用工具

```javascript
const util = require('../../utils/util')

// 格式化日期（iOS兼容）
util.formatDate(date, format?)
// util.formatDate('2026-03-06 15:43:47') => '2026-03-06 15:43:47'
// util.formatDate(new Date(), 'YYYY-MM-DD')

// 显示/隐藏加载
util.showLoading('加载中...')
util.hideLoading()

// 显示提示
util.showToast('操作成功', 'success')
util.showToast('操作失败', 'none')

// 确认对话框
const confirmed = await util.showConfirm('确认删除？', '删除后不可恢复')

// 节流函数
const throttledFn = util.throttle(fn, 500)

// 防抖函数
const debouncedFn = util.debounce(fn, 500)
```

---

## API 接口

### 认证接口

| 接口 | 方法 | 说明 | 认证 |
|------|------|------|------|
| `/wechat/miniprogram/login` | POST | 微信小程序登录 | 否 |
| `/wechat/miniprogram/bind` | POST | 绑定已有账号 | 否 |
| `/wechat/miniprogram/user-info` | GET | 获取微信用户信息 | 否 |
| `/wechat/miniprogram/phone-number` | GET | 获取手机号 | 否 |
| `/auth/login` | POST | 账号密码登录 | 否 |

### 菜单接口

| 接口 | 方法 | 说明 | 认证 |
|------|------|------|------|
| `/menu/user` | GET | 获取当前用户菜单树 | 是 |
| `/menu/nav` | GET | 获取导航菜单 | 是 |
| `/menu/children/:parentId` | GET | 获取子菜单 | 是 |

### 登录日志接口

| 接口 | 方法 | 说明 | 认证 |
|------|------|------|------|
| `/login-history/list` | POST | 分页查询登录日志 | 是 |

---

## 配置说明

### 后端配置

在 `application.yml` 中配置微信小程序参数：

```yaml
wechat:
  miniprogram:
    app-id: your-app-id
    app-secret: your-app-secret
```

### 小程序配置

`project.config.json` 关键配置：

```json
{
  "appid": "wx4dfe020a626157c2",
  "libVersion": "3.5.7",
  "setting": {
    "urlCheck": false,
    "es6": true,
    "minified": true
  }
}
```

`app.json` 页面配置：

```json
{
  "pages": [
    "pages/index/index",
    "pages/mine/mine",
    "pages/login/login",
    "pages/bind/bind",
    "pages/loginHistory/loginHistory"
  ],
  "window": {
    "navigationBarBackgroundColor": "#1890ff",
    "navigationBarTitleText": "ThinkKit",
    "navigationBarTextStyle": "white"
  },
  "lazyCodeLoading": "requiredComponents"
}
```

---

## 注意事项

### iOS 兼容性

日期格式需要特别注意，iOS 不支持 `yyyy-MM-dd HH:mm:ss` 格式：

```javascript
// 已在 util.js 中处理
dateStr.replace(/-/g, '/')
```

### 小程序包大小限制

- 主包大小限制：2MB
- 单个分包大小限制：2MB
- 总包大小限制：20MB（分包加载时）

### 登录态管理

- 首页 `onLoad` 时检查登录态
- 未登录自动跳转登录页
- Token 过期自动跳转登录页
- 登录成功后自动返回首页

### 更新机制

小程序启动时自动检查更新，有新版本时提示用户重启。

---

## 开发指南

### 本地开发

1. 导入项目到微信开发者工具
2. 修改 `config/index.js` 中 `currentEnv` 为 `ENV.DEV`
3. 确保后端服务运行在 `localhost:8080`

### 发布流程

1. 修改 `config/index.js` 中 `currentEnv` 为 `ENV.PROD`
2. 微信开发者工具上传代码
3. 微信公众平台提交审核

### 调试技巧

- 开发环境 `debug: true` 会输出详细日志
- 使用 `console.log('[ThinkKit]', ...)` 统一日志格式
- 检查 Network 面板确认请求参数

---

## 后续规划

- [ ] 业务页面开发（根据菜单配置动态跳转）
- [ ] 消息通知功能
- [ ] 离线缓存支持
- [ ] 分包加载优化
- [ ] 性能优化