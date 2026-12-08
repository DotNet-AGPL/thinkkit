const puppeteer = require('puppeteer-core')
const BASE = process.env.BASE || 'http://127.0.0.1:5080'
const fs = require('fs')
const EDGE = [
  process.env.EDGE_PATH,
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  '/usr/bin/microsoft-edge',
  '/usr/bin/google-chrome'
].filter(Boolean).find((p) => fs.existsSync(p))
if (!EDGE) {
  console.error('未找到浏览器，请设置 EDGE_PATH 指向 Chrome/Edge 可执行文件')
  process.exit(2)
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const routes = [
  { path: 'home', name: '首页' },
  { path: 'sys/SysUserManagement', name: '用户管理' },
  { path: 'sys/MenuManage', name: '菜单管理' },
  { path: 'sys/OperationLogManage', name: '操作日志' },
  { path: 'sys/NoticeManage', name: '公告管理' },
  { path: 'sys/DepartmentManage', name: '部门管理' },
  { path: 'sys/PermissionManage', name: '权限管理' },
  { path: 'sys/LoginHistoryManage', name: '登录日志' },
  { path: 'sys/OnlineUserManage', name: '在线用户' },
  { path: 'sys/BiReportManage', name: 'BI 报表配置' },
  { path: 'file/BusinessFileManage', name: '业务文件' },
  { path: 'ai/AiAssistant', name: '智能助手' },
  { path: 'ai/AiOps', name: 'AI 运维' },
  { path: 'ai/AiProvider', name: 'AI 模型配置' }
]

async function main() {
  const browser = await puppeteer.launch({
    executablePath: EDGE, headless: true,
    args: ['--no-sandbox', '--disable-gpu', '--window-size=1440,900']
  })
  const page = await browser.newPage()
  await page.setViewport({ width: 1440, height: 900 })

  let routeErrors = []
  page.on('pageerror', (e) => routeErrors.push('pageerror: ' + e.message))
  page.on('console', (m) => { if (m.type() === 'error') routeErrors.push('console: ' + m.text().slice(0, 160)) })

  // 登录
  await page.goto(BASE + '/static/', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('input[placeholder="请输入用户名"]', { timeout: 20000 })
  await page.type('input[placeholder="请输入用户名"]', 'admin')
  await page.type('input[placeholder="请输入密码"]', '123456')
  await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => b.textContent.replace(/\s/g, '').includes('登录'))?.click())
  await page.waitForFunction(() => !document.querySelector('input[placeholder="请输入用户名"]'), { timeout: 30000 })

  let pass = 0
  for (const route of routes) {
    routeErrors = []
    await page.goto(BASE + '/static/' + route.path, { waitUntil: 'networkidle2', timeout: 60000 })
    await sleep(1500)

    const info = await page.evaluate(() => {
      const text = document.body.innerText
      return {
        has404: /接口不存在|页面不存在|404 Not Found/.test(text),
        denied: /无权限访问/.test(text),
        hasTable: !!document.querySelector('.el-table'),
        hasListPage: !!document.querySelector('.list-page'),
        title: document.title
      }
    })

    const ok = !info.has404 && !info.denied && routeErrors.length === 0
    if (ok) pass++
    console.log(
      `${ok ? 'PASS' : 'FAIL'}  ${route.name.padEnd(6)} ${route.path}` +
      `  table=${info.hasTable} list-page=${info.hasListPage}` +
      (info.denied ? '  [无权限]' : '') +
      (info.has404 ? '  [404]' : '') +
      (routeErrors.length ? '  errors=' + routeErrors.length : '')
    )
    routeErrors.slice(0, 2).forEach((e) => console.log('     -', e))
  }

  console.log(`\n页面冒烟: ${pass}/${routes.length}`)

  // 响应式：1024 宽下 AI 页应默认收起历史面板
  const page2 = await browser.newPage()
  await page2.setViewport({ width: 1024, height: 800 })
  await page2.goto(BASE + '/static/ai/AiAssistant', { waitUntil: 'networkidle2', timeout: 60000 })
  await page2.waitForFunction(() => document.body.innerText.includes('智能助手'), { timeout: 30000 })
  await sleep(1500)
  const collapsed = await page2.evaluate(() => !!document.querySelector('.ai-sessions.collapsed'))
  console.log('1024 宽自动收起历史面板:', collapsed ? 'PASS' : 'FAIL')

  await page2.screenshot({ path: process.env.TEMP + '\\ai-narrow.png', fullPage: true })
  console.log('窄屏截图:', process.env.TEMP + '\\ai-narrow.png')

  await browser.close()
  process.exit(pass === routes.length && collapsed ? 0 : 1)
}

main().catch((e) => { console.error('测试异常:', e.message); process.exit(1) })
