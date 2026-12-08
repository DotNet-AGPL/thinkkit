// 离线验收：不依赖真实模型通道，验证 AI 三页的渲染、交互与错误路径
// 用法：BASE=http://127.0.0.1:5199 node offline-ai-e2e.js
const puppeteer = require('puppeteer-core')
const fs = require('fs')

const BASE = process.env.BASE || 'http://127.0.0.1:5080'
const EDGE = [
  process.env.EDGE_PATH,
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  '/usr/bin/microsoft-edge',
  '/usr/bin/google-chrome'
].filter(Boolean).find((p) => fs.existsSync(p))
if (!EDGE) {
  console.error('未找到浏览器，请设置 EDGE_PATH')
  process.exit(2)
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
let pass = 0
let fail = 0
const check = (name, ok, detail = '') => {
  if (ok) {
    pass++
    console.log(`PASS  ${name}${detail ? '  -> ' + detail : ''}`)
  } else {
    fail++
    console.log(`FAIL  ${name}${detail ? '  -> ' + detail : ''}`)
  }
}

const api = async (path, options = {}) => {
  const res = await fetch(BASE + '/api' + path, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) }
  })
  return { status: res.status, body: await res.json().catch(() => null) }
}

async function main() {
  // 0) 用管理员登录拿 token，并把通道全部停用（制造「无可用通道」）
  const login = await api('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ loginName: 'admin', password: '123456' })
  })
  check('管理员登录', login.status === 200 && !!login.body?.data?.token, `code=${login.body?.code}`)
  const token = login.body.data.token
  const auth = { Authorization: `Bearer ${token}` }

  const providers = await api('/ai/providers', { headers: auth })
  const list = providers.body?.data ?? []
  for (const p of list) {
    if (p.enabled) {
      await api(`/ai/providers/${p.code}/enabled`, {
        method: 'PUT',
        headers: auth,
        body: JSON.stringify({ enabled: false })
      })
    }
  }

  const browser = await puppeteer.launch({
    executablePath: EDGE,
    headless: true,
    args: ['--no-sandbox', '--disable-gpu', '--window-size=1440,900']
  })
  const page = await browser.newPage()
  await page.setViewport({ width: 1440, height: 900 })
  const errors = []
  page.on('pageerror', (e) => errors.push('pageerror: ' + e.message))
  page.on('console', (m) => {
    // 无通道时 /ai/chat 返回 503，浏览器会记一条网络错误，属预期
    if (m.type() === 'error' && !/Failed to load resource/.test(m.text())) {
      errors.push('console: ' + m.text().slice(0, 160))
    }
  })

  // 1) 登录页 → 登录
  await page.goto(BASE + '/static/', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('input[placeholder="请输入用户名"]', { timeout: 20000 })
  await page.type('input[placeholder="请输入用户名"]', 'admin')
  await page.type('input[placeholder="请输入密码"]', '123456')
  await page.evaluate(() =>
    [...document.querySelectorAll('button')]
      .find((b) => b.textContent.replace(/\s/g, '').includes('登录'))
      ?.click()
  )
  await page.waitForFunction(() => !document.querySelector('input[placeholder="请输入用户名"]'), { timeout: 30000 })

  // 2) 侧边栏：智能中心三个菜单
  await page.waitForFunction(
    () => [...document.querySelectorAll('.el-sub-menu__title')].some((el) => el.textContent.includes('智能中心')),
    { timeout: 20000 }
  )
  await page.evaluate(() => {
    const item = [...document.querySelectorAll('.el-sub-menu__title')].find((el) => el.textContent.includes('智能中心'))
    item && item.click()
  })
  await sleep(800)
  let sidebarOk = false
  for (let i = 0; i < 12 && !sidebarOk; i++) {
    const text = await page.evaluate(() => document.querySelector('.el-menu')?.innerText || '')
    sidebarOk = ['智能助手', 'AI 运维', 'AI 模型配置'].every((t) => text.includes(t))
    if (!sidebarOk) await sleep(400)
  }
  check('侧边栏含 智能助手 / AI 运维 / AI 模型配置', sidebarOk)

  // 3) AI 运维：统计卡片 + 工具清单 7 条
  await page.goto(BASE + '/static/ai/AiOps', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForFunction(() => document.body.innerText.includes('AI 运维'), { timeout: 30000 })
  await sleep(1500)
  const statCards = await page.$$eval('.stat-card', (els) => els.map((e) => e.innerText.replace(/\s+/g, ' ')))
  check('统计卡片渲染', statCards.length >= 6, `${statCards.length} 张：${statCards.slice(0, 3).join(' | ')}`)

  await page.evaluate(() => {
    const tab = [...document.querySelectorAll('.el-tabs__item')].find((el) => el.textContent.includes('工具清单'))
    tab && tab.click()
  })
  await sleep(1200)
  const toolRows = await page.evaluate(() => {
    const table = [...document.querySelectorAll('.el-table')].find((el) => el.innerText.includes('notice'))
    return table ? table.querySelectorAll('.el-table__body tbody tr').length : -1
  })
  const toolText = await page.evaluate(() => document.body.innerText)
  check('工具清单为 7 个只读聚合', toolRows === 7, `行数=${toolRows}`)
  check('聚合名为系统域（无会议域）',
    ['notice', 'user', 'login_history', 'online_user', 'operation_log', 'role', 'menu'].every((n) => toolText.includes(n)) &&
    !/meet_/.test(toolText))

  // 4) 智能助手：无可用通道时提问 → 错误提示，不卡在「思考中」
  await page.goto(BASE + '/static/ai/AiAssistant', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('textarea[placeholder^="输入问题"]', { timeout: 30000 })
  await page.type('textarea[placeholder^="输入问题"]', '现在有多少用户？')
  await page.keyboard.press('Enter')

  let errorText = ''
  for (let i = 0; i < 30 && !errorText; i++) {
    await sleep(500)
    errorText = await page.evaluate(() => {
      const text = document.body.innerText
      const m = text.match(/请求失败[^\n]*/)
      if (m) return m[0]
      return text.includes('未配置模型通道') || text.includes('AI 服务暂时不可用') ? '已提示不可用' : ''
    })
  }
  check('无通道提问返回错误提示', errorText.length > 0, errorText.slice(0, 60))
  check('错误后不残留「思考中」', !(await page.evaluate(() => /思考中/.test(document.body.innerText))))

  // 5) AI 模型配置：新增弹窗字段齐全 + 列表含通道
  await page.goto(BASE + '/static/ai/AiProvider', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForFunction(() => document.body.innerText.includes('模型通道'), { timeout: 30000 })
  await sleep(1200)
  const rows = await page.$$eval('.provider-table .el-table__body tbody tr', (els) => els.length)
  check('通道列表渲染', rows >= 1, `行数=${rows}`)

  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('button')].find((b) => b.textContent.replace(/\s/g, '') === '新增通道')
    btn && btn.click()
  })
  await page.waitForSelector('.provider-form', { timeout: 10000 })
  const labels = await page.$$eval('.provider-form .el-form-item__label', (els) => els.map((e) => e.textContent.trim()))
  check('新增表单字段齐全',
    ['名称', '会话头', '端点', '模型', 'API Key', '并发', '命中'].every((l) => labels.some((x) => x.startsWith(l))),
    labels.join('/'))
  await page.evaluate(() => document.querySelector('.el-dialog__headerbtn')?.click())
  await sleep(400)

  check('前端运行时无 JS 错误', errors.length === 0, errors.slice(0, 2).join(' | '))

  await browser.close()

  // 复原通道启用状态
  for (const p of list) {
    if (p.enabled) {
      await api(`/ai/providers/${p.code}/enabled`, {
        method: 'PUT',
        headers: auth,
        body: JSON.stringify({ enabled: true })
      })
    }
  }

  console.log(`\n离线 AI 前端验收: ${pass}/${pass + fail}`)
  process.exit(fail === 0 ? 0 : 1)
}

main().catch((e) => {
  console.error('测试异常:', e.message)
  process.exit(1)
})
