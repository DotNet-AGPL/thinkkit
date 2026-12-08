// config/index.js
// 环境配置

// 环境类型
const ENV = {
  DEV: 'dev',
  TEST: 'test',
  PROD: 'prod'
}

// 当前环境（发布时修改为 prod）
const currentEnv = ENV.PROD

// 各环境配置
const config = {
  [ENV.DEV]: {
    baseUrl: 'http://localhost:8080/api',
    debug: true,
    logLevel: 'debug'
  },
  [ENV.TEST]: {
    baseUrl: 'https://test-api.thinkkit.com/api',
    debug: true,
    logLevel: 'debug'
  },
  [ENV.PROD]: {
    baseUrl: 'https://oa.imiguo.cn/api',
    debug: false,
    logLevel: 'error'
  }
}

// 获取当前环境配置
function getConfig() {
  return config[currentEnv]
}

// 获取 baseUrl
function getBaseUrl() {
  return config[currentEnv].baseUrl
}

// 是否为开发环境
function isDev() {
  return currentEnv === ENV.DEV
}

// 是否为生产环境
function isProd() {
  return currentEnv === ENV.PROD
}

// 日志输出（根据环境控制）
function log(...args) {
  if (config[currentEnv].debug) {
    console.log('[ThinkKit]', ...args)
  }
}

function error(...args) {
  if (config[currentEnv].logLevel === 'error' || config[currentEnv].debug) {
    console.error('[ThinkKit Error]', ...args)
  }
}

module.exports = {
  ENV,
  currentEnv,
  getConfig,
  getBaseUrl,
  isDev,
  isProd,
  log,
  error
}
